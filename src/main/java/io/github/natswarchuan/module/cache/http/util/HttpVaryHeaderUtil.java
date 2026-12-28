package io.github.natswarchuan.module.cache.http.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import java.lang.invoke.MethodHandle;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility merging RFC 9110 {@code Vary} response header tokens case-insensitively so
 * cache keys (e.g., {@code Authorization}, {@code X-Tenant-ID}) never overwrite {@code Origin}.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class HttpVaryHeaderUtil {

  private HttpVaryHeaderUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Merges existing {@code Vary} tokens (e.g., {@code Origin}) case-insensitively with cache keys. */
  public static String mergeVaryHeaderPreservingExisting(
      final Class<?> headersClass, final Object headers) {
    final LinkedHashMap<String, String> merged = new LinkedHashMap<>();
    try {
      final MethodHandle getFirst =
          MethodHandleCacheUtil.resolveMethodHandle(
              headersClass, HttpCacheConstant.METHOD_GET_FIRST, String.class);
      if (Objects.nonNull(getFirst)) {
        final Object existing = getFirst.invoke(headers, HttpCacheConstant.HEADER_VARY);
        addVaryTokens(merged, Objects.toString(existing, CommonConstant.EMPTY_STRING));
      }
    } catch (final Throwable ignored) {
      // Proceed with required auth/tenant vary directives
    }
    addVaryTokens(merged, HttpCacheConstant.VALUE_VARY_AUTH_TENANT);
    return String.join(CommonConstant.COMMA_SPACE_SEPARATOR, merged.values());
  }

  /** Appends comma-delimited {@code Vary} header names deduplicated case-insensitively. */
  public static void addVaryTokens(final Map<String, String> merged, final String rawVary) {
    if (Objects.isNull(rawVary)) {
      return;
    }
    for (final String token : rawVary.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = token.trim();
      if (!trimmed.isEmpty()) {
        merged.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
      }
    }
  }
}
