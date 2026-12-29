package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.context.VirtualThreadContextScope;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.VirtualThreadContextSnapshotDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.VirtualThreadContextScopeUtil;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.core.proxy.dto.ExportStreamTaskDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Pure-Java reflective bridge constructing Spring {@code StreamingResponseBody} proxies (zero
 * compile-time Spring imports) for O(1)-memory keyset CSV and JSONL HTTP exports while preserving
 * tenant, datasource, trace, and {@code SecurityContext} across async writer threads.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class ExportStreamingBridgeUtil {

  private ExportStreamingBridgeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a streaming CSV {@code StreamingResponseBody} proxy (or fallback string without MVC). */
  public static <E> Object createCsvStreamingBody(
      final Class<E> entityClass,
      final DynamicQueryRequestDto securedDto,
      final ProxyInvocationDependenciesHelper deps) {
    final ExportStreamTaskDto<E> task = buildStreamTask(entityClass, securedDto, deps);
    final Class<?> iface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_STREAMING_RESPONSE_BODY);
    if (Objects.isNull(iface)) {
      return deps.getAnalyticsWorkflowService().exportCsv(entityClass, securedDto);
    }
    applyStreamingContentType(ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8);
    return Proxy.newProxyInstance(
        iface.getClassLoader(),
        new Class<?>[] {iface},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
            return isSameProxy(proxy, args);
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
            return System.identityHashCode(proxy);
          }
          return dispatchCsvStream(
              method.getName(), args, () -> writeCsvWithContext(task, extractOut(args)));
        });
  }

  /** Builds a streaming JSONL {@code StreamingResponseBody} proxy (or fallback string). */
  public static <E> Object createJsonlStreamingBody(
      final Class<E> entityClass,
      final DynamicQueryRequestDto securedDto,
      final ProxyInvocationDependenciesHelper deps) {
    final ExportStreamTaskDto<E> task = buildStreamTask(entityClass, securedDto, deps);
    final Class<?> iface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_STREAMING_RESPONSE_BODY);
    if (Objects.isNull(iface)) {
      return deps.getJsonlDataExportHelper().executeJsonlExport(entityClass, securedDto);
    }
    applyStreamingContentType(ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE);
    return Proxy.newProxyInstance(
        iface.getClassLoader(),
        new Class<?>[] {iface},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
            return isSameProxy(proxy, args);
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
            return System.identityHashCode(proxy);
          }
          return dispatchCsvStream(
              method.getName(), args, () -> writeJsonlWithContext(task, extractOut(args)));
        });
  }

  /** Captures request-thread contexts into an immutable S107-compliant stream task descriptor. */
  public static <E> ExportStreamTaskDto<E> buildStreamTask(
      final Class<E> entityClass,
      final DynamicQueryRequestDto securedDto,
      final ProxyInvocationDependenciesHelper deps) {
    final VirtualThreadContextSnapshotDto snapshot =
        VirtualThreadContextSnapshotDto.builder()
            .tenantId(captureTenantOrNull())
            .datasourceKey(DataSourceContextHolder.peekDataSourceKey())
            .traceId(MDC.get(CommonConstant.KEY_TRACE_ID))
            .securityContext(SecurityContextHolderBridge.getContext())
            .build();
    return ExportStreamTaskDto.<E>builder()
        .entityClass(entityClass)
        .securedDto(securedDto)
        .dependencies(deps)
        .contextSnapshot(snapshot)
        .build();
  }

  /** Dispatches {@code writeTo(OutputStream)} and {@code toString} for both CSV and JSONL streaming proxies. */
  public static Object dispatchCsvStream(
      final String methodName, final Object[] args, final ThrowingRunnable writerAction)
      throws IOException {
    if (Objects.equals(methodName, BridgeConstant.METHOD_WRITE_TO)) {
      writerAction.run();
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return BridgeConstant.CLASS_STREAMING_RESPONSE_BODY;
    }
    return null;
  }

  /** Evaluates reflexive identity equality for streaming response proxies. */
  public static Boolean isSameProxy(final Object proxy, final Object[] args) {
    if (Objects.isNull(args)) {
      return Boolean.FALSE;
    }
    if (args.length < CommonConstant.ONE) {
      return Boolean.FALSE;
    }
    return proxy == args[CommonConstant.ZERO];
  }

  /** Streams CSV rows in UTF-8 using keyset pagination inside restored thread contexts. */
  public static <E> void writeCsvWithContext(
      final ExportStreamTaskDto<E> task, final OutputStream outputStream) throws IOException {
    if (Objects.isNull(task)) {
      return;
    }
    if (Objects.isNull(outputStream)) {
      return;
    }
    try (VirtualThreadContextScope ignored =
        VirtualThreadContextScopeUtil.openScope(task.getContextSnapshot())) {
      final BufferedWriter writer =
          new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
      task.getDependencies()
          .getDynamicJpaAnalyticsAndExportHelper()
          .executeCsvExport(task.getEntityClass(), task.getSecuredDto(), writer);
      writer.flush();
    }
  }

  /** Streams JSONL rows in UTF-8 using keyset pagination inside restored thread contexts. */
  public static <E> void writeJsonlWithContext(
      final ExportStreamTaskDto<E> task, final OutputStream outputStream) throws IOException {
    if (Objects.isNull(task)) {
      return;
    }
    if (Objects.isNull(outputStream)) {
      return;
    }
    try (VirtualThreadContextScope ignored =
        VirtualThreadContextScopeUtil.openScope(task.getContextSnapshot())) {
      final BufferedWriter writer =
          new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
      task.getDependencies()
          .getJsonlDataExportHelper()
          .executeJsonlExport(task.getEntityClass(), task.getSecuredDto(), writer);
      writer.flush();
    }
  }

  /**
   * Applies UTF-8 media type headers on the active servlet response before async streaming begins,
   * because Spring MVC {@code StreamingResponseBodyReturnValueHandler} does not apply {@code
   * produces} media types automatically.
   *
   * @param mediaType target MIME type string
   */
  public static void applyStreamingContentType(final String mediaType) {
    if (Objects.isNull(mediaType)) {
      return;
    }
    if (mediaType.isBlank()) {
      return;
    }
    final DynamicHttpResponse response = SpringRuntimeBridge.getCurrentHttpResponse();
    if (Objects.isNull(response)) {
      return;
    }
    if (response.isCommitted()) {
      return;
    }
    response.setContentType(mediaType);
    response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
  }

  /** Captures active tenant identifier safely or returns {@code null}. */
  public static String captureTenantOrNull() {
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return null;
  }

  /** Extracts leading {@link OutputStream} argument from a {@code writeTo} invocation. */
  public static OutputStream extractOut(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.ONE) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof OutputStream stream) {
      return stream;
    }
    return null;
  }
}
