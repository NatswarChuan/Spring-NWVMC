package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityHealthStatusDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java stateless utility building entity health telemetry and coercing controller map
 * parameters cleanly.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class ControllerProxyHealthUtil {

  private ControllerProxyHealthUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds an {@link EntityHealthStatusDto} describing tenant-scoped operational health and record
   * count.
   *
   * @param entityClass managed domain entity class
   * @param deps bundled runtime proxy dependencies
   * @return populated health status DTO
   */
  public static EntityHealthStatusDto buildEntityHealth(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    final DynamicQueryRequestDto baseCountQuery =
        deps.getQueryParserHelper()
            .parseQueryRequest(CommonConstant.ZERO, CommonConstant.ONE, Map.of());
    final DynamicQueryRequestDto countQuery =
        ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, baseCountQuery, deps);
    long count = resolveHealthRecordCount(entityClass, countQuery, deps);
    final boolean hasCloudEvent = Objects.nonNull(entityClass.getAnnotation(PublishCloudEvent.class));
    return EntityHealthStatusDto.builder()
        .entityName(entityClass.getSimpleName())
        .basePath(CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase(java.util.Locale.ROOT))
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
   * Executes tenant- and RLS-scoped entity count lookup returning {@code -1L} when unavailable.
   *
   * @param entityClass managed entity class
   * @param countQuery scoped query request
   * @param deps bundled proxy dependencies
   * @return matching record count or {@code -1L}
   */
  public static long resolveHealthRecordCount(
      final Class<?> entityClass,
      final DynamicQueryRequestDto countQuery,
      final ProxyInvocationDependenciesHelper deps) {
    try {
      return deps.getCrudService().countMatching(entityClass, countQuery);
    } catch (final Exception ex) {
      return CommonConstant.NEGATIVE_ONE_LONG;
    }
  }

  /**
   * Coerces raw argument to a string query parameters map.
   *
   * @param rawArg raw controller argument
   * @return string-keyed parameter map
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

  /**
   * Adds a single map entry with stringified value when key is non-null.
   *
   * @param target destination string map
   * @param entry source map entry
   */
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
   * @param args invocation arguments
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
