package io.github.natswarchuan.common.constant;

/**
 * Constants defining user roles and authorities for Role-Based Access Control (RBAC).
 *
 * @author NatswarChuan
 */
public final class RoleConstant {

  private RoleConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Standard Spring Security role prefix. */
  public static final String PREFIX_ROLE = "ROLE_";

  /** Standard end-user role with basic application privileges. */
  public static final String ROLE_USER = "ROLE_USER";

  /** System administrator role with management and operational privileges. */
  public static final String ROLE_ADMIN = "ROLE_ADMIN";

  /** Department or organizational unit manager role. */
  public static final String ROLE_MANAGER = "ROLE_MANAGER";

  /** Super administrator role with root-level unrestricted system access. */
  public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

  /** Anonymous or unauthenticated caller role. */
  public static final String ROLE_ANONYMOUS = "ROLE_ANONYMOUS";

  /** Operational staff role with day-to-day execution privileges. */
  public static final String ROLE_OPERATOR = "ROLE_OPERATOR";

  /** Compliance or audit officer role with read-only inspection privileges. */
  public static final String ROLE_AUDITOR = "ROLE_AUDITOR";
}
