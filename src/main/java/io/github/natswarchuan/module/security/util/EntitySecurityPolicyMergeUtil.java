package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.util.Objects;

/**
 * Pure stateless utility composing {@link EntitySecurity} annotations with co-declared {@code
 * @HumanPolicy} / YAML security role overrides without null-array NPEs or privilege escalation.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class EntitySecurityPolicyMergeUtil {

  private EntitySecurityPolicyMergeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Merges non-empty role arrays from {@code policyMetadata} onto the base {@link EntitySecurity}
   * metadata while preserving {@code permitAll = true} for per-operation evaluation (write/delete
   * rules are enforced independently by {@code EntitySecurityEvaluatorHelper}).
   */
  public static EntitySecurityMetadataDto mergeSecurityWithPolicy(
      final EntitySecurity security, final EntitySecurityMetadataDto policyMetadata) {
    final String[] readRoles =
        resolveMergedRoles(security.readRoles(), extractReadRoles(policyMetadata));
    final String[] writeRoles =
        resolveMergedRoles(security.writeRoles(), extractWriteRoles(policyMetadata));
    final String[] deleteRoles =
        resolveMergedRoles(security.deleteRoles(), extractDeleteRoles(policyMetadata));
    return EntitySecurityMetadataDto.builder()
        .hasSecurityAnnotation(true)
        .permitAll(security.permitAll())
        .readRoles(readRoles)
        .writeRoles(writeRoles)
        .deleteRoles(deleteRoles)
        .permissions(security.permissions())
        .build();
  }

  /** Selects non-empty override role array or falls back to non-null base roles. */
  public static String[] resolveMergedRoles(final String[] baseRoles, final String[] overrideRoles) {
    if (isNonEmptyArray(overrideRoles)) {
      return overrideRoles;
    }
    if (Objects.nonNull(baseRoles)) {
      return baseRoles;
    }
    return new String[CommonConstant.ZERO];
  }

  /** Returns {@code true} when {@code roles} is non-null and contains at least one element. */
  public static boolean isNonEmptyArray(final String[] roles) {
    if (Objects.isNull(roles)) {
      return false;
    }
    return roles.length > CommonConstant.ZERO;
  }

  /** Safely extracts {@code readRoles} from nullable policy metadata. */
  public static String[] extractReadRoles(final EntitySecurityMetadataDto policyMetadata) {
    if (Objects.isNull(policyMetadata)) {
      return null;
    }
    return policyMetadata.getReadRoles();
  }

  /** Safely extracts {@code writeRoles} from nullable policy metadata. */
  public static String[] extractWriteRoles(final EntitySecurityMetadataDto policyMetadata) {
    if (Objects.isNull(policyMetadata)) {
      return null;
    }
    return policyMetadata.getWriteRoles();
  }

  /** Safely extracts {@code deleteRoles} from nullable policy metadata. */
  public static String[] extractDeleteRoles(final EntitySecurityMetadataDto policyMetadata) {
    if (Objects.isNull(policyMetadata)) {
      return null;
    }
    return policyMetadata.getDeleteRoles();
  }

  /** Allows anonymous entry only when {@code permitAll = true}, no DB policy, and empty roles. */
  public static boolean isPermitAllForOperation(
      final EntitySecurityMetadataDto metadata,
      final boolean hasDbPolicy,
      final java.util.Set<String> operationRequiredRoles) {
    if (!metadata.isPermitAll()) {
      return false;
    }
    if (hasDbPolicy) {
      return false;
    }
    if (Objects.isNull(operationRequiredRoles)) {
      return true;
    }
    return operationRequiredRoles.isEmpty();
  }

  /** Checks whether a {@link io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto} has roles. */
  public static boolean hasAnyPolicyRoles(
      final io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto def) {
    if (!def.getReadRoles().isEmpty()) {
      return true;
    }
    if (!def.getWriteRoles().isEmpty()) {
      return true;
    }
    return !def.getDeleteRoles().isEmpty();
  }
}
