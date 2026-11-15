package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityHealthStatusDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility handling context resolution, health reporting, projection, and parameter map
 * coercion for dynamic controller read dispatchers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ControllerProxyContextUtil {

  private ControllerProxyContextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Applies GraphQL-style field projection to paged responses when projection helper is configured.
   *
   * @param deps bundled dependencies
   * @param response target paged API response
   * @param requestedFields requested field paths
   */
  public static void applyProjectionIfPresent(
      final ProxyInvocationDependenciesHelper deps,
      final ApiResponse<PageResponse<?>> response,
      final java.util.List<String> requestedFields) {
    if (Objects.isNull(deps.getSchemaProjectionHelper())) {
      return;
    }
    deps.getSchemaProjectionHelper().applyProjection(response, requestedFields);
  }

  /**
   * Applies multi-tenant criteria filter to query if multi-tenancy helper is active.
   *
   * @param entityClass target entity type
   * @param queryDto incoming query DTO
   * @param deps bundled dependencies
   * @return tenant-scoped query DTO
   */
  public static DynamicQueryRequestDto applyTenantFilterIfPresent(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      return deps.getTenantSecurityFilterHelper().applyTenantSecurity(entityClass, queryDto);
    }
    return queryDto;
  }

  /**
   * Builds an {@link EntityHealthStatusDto} describing runtime operational health and count.
   *
   * @param entityClass target entity type
   * @param deps bundled dependencies
   * @return populated {@link EntityHealthStatusDto}
   */
  public static EntityHealthStatusDto buildEntityHealth(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    final DynamicQueryRequestDto countQuery = deps.getQueryParserHelper()
        .parseQueryRequest(CommonConstant.ZERO, CommonConstant.ONE, Map.of());
    long count = CommonConstant.ZERO;
    try {
      count = deps.getCrudService().countMatching(entityClass, countQuery);
    } catch (final Exception ex) {
      count = -1L;
    }
    final boolean hasCloudEvent =
        Objects.nonNull(entityClass.getAnnotation(PublishCloudEvent.class));
    return EntityHealthStatusDto.builder()
        .entityName(entityClass.getSimpleName())
        .basePath(CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase())
        .status(CommonConstant.STATUS_ACTIVE)
        .totalRecords(count)
        .virtualThreadsEnabled(true)
        .cacheEnabled(true)
        .cloudEventsEnabled(hasCloudEvent)
        .activeCustomizersCount(CommonConstant.SEVEN)
        .timestamp(Instant.now())
        .build();
  }

  /**
   * Resolves the current {@link HttpServletRequest} safely from argument or cached
   * {@code RequestContextHolder} reflection.
   *
   * @param rawArg raw method argument
   * @return resolved HttpServletRequest or {@code null}
   */
  public static HttpServletRequest resolveHttpServletRequest(final Object rawArg) {
    if (rawArg instanceof HttpServletRequest servletRequest) {
      return servletRequest;
    }
    try {
      final Class<?> rchClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      final Method getAttrsMethod = ReflectionMetadataCacheUtil.resolveMethod(
          rchClass, CommonConstant.STR_GET_REQUEST_ATTRIBUTES);
      if (Objects.isNull(getAttrsMethod)) {
        return null;
      }
      final Object attrs = getAttrsMethod.invoke(null);
      if (Objects.isNull(attrs)) {
        return null;
      }
      final Method getReqMethod = ReflectionMetadataCacheUtil.resolveMethod(
          attrs.getClass(), CommonConstant.STR_GET_REQUEST);
      if (Objects.isNull(getReqMethod)) {
        return null;
      }
      final Object req = getReqMethod.invoke(attrs);
      if (req instanceof HttpServletRequest servletRequest) {
        return servletRequest;
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  /**
   * Coerces raw argument to query parameters map.
   *
   * @param rawArg raw argument
   * @return typed map of query parameters
   */
  public static Map<String, String> coerceToQueryParamMap(final Object rawArg) {
    if (!(rawArg instanceof Map<?, ?> map)) {
      return Collections.emptyMap();
    }
    final Map<String, String> result = new HashMap<>();
    for (final Map.Entry<?, ?> entry : map.entrySet()) {
      putNonNullKeyEntry(result, entry);
    }
    return result;
  }

  /** Adds a single map entry with stringified value when key is non-null. */
  public static void putNonNullKeyEntry(
      final Map<String, String> target, final Map.Entry<?, ?> entry) {
    if (Objects.isNull(entry.getKey())) {
      return;
    }
    final String key = String.valueOf(entry.getKey());
    final Object val = entry.getValue();
    if (Objects.nonNull(val)) {
      target.put(key, String.valueOf(val));
      return;
    }
    target.put(key, CommonConstant.EMPTY_STRING);
  }

  /**
   * Extracts the second argument as a query parameter map if present.
   *
   * @param <A> argument element type
   * @param args arguments array
   * @return parameter map or empty map
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <A> Map<String, String> extractSecondArgMapOrEmpty(final A[] args) {
    if (args.length <= CommonConstant.ONE) {
      return Collections.emptyMap();
    }
    if (args[CommonConstant.ONE] instanceof Map<?, ?> map) {
      return (Map<String, String>) map;
    }
    return Collections.emptyMap();
  }
}

