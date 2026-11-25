package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.PermissionAction;
import io.github.natswarchuan.core.annotation.PermissionCode;
import io.github.natswarchuan.core.annotation.PermissionFieldMask;
import io.github.natswarchuan.core.annotation.PermissionResource;
import io.github.natswarchuan.core.annotation.PolicyAction;
import io.github.natswarchuan.core.annotation.PolicyAllowedRoles;
import io.github.natswarchuan.core.annotation.PolicyEffect;
import io.github.natswarchuan.core.annotation.PolicyResource;
import io.github.natswarchuan.core.annotation.RoleCode;
import io.github.natswarchuan.core.annotation.RoleName;
import io.github.natswarchuan.core.annotation.RolePermissions;
import io.github.natswarchuan.core.annotation.SecurityPermissionEntity;
import io.github.natswarchuan.core.annotation.SecurityPolicyEntity;
import io.github.natswarchuan.core.annotation.SecurityRoleEntity;
import io.github.natswarchuan.core.annotation.SecurityUserRoleEntity;
import io.github.natswarchuan.core.annotation.UserRoleCode;
import io.github.natswarchuan.core.annotation.UserRoleSubject;
import io.github.natswarchuan.core.annotation.UserRoleTenantId;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
    assertAtMostOneMarker(entityClass, RoleCode.class);
    assertAtMostOneMarker(entityClass, RoleName.class);
    assertAtMostOneMarker(entityClass, RolePermissions.class);
  }

  /**
   * Validates {@code @SecurityPermissionEntity} has a unique {@code @PermissionCode} marker and no
   * duplicated optional markers.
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
    assertAtMostOneMarker(entityClass, PermissionCode.class);
    assertAtMostOneMarker(entityClass, PermissionResource.class);
    assertAtMostOneMarker(entityClass, PermissionAction.class);
    assertAtMostOneMarker(entityClass, PermissionFieldMask.class);
  }

  /**
   * Validates enabled {@code @SecurityUserRoleEntity} has unique {@code @UserRoleSubject},
   * {@code @UserRoleCode}, and optional {@code @UserRoleTenantId} markers.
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
    assertAtMostOneMarker(entityClass, UserRoleSubject.class);
    assertAtMostOneMarker(entityClass, UserRoleCode.class);
    assertAtMostOneMarker(entityClass, UserRoleTenantId.class);
  }

  /**
   * Validates {@code @SecurityPolicyEntity} has unique {@code @PolicyResource},
   * {@code @PolicyAllowedRoles}, and optional action/effect markers.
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
    assertAtMostOneMarker(entityClass, PolicyResource.class);
    assertAtMostOneMarker(entityClass, PolicyAction.class);
    assertAtMostOneMarker(entityClass, PolicyAllowedRoles.class);
    assertAtMostOneMarker(entityClass, PolicyEffect.class);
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

  /**
   * Rejects duplicate single-valued DB RBAC markers declared on multiple distinct properties.
   *
   * @param entityClass entity class under inspection
   * @param markerAnnotation single-valued marker annotation type
   */
  public static void assertAtMostOneMarker(
      final Class<?> entityClass, final Class<? extends Annotation> markerAnnotation) {
    final int count = countDistinctMarkedProperties(entityClass, markerAnnotation);
    if (count <= CommonConstant.ONE) {
      return;
    }
    final String markerName = markerAnnotation.getSimpleName();
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_DB_RBAC_MARKER,
        String.format(
            DiagnosticsFailFastConstant.MSG_DB_RBAC_DUPLICATE_MARKER,
            markerName,
            entityClass.getSimpleName(),
            markerName));
  }

  /**
   * Counts distinct property names annotated with a DB RBAC marker via field or getter method.
   *
   * @param entityClass target entity class
   * @param markerAnnotation marker annotation class
   * @return count of unique annotated properties
   */
  public static int countDistinctMarkedProperties(
      final Class<?> entityClass, final Class<? extends Annotation> markerAnnotation) {
    final Set<String> propertyNames = new HashSet<>();
    final List<Field> annotatedFields =
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(entityClass, markerAnnotation);
    for (final Field field : annotatedFields) {
      propertyNames.add(field.getName());
    }
    collectAnnotatedGetterProperties(entityClass, markerAnnotation, propertyNames);
    return propertyNames.size();
  }

  /**
   * Collects property names derived from getter methods annotated with the given marker.
   *
   * @param entityClass target entity class
   * @param markerAnnotation marker annotation class
   * @param propertyNames mutable set collecting unique property names
   */
  public static void collectAnnotatedGetterProperties(
      final Class<?> entityClass,
      final Class<? extends Annotation> markerAnnotation,
      final Set<String> propertyNames) {
    for (final Method method : entityClass.getMethods()) {
      if (!method.isAnnotationPresent(markerAnnotation)) {
        continue;
      }
      final String derived =
          DatabaseRbacPropertyUtil.derivePropertyNameFromGetter(method.getName());
      if (Objects.nonNull(derived)) {
        propertyNames.add(derived);
      }
    }
  }
}
