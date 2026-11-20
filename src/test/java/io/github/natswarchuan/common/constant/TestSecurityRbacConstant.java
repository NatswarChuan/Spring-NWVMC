package io.github.natswarchuan.common.constant;

/**
 * Shared constants for database-driven RBAC, meta-annotation, security customizer, and Fail-Fast DX
 * unit tests, ensuring zero magic literals across test suites.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class TestSecurityRbacConstant {

  /** Role code for auditor in meta-annotation and DB RBAC tests. */
  public static final String ROLE_AUDITOR = "ROLE_AUDITOR";

  /** Role code for admin in meta-annotation and DB RBAC tests. */
  public static final String ROLE_ADMIN = "ROLE_ADMIN";

  /** Role code for super admin in meta-annotation tests. */
  public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

  /** Role code for finance manager in DB RBAC runtime tests. */
  public static final String ROLE_FINANCE_MANAGER = "ROLE_FINANCE_MANAGER";

  /** Role code for basic user in DB RBAC runtime tests. */
  public static final String ROLE_USER = "ROLE_USER";

  /** Permission code for reading orders. */
  public static final String PERM_ORDER_READ = "ORDER_READ";

  /** Permission code for exporting orders. */
  public static final String PERM_ORDER_EXPORT = "ORDER_EXPORT";

  /** Permission code for exporting protected DB entities. */
  public static final String PERM_DOC_EXPORT = "DOC_EXPORT";

  /** Permission code unlocking SSN field masking. */
  public static final String PERM_PII_SSN_UNMASK = "PII_SSN_UNMASK";

  /** Custom authority appended by {@code SecurityIdentityCustomizer}. */
  public static final String PERM_CUSTOM_AUGMENTED = "PERM_CUSTOM_AUGMENTED";

  /** Sample role display name. */
  public static final String ROLE_NAME_FINANCE_MANAGER = "Finance Manager";

  /** Target resource simple name for DB policy and permission tests. */
  public static final String RESOURCE_DB_PROTECTED = "SampleDbProtectedEntity";

  /** Controller read operation name. */
  public static final String OP_FIND_ALL = "findAll";

  /** Controller create operation name. */
  public static final String OP_CREATE = "create";

  /** Controller delete operation name. */
  public static final String OP_DELETE = "delete";

  /** Customizer-granted controller operation name. */
  public static final String OP_CUSTOM_GRANT = "customGrantAction";

  /** Customizer-denied controller operation name. */
  public static final String OP_CUSTOM_DENY = "customDenyAction";

  /** Sensitive SSN field name on protected sample entity. */
  public static final String FIELD_SSN = "ssn";

  /** Sensitive raw SSN test payload value. */
  public static final String RAW_SSN_VALUE = "123-45-6789";

  /** Test username Alice. */
  public static final String SUBJECT_ALICE = "alice";

  /** Test username Bob. */
  public static final String SUBJECT_BOB = "bob";

  /** Primary test tenant identifier. */
  public static final String TENANT_ALPHA = "tenant-alpha";

  /** Secondary test tenant identifier. */
  public static final String TENANT_BETA = "tenant-beta";

  /** Expected JPQL prefix emitted by DB RBAC row mapper. */
  public static final String JPQL_SELECT_PREFIX = "SELECT e FROM ";

  /** Expected error fragment indicating Fail-Fast root cause prefix. */
  public static final String DX_ROOT_CAUSE_PREFIX = "[Root Cause:";

  /** Expected error fragment indicating Fail-Fast sample fix prefix. */
  public static final String DX_SAMPLE_FIX_PREFIX = "[Sample Fix:";

  /** Customizer cache TTL for RBAC annotation fixtures. */
  public static final long RBAC_TEST_CACHE_TTL_SECONDS = 30L;

  /** Sample policy rule priority. */
  public static final int POLICY_PRIORITY_TEN = 10;

  /** Dummy Spring bean name for test Registry helper. */
  public static final String BEAN_CUSTOMIZER_REGISTRY = "springEcosystemCustomizerRegistryHelper";

  private TestSecurityRbacConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
