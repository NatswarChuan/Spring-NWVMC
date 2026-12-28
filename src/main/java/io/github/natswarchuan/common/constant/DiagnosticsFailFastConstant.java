package io.github.natswarchuan.common.constant;

/**
 * Centralized constants for Stage 3 Fail-Fast entity and controller annotation validation.
 *
 * <p>Surfaces actionable startup error codes and remediation messages when {@code @CustomQuery},
 * {@code @ComputedField}, {@code @MultiTenant}, or {@code @HumanPolicy} metadata references
 * non-existent fields, empty rules, or missing SQL sources.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DiagnosticsFailFastConstant {

  private DiagnosticsFailFastConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configuration error code when a {@code @CustomQuery} annotation lacks SQL or provider. */
  public static final String ERR_CUSTOM_QUERY_CONFIG =
      "error.configuration.invalid.custom.query";

  /** Configuration error code when a {@code @ComputedField} metadata contract is invalid. */
  public static final String ERR_COMPUTED_FIELD_CONFIG =
      "error.configuration.invalid.computed.field";

  /** Configuration error code when a {@code @MultiTenant} entity references a missing field. */
  public static final String ERR_MULTI_TENANT_CONFIG =
      "error.configuration.invalid.multi.tenant";

  /** Configuration error code when a {@code @HumanPolicy} declaration is empty or invalid. */
  public static final String ERR_HUMAN_POLICY_CONFIG =
      "error.configuration.invalid.human.policy";

  /** Remediation message when {@code @CustomQuery} defines neither SQL nor a provider class. */
  public static final String MSG_CUSTOM_QUERY_MISSING_SOURCE =
      "Fail-Fast Configuration Error: @CustomQuery on '%s.%s' requires either non-blank value() SQL/JPQL or a non-Void sqlProvider().";

  /** Remediation message when {@code @CustomQuery.providerMethod} is absent from provider class. */
  public static final String MSG_CUSTOM_QUERY_PROVIDER_METHOD_MISSING =
      "Fail-Fast Configuration Error: @CustomQuery on '%s.%s' references providerMethod '%s', which was not found on %s.";

  /** Remediation message when {@code @ComputedField(MULTIPLY)} defines an empty source list. */
  public static final String MSG_COMPUTED_MULTIPLY_NO_SOURCES =
      "Fail-Fast Configuration Error: @ComputedField(MULTIPLY) on '%s.%s' requires at least one entry in sourceFields().";

  /** Remediation message when {@code @ComputedField} points to a non-existent attribute. */
  public static final String MSG_COMPUTED_FIELD_NOT_FOUND =
      "Fail-Fast Configuration Error: @ComputedField on '%s' references missing field '%s' on '%s'.";

  /** Remediation message when {@code @ComputedField(SUM_COLLECTION)} lacks collection or item field. */
  public static final String MSG_COMPUTED_SUM_MISSING_META =
      "Fail-Fast Configuration Error: @ComputedField(SUM_COLLECTION) on '%s.%s' requires non-blank collectionField() and itemField().";

  /** Remediation message when {@code @ComputedField} specifies an unrecognized operation. */
  public static final String MSG_COMPUTED_UNSUPPORTED_OP =
      "Fail-Fast Configuration Error: @ComputedField on '%s.%s' specifies unsupported operation '%s'.";

  /** Remediation message when {@code @MultiTenant} declares a blank tenant field name. */
  public static final String MSG_MULTI_TENANT_BLANK_FIELD =
      "Fail-Fast Configuration Error: @MultiTenant on '%s' requires a non-blank tenantField().";

  /** Remediation message when {@code @MultiTenant.tenantField} does not exist on the entity. */
  public static final String MSG_MULTI_TENANT_FIELD_NOT_FOUND =
      "Fail-Fast Configuration Error: @MultiTenant on '%s' references tenantField '%s', which does not exist in the entity hierarchy.";

  /** Remediation message when {@code @HumanPolicy} defines no lifecycle, security, or masking text. */
  public static final String MSG_HUMAN_POLICY_EMPTY =
      "Fail-Fast Configuration Error: @HumanPolicy on '%s' must specify at least one non-blank lifecycle, security, or masking rule.";

  /** Remediation message when {@code @HumanPolicy.stateField} does not exist on the entity. */
  public static final String MSG_HUMAN_POLICY_STATE_FIELD_MISSING =
      "Fail-Fast Configuration Error: @HumanPolicy on '%s' references stateField '%s', which was not found in the entity hierarchy.";

  /** Error code emitted when declarative database RBAC entity markers are incomplete. */
  public static final String ERR_DB_RBAC_MARKER = "error.configuration.invalid.database.rbac";

  /** DX remediation guide when {@code @SecurityRoleEntity} lacks {@code @RoleCode}. */
  public static final String MSG_DB_RBAC_MISSING_ROLE_CODE =
      "[Root Cause: @SecurityRoleEntity misses @RoleCode marker] -> [Class: %s] -> [Sample Fix: @RoleCode private String code;]";

  /** DX remediation guide when {@code @SecurityPermissionEntity} lacks {@code @PermissionCode}. */
  public static final String MSG_DB_RBAC_MISSING_PERMISSION_CODE =
      "[Root Cause: @SecurityPermissionEntity misses @PermissionCode marker] -> [Class: %s] -> [Sample Fix: @PermissionCode private String code;]";

  /** DX remediation guide when {@code @SecurityUserRoleEntity} lacks {@code @UserRoleSubject}. */
  public static final String MSG_DB_RBAC_MISSING_USER_SUBJECT =
      "[Root Cause: @SecurityUserRoleEntity misses @UserRoleSubject marker] -> [Class: %s] -> [Sample Fix: @UserRoleSubject private String username;]";

  /** DX remediation guide when {@code @SecurityUserRoleEntity} lacks {@code @UserRoleCode}. */
  public static final String MSG_DB_RBAC_MISSING_USER_ROLE =
      "[Root Cause: @SecurityUserRoleEntity misses @UserRoleCode marker] -> [Class: %s] -> [Sample Fix: @UserRoleCode private String roleCode;]";

  /** DX remediation guide when {@code @SecurityPolicyEntity} lacks {@code @PolicyResource}. */
  public static final String MSG_DB_RBAC_MISSING_POLICY_RESOURCE =
      "[Root Cause: @SecurityPolicyEntity misses @PolicyResource marker] -> [Class: %s] -> [Sample Fix: @PolicyResource private String resourceName;]";

  /** DX remediation guide when {@code @SecurityPolicyEntity} lacks {@code @PolicyAllowedRoles}. */
  public static final String MSG_DB_RBAC_MISSING_POLICY_ROLES =
      "[Root Cause: @SecurityPolicyEntity misses @PolicyAllowedRoles marker] -> [Class: %s] -> [Sample Fix: @PolicyAllowedRoles private String allowedRoles;]";

  /** DX remediation guide when a single-valued DB RBAC marker is duplicated on multiple properties. */
  public static final String MSG_DB_RBAC_DUPLICATE_MARKER =
      "[Root Cause: Duplicate @%s marker on multiple properties] -> [Class: %s] -> [Sample Fix: Keep only one field/getter annotated with @%s]";

  /** DX remediation guide when entity misses {@code @Id} annotation. */
  public static final String MSG_DX_MISSING_ID =
      "[Root Cause: Missing @Id primary key] -> [Class: %s] -> [Sample Fix: @Id private UUID id;]";

  /** DX remediation guide when entity lacks a public/protected no-arg constructor. */
  public static final String MSG_DX_MISSING_CTOR =
      "[Root Cause: Missing no-arg constructor] -> [Class: %s] -> [Sample Fix: @NoArgsConstructor]";

  /** Error code when {@code @EntitySecurity.ownerField} does not exist on the entity. */
  public static final String ERR_OWNER_FIELD_CONFIG = "error.configuration.invalid.owner.field";

  /** Message when {@code @EntitySecurity.ownerField} references a missing field. */
  public static final String MSG_OWNER_FIELD_NOT_FOUND =
      "Fail-Fast Configuration Error: @EntitySecurity on '%s' references ownerField '%s', which does not exist in the entity hierarchy.";

  /** Error code when {@code @AutoSlug.sourceField} does not exist on the entity. */
  public static final String ERR_AUTO_SLUG_CONFIG = "error.configuration.invalid.auto.slug";

  /** Message when {@code @AutoSlug.sourceField} references a missing field. */
  public static final String MSG_AUTO_SLUG_FIELD_NOT_FOUND =
      "Fail-Fast Configuration Error: @AutoSlug on '%s.%s' references sourceField '%s', which does not exist in the entity hierarchy.";

  /** Error code when {@code @AutoRestController} lists an unknown endpoint token. */
  public static final String ERR_ENDPOINT_TOKEN_INVALID =
      "error.configuration.invalid.endpoint.token";

  /** Message when an endpoint name typo is detected without a close Levenshtein match. */
  public static final String MSG_ENDPOINT_TOKEN_UNKNOWN =
      "Fail-Fast Configuration Error: @AutoRestController on '%s' declares unknown endpoint token '%s'.";

  /** Message when an endpoint name typo has a close suggested match. */
  public static final String MSG_ENDPOINT_TOKEN_DID_YOU_MEAN =
      "Fail-Fast Configuration Error: @AutoRestController on '%s' declares unknown endpoint token '%s'. Did you mean '%s'?";

  /** Warning log when {@code @FieldSecurity} declares an empty {@code viewRoles} array. */
  public static final String LOG_FIELD_SECURITY_EMPTY_ROLES =
      "Security Warning: @FieldSecurity on '{}.{}' declares empty viewRoles(); field will be masked for all non-privileged callers.";

  /** Error code when SpEL expression runs without javac {@code -parameters} metadata in fail-fast mode. */
  public static final String ERR_SPEL_MISSING_PARAMETERS =
      "error.configuration.invalid.spel.parameters";

  /** Message when fail-fast SpEL parameter metadata check fails. */
  public static final String MSG_SPEL_MISSING_PARAMETERS =
      "Fail-Fast Configuration Error: Method '%s' lacks '-parameters' debug metadata required for SpEL key '%s'.";

  /** Maximum edit distance used when suggesting closest endpoint names. */
  public static final int MAX_ENDPOINT_SUGGESTION_DISTANCE = 3;
}
