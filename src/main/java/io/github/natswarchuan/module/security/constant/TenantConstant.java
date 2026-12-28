package io.github.natswarchuan.module.security.constant;

/**
 * Constants governing multi-tenancy, tenant identification, and data isolation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class TenantConstant {

  /** HTTP header name carrying the tenant identifier. */
  public static final String HEADER_TENANT_ID = "X-Tenant-ID";

  /** Strict regex for HTTP/JWT/Storage tenant IDs (excludes DB-RBAC wildcard '*'). */
  public static final String REGEX_SAFE_TENANT_ID = "^[A-Za-z0-9._-]{1,64}$";

  /** Compiled pattern for strict tenant identifier validation. */
  public static final java.util.regex.Pattern SAFE_TENANT_PATTERN =
      java.util.regex.Pattern.compile(REGEX_SAFE_TENANT_ID);

  /** Parent traversal token forbidden inside tenant identifiers. */
  public static final String TENANT_TRAVERSAL_TOKEN = "..";

  /** JWT claim key carrying tenant identifier. */
  public static final String CLAIM_TENANT_ID = "tenantId";

  /** Default fallback tenant identifier when multi-tenancy is optional. */
  public static final String DEFAULT_TENANT_ID = "public";

  /** Configuration prefix for framework multi-tenancy. */
  public static final String CONFIG_PREFIX_TENANCY = "framework.security.multitenancy";

  /** Default tenant field name mapped on domain entities. */
  public static final String DEFAULT_TENANT_FIELD = "tenantId";

  private TenantConstant() {
    throw new UnsupportedOperationException(
        io.github.natswarchuan.common.constant.CommonConstant.MSG_UTILITY_CLASS);
  }
}

