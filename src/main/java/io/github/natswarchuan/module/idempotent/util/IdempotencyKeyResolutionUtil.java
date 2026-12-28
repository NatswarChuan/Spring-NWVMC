package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Objects;

/**
 * Pure stateless utility resolving standard {@code Idempotency-Key} / {@code X-Idempotency-Key}
 * headers and building tenant- and operation-scoped storage keys.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class IdempotencyKeyResolutionUtil {

  private IdempotencyKeyResolutionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the client idempotency key from the active HTTP request. When the configured header
   * matches either {@code Idempotency-Key} or {@code X-Idempotency-Key}, both standard headers are
   * accepted seamlessly while rejecting mismatched conflicting values with HTTP 400.
   *
   * @param request active dynamic HTTP request (nullable)
   * @param configuredHeader annotation header name (nullable)
   * @return trimmed idempotency token, or {@code null} when absent
   */
  public static String extractIdempotencyKey(
      final DynamicHttpRequest request, final String configuredHeader) {
    if (Objects.isNull(request)) {
      return null;
    }
    if (!isStandardDualHeader(configuredHeader)) {
      return request.getHeader(configuredHeader);
    }
    final String rfcHeaderVal = normalizeOptionalHeader(request.getHeader(HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY));
    final String prefixedHeaderVal =
        normalizeOptionalHeader(request.getHeader(HttpHeaderConstant.HEADER_X_IDEMPOTENCY_KEY));
    assertNoConflictingHeaders(rfcHeaderVal, prefixedHeaderVal);
    if (Objects.nonNull(rfcHeaderVal)) {
      return rfcHeaderVal;
    }
    return prefixedHeaderVal;
  }

  /**
   * Checks whether {@code headerName} refers to either standard idempotency header.
   *
   * @param headerName configured header name
   * @return {@code true} if empty or matching {@code Idempotency-Key} / {@code X-Idempotency-Key}
   */
  public static boolean isStandardDualHeader(final String headerName) {
    if (Objects.isNull(headerName)) {
      return true;
    }
    if (headerName.isBlank()) {
      return true;
    }
    if (HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY.equalsIgnoreCase(headerName)) {
      return true;
    }
    return HttpHeaderConstant.HEADER_X_IDEMPOTENCY_KEY.equalsIgnoreCase(headerName);
  }

  /**
   * Rejects requests supplying both standard idempotency headers with different non-blank values.
   *
   * @param rfcValue normalized {@code Idempotency-Key} header value
   * @param prefixedValue normalized {@code X-Idempotency-Key} header value
   */
  public static void assertNoConflictingHeaders(
      final String rfcValue, final String prefixedValue) {
    if (Objects.isNull(rfcValue)) {
      return;
    }
    if (Objects.isNull(prefixedValue)) {
      return;
    }
    if (!Objects.equals(rfcValue, prefixedValue)) {
      throw new InvalidParameterException(
          HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY,
          AopConstant.MSG_CONFLICTING_IDEMPOTENCY_HEADERS);
    }
  }

  /**
   * Normalizes an optional header value to {@code null} when null or blank.
   *
   * @param rawValue raw HTTP header value
   * @return trimmed non-blank value or {@code null}
   */
  public static String normalizeOptionalHeader(final String rawValue) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    final String trimmed = rawValue.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }

  /**
   * Builds a tenant- and operation-scoped idempotency key to prevent cross-tenant and
   * cross-endpoint lock collisions.
   *
   * @param operationScope endpoint or method scope label
   * @param rawClientKey client-supplied idempotency key
   * @return composite scoped idempotency key
   */
  public static String buildScopedKey(final String operationScope, final String rawClientKey) {
    String tenantToken = AopConstant.DEFAULT_TENANT_SCOPE;
    if (TenantContextHolder.isTenantBound()) {
      tenantToken = TenantContextHolder.getTenantId();
    }
    final String safeScope = resolveSafeScope(operationScope);
    final String safeTenant = escapeScopeSegment(tenantToken);
    final String safeScopeToken = escapeScopeSegment(safeScope);
    return safeTenant.length()
        + CommonConstant.COLON_SEPARATOR
        + safeTenant
        + CommonConstant.COLON_SEPARATOR
        + safeScopeToken.length()
        + CommonConstant.COLON_SEPARATOR
        + safeScopeToken
        + CommonConstant.COLON_SEPARATOR
        + rawClientKey;
  }

  /** Escapes colon delimiters inside tenant/scope segments preventing collision attacks. */
  public static String escapeScopeSegment(final String rawSegment) {
    return rawSegment.replace(CommonConstant.COLON_SEPARATOR, AopConstant.ENCODED_COLON_TOKEN);
  }

  /**
   * Resolves a trimmed operation scope string, falling back to the default scope when null or
   * blank.
   *
   * @param operationScope the candidate operation scope label
   * @return non-blank operation scope token
   */
  public static String resolveSafeScope(final String operationScope) {
    if (Objects.isNull(operationScope)) {
      return AopConstant.DEFAULT_OPERATION_SCOPE;
    }
    final String trimmedScope = operationScope.trim();
    if (trimmedScope.isEmpty()) {
      return AopConstant.DEFAULT_OPERATION_SCOPE;
    }
    return trimmedScope;
  }
}
