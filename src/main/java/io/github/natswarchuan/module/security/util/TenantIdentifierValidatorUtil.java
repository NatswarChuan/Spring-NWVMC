package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import java.util.Objects;

/**
 * Pure Java validator enforcing strict tenant identifier syntax ({@code ^[A-Za-z0-9._-]{1,64}$},
 * no {@code ..}, no leading/trailing dot) strictly for HTTP {@code X-Tenant-ID}, JWT claims, and
 * storage namespaces — deliberately excluding DB-RBAC assignment wildcard {@code "*"}.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class TenantIdentifierValidatorUtil {

  private TenantIdentifierValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns {@code true} when {@code rawTenantId} matches strict safe tenant syntax. */
  public static boolean isValidTenantId(final String rawTenantId) {
    if (Objects.isNull(rawTenantId)) {
      return false;
    }
    if (rawTenantId.isEmpty()) {
      return false;
    }
    if (rawTenantId.startsWith(CommonConstant.DOT_SEPARATOR)) {
      return false;
    }
    if (rawTenantId.endsWith(CommonConstant.DOT_SEPARATOR)) {
      return false;
    }
    if (rawTenantId.contains(TenantConstant.TENANT_TRAVERSAL_TOKEN)) {
      return false;
    }
    return TenantConstant.SAFE_TENANT_PATTERN.matcher(rawTenantId).matches();
  }

  /** Throws HTTP 400 {@link InvalidParameterException} when {@code rawTenantId} is malformed. */
  public static String assertValidTenantId(final String rawTenantId) {
    if (isValidTenantId(rawTenantId)) {
      return rawTenantId;
    }
    throw new InvalidParameterException(
        TenantConstant.HEADER_TENANT_ID, SecurityConstant.ERR_INVALID_CONFIGURATION);
  }
}
