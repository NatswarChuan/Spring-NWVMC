package io.github.natswarchuan.module.security.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.common.util.SamplePlainUnsecuredEntity;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying DB RBAC metadata discovery, token extraction, and Fail-Fast developer
 * diagnostics across {@link DatabaseRbacMetadataUtil}, {@link DatabaseRbacPropertyUtil}, and
 * {@link DatabaseRbacFailFastValidatorUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class DatabaseRbacMetadataAndValidatorTest {

  @Test
  @DisplayName("buildDescriptorFromClasses discovers role, permission, user-role, and policy schemas")
  public void buildDescriptorFromClasses_DiscoversCompleteSchema() {
    final Set<Class<?>> entityClasses = new LinkedHashSet<>();
    entityClasses.add(SampleRbacRoleEntity.class);
    entityClasses.add(SampleRbacPermissionEntity.class);
    entityClasses.add(SampleRbacUserRoleEntity.class);
    entityClasses.add(SampleRbacPolicyEntity.class);
    entityClasses.add(SamplePlainUnsecuredEntity.class);

    final DatabaseRbacEntityDescriptorDto descriptor =
        DatabaseRbacMetadataUtil.buildDescriptorFromClasses(entityClasses);

    assertThat(descriptor.getRoleEntityClass()).isEqualTo(SampleRbacRoleEntity.class);
    assertThat(descriptor.getRoleCodeProperty()).isNotBlank();
    assertThat(descriptor.getPermissionEntityClass()).isEqualTo(SampleRbacPermissionEntity.class);
    assertThat(descriptor.getUserRoleEntityClass()).isEqualTo(SampleRbacUserRoleEntity.class);
    assertThat(descriptor.isUserRoleEnabled()).isTrue();
    assertThat(descriptor.getPolicyEntities()).hasSize(1);
    assertThat(descriptor.getTrackedClasses())
        .containsExactlyInAnyOrder(
            SampleRbacRoleEntity.class,
            SampleRbacPermissionEntity.class,
            SampleRbacUserRoleEntity.class,
            SampleRbacPolicyEntity.class);
    assertThat(DatabaseRbacMetadataUtil.isAnyRbacEntity(SamplePlainUnsecuredEntity.class))
        .isFalse();
  }

  @Test
  @DisplayName("extractTokensProperty unpacks nested Permission entities and CSV role strings")
  public void extractTokensProperty_ExtractsNestedPermissionsAndCsvRoles() {
    final SampleRbacPermissionEntity permRead =
        SampleRbacPermissionEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.PERM_DOC_EXPORT)
            .resource(TestSecurityRbacConstant.RESOURCE_DB_PROTECTED)
            .action(DatabaseRbacConstant.ACTION_READ)
            .fieldMasks(TestSecurityRbacConstant.FIELD_SSN)
            .build();
    final SampleRbacPermissionEntity permMask =
        SampleRbacPermissionEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.PERM_PII_SSN_UNMASK)
            .build();
    final SampleRbacRoleEntity role =
        SampleRbacRoleEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER)
            .name(TestSecurityRbacConstant.ROLE_NAME_FINANCE_MANAGER)
            .permissions(Set.of(permRead, permMask))
            .build();

    final DatabaseRbacEntityDescriptorDto descriptor =
        DatabaseRbacMetadataUtil.buildDescriptorFromClasses(Set.of(SampleRbacRoleEntity.class));
    final Set<String> tokens =
        DatabaseRbacPropertyUtil.extractTokensProperty(role, descriptor.getRolePermissionsProperty());

    assertThat(tokens)
        .containsExactlyInAnyOrder(
            TestSecurityRbacConstant.PERM_DOC_EXPORT, TestSecurityRbacConstant.PERM_PII_SSN_UNMASK);
    assertThat(
            DatabaseRbacPropertyUtil.matchesPattern(
                DatabaseRbacConstant.WILDCARD_TOKEN, TestSecurityRbacConstant.RESOURCE_DB_PROTECTED))
        .isTrue();
    assertThat(
            DatabaseRbacPropertyUtil.matchesPattern(
                TestSecurityRbacConstant.RESOURCE_DB_PROTECTED,
                TestSecurityRbacConstant.RESOURCE_DB_PROTECTED))
        .isTrue();
  }

  @Test
  @DisplayName("validateDatabaseRbacAnnotations emits Fail-Fast DX diagnostics with Sample Fix")
  public void validateDatabaseRbacAnnotations_ThrowsFailFastDiagnosticsOnMissingMarkers() {
    assertThatThrownBy(
            () ->
                DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(
                    InvalidMissingRoleCodeEntity.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasFieldOrPropertyWithValue("errorCode", DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER)
        .hasMessageContaining(TestSecurityRbacConstant.DX_ROOT_CAUSE_PREFIX)
        .hasMessageContaining(TestSecurityRbacConstant.DX_SAMPLE_FIX_PREFIX)
        .hasMessageContaining(InvalidMissingRoleCodeEntity.class.getSimpleName());

    assertThatThrownBy(
            () ->
                DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(
                    InvalidMissingPermissionCodeEntity.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasFieldOrPropertyWithValue("errorCode", DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER)
        .hasMessageContaining(TestSecurityRbacConstant.DX_SAMPLE_FIX_PREFIX);

    assertThatThrownBy(
            () ->
                DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(
                    InvalidMissingUserSubjectEntity.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasFieldOrPropertyWithValue("errorCode", DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER)
        .hasMessageContaining(TestSecurityRbacConstant.DX_SAMPLE_FIX_PREFIX);

    assertThatThrownBy(
            () ->
                DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(
                    InvalidMissingPolicyRolesEntity.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasFieldOrPropertyWithValue("errorCode", DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER)
        .hasMessageContaining(TestSecurityRbacConstant.DX_SAMPLE_FIX_PREFIX);
  }

  @Test
  @DisplayName("validateDatabaseRbacAnnotations rejects duplicate single-valued markers fail-fast")
  public void validateDatabaseRbacAnnotations_ThrowsFailFastOnDuplicateMarkers() {
    assertThatThrownBy(
            () ->
                DatabaseRbacFailFastValidatorUtil.validateDatabaseRbacAnnotations(
                    InvalidDuplicateRoleCodeEntity.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasFieldOrPropertyWithValue("errorCode", DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER)
        .hasMessageContaining("Duplicate @RoleCode")
        .hasMessageContaining(InvalidDuplicateRoleCodeEntity.class.getSimpleName())
        .hasMessageContaining(TestSecurityRbacConstant.DX_SAMPLE_FIX_PREFIX);
  }
}
