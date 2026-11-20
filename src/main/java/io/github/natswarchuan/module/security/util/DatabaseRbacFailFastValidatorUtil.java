package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.PermissionCode;
import io.github.natswarchuan.core.annotation.PolicyAllowedRoles;
import io.github.natswarchuan.core.annotation.PolicyResource;
import io.github.natswarchuan.core.annotation.RoleCode;
import io.github.natswarchuan.core.annotation.SecurityPermissionEntity;
import io.github.natswarchuan.core.annotation.SecurityPolicyEntity;
import io.github.natswarchuan.core.annotation.SecurityRoleEntity;
import io.github.natswarchuan.core.annotation.SecurityUserRoleEntity;
import io.github.natswarchuan.core.annotation.UserRoleCode;
import io.github.natswarchuan.core.annotation.UserRoleSubject;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.annotation.Annotation;
import java.util.Objects;

/**
 * Fail-Fast developer diagnostics utility verifying declarative database RBAC entity markers and
 * emitting actionable {@code [Root Cause] -> [Class/Field] -> [Sample Fix]} remediation messages.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DatabaseRbacFailFastValidatorUtil {

  private DatabaseRbacFailFastValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates declarative database RBAC annotations on an entity class during startup.
   *
   * @param entityClass candidate entity class
   * @throws InvalidConfigurationException when mandatory DB RBAC property markers are absent
   */
  public static void validateDatabaseRbacAnnotations(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    validateRoleEntity(entityClass);
    validatePermissionEntity(entityClass);
    validateUserRoleEntity(entityClass);
    validatePolicyEntity(entityClass);
  }

  /**
   * Validates {@code @SecurityRoleEntity} has a {@code @RoleCode} marker.
   *
   * @param entityClass entity class
   */
  public static void validateRoleEntity(final Class<?> entityClass) {
    if (!AnnotationReflectionUtil.hasAnnotation(entityClass, SecurityRoleEntity.class.getName())) {
      return;
    }
    assertMarkerPresent(
        entityClass, RoleCode.class, DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_ROLE_CODE);
  }

  /**
   * Validates {@code @SecurityPermissionEntity} has a {@code @PermissionCode} marker.
   *
   * @param entityClass entity class
   */
  public static void validatePermissionEntity(final Class<?> entityClass) {
    if (!AnnotationReflectionUtil.hasAnnotation(
        entityClass, SecurityPermissionEntity.class.getName())) {
      return;
    }
    assertMarkerPresent(
        entityClass,
        PermissionCode.class,
        DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_PERMISSION_CODE);
  }

  /**
   * Validates enabled {@code @SecurityUserRoleEntity} has {@code @UserRoleSubject} and
   * {@code @UserRoleCode}.
   *
   * @param entityClass entity class
   */
  public static void validateUserRoleEntity(final Class<?> entityClass) {
    if (!AnnotationReflectionUtil.hasAnnotation(
        entityClass, SecurityUserRoleEntity.class.getName())) {
      return;
    }
    final SecurityUserRoleEntity marker =
        AnnotationReflectionUtil.findAnnotation(entityClass, SecurityUserRoleEntity.class);
    if (!DatabaseRbacMetadataUtil.resolveUserRoleEnabled(marker)) {
      return;
    }
    assertMarkerPresent(
        entityClass,
        UserRoleSubject.class,
        DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_USER_SUBJECT);
    assertMarkerPresent(
        entityClass,
        UserRoleCode.class,
        DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_USER_ROLE);
  }

  /**
   * Validates {@code @SecurityPolicyEntity} has {@code @PolicyResource} and
   * {@code @PolicyAllowedRoles}.
   *
   * @param entityClass entity class
   */
  public static void validatePolicyEntity(final Class<?> entityClass) {
    if (!AnnotationReflectionUtil.hasAnnotation(
        entityClass, SecurityPolicyEntity.class.getName())) {
      return;
    }
    assertMarkerPresent(
        entityClass,
        PolicyResource.class,
        DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_POLICY_RESOURCE);
    assertMarkerPresent(
        entityClass,
        PolicyAllowedRoles.class,
        DiagnosticsFailFastConstant.MSG_DB_RBAC_MISSING_POLICY_ROLES);
  }

  /**
   * Verifies that a marked property exists via field or getter annotation.
   *
   * @param entityClass entity class under inspection
   * @param markerAnnotation mandatory marker annotation type
   * @param messageTemplate formatted remediation template
   */
  public static void assertMarkerPresent(
      final Class<?> entityClass,
      final Class<? extends Annotation> markerAnnotation,
      final String messageTemplate) {
    final String propName =
        DatabaseRbacMetadataUtil.findMarkedPropertyName(entityClass, markerAnnotation);
    if (Objects.nonNull(propName)) {
      return;
    }
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER,
        String.format(messageTemplate, entityClass.getSimpleName()));
  }
}
