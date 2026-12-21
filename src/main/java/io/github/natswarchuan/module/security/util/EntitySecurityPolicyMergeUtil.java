package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.util.Objects;

/**
 * Pure stateless utility composing {@link EntitySecurity} annotations with co-declared {@code
 * @HumanPolicy} / YAML security role overrides.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-22
 */
public final class EntitySecurityPolicyMergeUtil {

  private EntitySecurityPolicyMergeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Merges non-empty role arrays from {@code policyMetadata} onto the base {@link EntitySecurity}
   * metadata (policy/YAML takes precedence over the annotation defaults).
   *
   * @param security base {@link EntitySecurity} annotation
   * @param policyMetadata resolved {@code @HumanPolicy} / YAML metadata (nullable)
   * @return merged metadata descriptor
   */
  public static EntitySecurityMetadataDto mergeSecurityWithPolicy(
      final EntitySecurity security, final EntitySecurityMetadataDto policyMetadata) {
    String[] readRoles = security.readRoles();
    String[] writeRoles = security.writeRoles();
    String[] deleteRoles = security.deleteRoles();
    boolean permitAll = security.permitAll();
    if (Objects.nonNull(policyMetadata)) {
      if (policyMetadata.getReadRoles().length > CommonConstant.ZERO) {
        readRoles = policyMetadata.getReadRoles();
        permitAll = false;
      }
      if (policyMetadata.getWriteRoles().length > CommonConstant.ZERO) {
        writeRoles = policyMetadata.getWriteRoles();
        permitAll = false;
      }
      if (policyMetadata.getDeleteRoles().length > CommonConstant.ZERO) {
        deleteRoles = policyMetadata.getDeleteRoles();
        permitAll = false;
      }
    }
    return EntitySecurityMetadataDto.builder()
        .hasSecurityAnnotation(true)
        .permitAll(permitAll)
        .readRoles(readRoles)
        .writeRoles(writeRoles)
        .deleteRoles(deleteRoles)
        .permissions(security.permissions())
        .build();
  }
}
