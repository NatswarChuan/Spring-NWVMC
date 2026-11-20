package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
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
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacPolicyEntityMetaDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java reflection utility introspecting JPA metamodel entities annotated for database-driven
 * RBAC and assembling {@link DatabaseRbacEntityDescriptorDto} descriptors.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DatabaseRbacMetadataUtil {

  private DatabaseRbacMetadataUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Scans registered JPA metamodel entities to construct a compiled DB RBAC entity descriptor.
   *
   * @param entityManager JPA EntityManager container handle
   * @return immutable {@link DatabaseRbacEntityDescriptorDto}
   */
  public static DatabaseRbacEntityDescriptorDto discoverDescriptor(
      final EntityManager entityManager) {
    if (Objects.isNull(entityManager)) {
      return DatabaseRbacEntityDescriptorDto.builder().build();
    }
    final Set<Class<?>> entityClasses = new LinkedHashSet<>();
    for (final EntityType<?> entityType : entityManager.getMetamodel().getEntities()) {
      entityClasses.add(entityType.getJavaType());
    }
    return buildDescriptorFromClasses(entityClasses);
  }

  /**
   * Builds a {@link DatabaseRbacEntityDescriptorDto} from a candidate set of entity classes.
   *
   * @param entityClasses candidate JPA entity classes
   * @return compiled {@link DatabaseRbacEntityDescriptorDto}
   */
  public static DatabaseRbacEntityDescriptorDto buildDescriptorFromClasses(
      final Set<Class<?>> entityClasses) {
    final DatabaseRbacEntityDescriptorDto.DatabaseRbacEntityDescriptorDtoBuilder builder =
        DatabaseRbacEntityDescriptorDto.builder();
    final List<DatabaseRbacPolicyEntityMetaDto> policyList = new ArrayList<>();
    final Set<Class<?>> tracked = new LinkedHashSet<>();
    for (final Class<?> candidate : entityClasses) {
      inspectCandidateEntity(candidate, builder, policyList);
      if (isAnyRbacEntity(candidate)) {
        tracked.add(candidate);
      }
    }
    return builder
        .policyEntities(Collections.unmodifiableList(policyList))
        .trackedClasses(Collections.unmodifiableSet(tracked))
        .build();
  }

  /**
   * Checks whether an entity class carries any declarative database RBAC entity annotation.
   *
   * @param candidate target class to inspect
   * @return {@code true} when annotated with any DB RBAC entity marker
   */
  public static boolean isAnyRbacEntity(final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    if (AnnotationReflectionUtil.hasAnnotation(candidate, SecurityRoleEntity.class.getName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(
        candidate, SecurityPermissionEntity.class.getName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(
        candidate, SecurityUserRoleEntity.class.getName())) {
      return true;
    }
    return AnnotationReflectionUtil.hasAnnotation(candidate, SecurityPolicyEntity.class.getName());
  }

  /**
   * Inspects one entity class for role, permission, user-role, or policy annotations and populates
   * builder metadata.
   *
   * @param candidate candidate JPA entity class
   * @param builder descriptor builder to mutate
   * @param policyList accumulator list for {@link SecurityPolicyEntity} metadata
   */
  public static void inspectCandidateEntity(
      final Class<?> candidate,
      final DatabaseRbacEntityDescriptorDto.DatabaseRbacEntityDescriptorDtoBuilder builder,
      final List<DatabaseRbacPolicyEntityMetaDto> policyList) {
    if (Objects.isNull(candidate)) {
      return;
    }
    bindRoleEntityIfPresent(candidate, builder);
    bindPermissionEntityIfPresent(candidate, builder);
    bindUserRoleEntityIfPresent(candidate, builder);
    bindPolicyEntityIfPresent(candidate, policyList);
  }

  /**
   * Binds {@link SecurityRoleEntity} metadata fields if annotation is present.
   *
   * @param candidate entity class candidate
   * @param builder descriptor builder
   */
  public static void bindRoleEntityIfPresent(
      final Class<?> candidate,
      final DatabaseRbacEntityDescriptorDto.DatabaseRbacEntityDescriptorDtoBuilder builder) {
    if (!AnnotationReflectionUtil.hasAnnotation(candidate, SecurityRoleEntity.class.getName())) {
      return;
    }
    builder.roleEntityClass(candidate);
    builder.roleCodeProperty(findMarkedPropertyName(candidate, RoleCode.class));
    builder.roleNameProperty(findMarkedPropertyName(candidate, RoleName.class));
    builder.rolePermissionsProperty(findMarkedPropertyName(candidate, RolePermissions.class));
  }

  /**
   * Binds {@link SecurityPermissionEntity} metadata fields if annotation is present.
   *
   * @param candidate entity class candidate
   * @param builder descriptor builder
   */
  public static void bindPermissionEntityIfPresent(
      final Class<?> candidate,
      final DatabaseRbacEntityDescriptorDto.DatabaseRbacEntityDescriptorDtoBuilder builder) {
    if (!AnnotationReflectionUtil.hasAnnotation(
        candidate, SecurityPermissionEntity.class.getName())) {
      return;
    }
    builder.permissionEntityClass(candidate);
    builder.permissionCodeProperty(findMarkedPropertyName(candidate, PermissionCode.class));
    builder.permissionResourceProperty(findMarkedPropertyName(candidate, PermissionResource.class));
    builder.permissionActionProperty(findMarkedPropertyName(candidate, PermissionAction.class));
    builder.permissionFieldMaskProperty(
        findMarkedPropertyName(candidate, PermissionFieldMask.class));
  }

  /**
   * Binds {@link SecurityUserRoleEntity} metadata fields if annotation is present and enabled.
   *
   * @param candidate entity class candidate
   * @param builder descriptor builder
   */
  public static void bindUserRoleEntityIfPresent(
      final Class<?> candidate,
      final DatabaseRbacEntityDescriptorDto.DatabaseRbacEntityDescriptorDtoBuilder builder) {
    if (!AnnotationReflectionUtil.hasAnnotation(candidate, SecurityUserRoleEntity.class.getName())) {
      return;
    }
    final SecurityUserRoleEntity marker =
        AnnotationReflectionUtil.findAnnotation(candidate, SecurityUserRoleEntity.class);
    final boolean enabled = resolveUserRoleEnabled(marker);
    builder.userRoleEntityClass(candidate);
    builder.userRoleSubjectProperty(findMarkedPropertyName(candidate, UserRoleSubject.class));
    builder.userRoleCodeProperty(findMarkedPropertyName(candidate, UserRoleCode.class));
    builder.userRoleTenantProperty(findMarkedPropertyName(candidate, UserRoleTenantId.class));
    builder.userRoleEnabled(enabled);
  }

  /**
   * Binds {@link SecurityPolicyEntity} metadata fields if annotation is present.
   *
   * @param candidate entity class candidate
   * @param policyList accumulator list for discovered policy entities
   */
  public static void bindPolicyEntityIfPresent(
      final Class<?> candidate, final List<DatabaseRbacPolicyEntityMetaDto> policyList) {
    if (!AnnotationReflectionUtil.hasAnnotation(candidate, SecurityPolicyEntity.class.getName())) {
      return;
    }
    final SecurityPolicyEntity marker =
        AnnotationReflectionUtil.findAnnotation(candidate, SecurityPolicyEntity.class);
    final int priority = resolvePolicyPriority(marker);
    policyList.add(
        DatabaseRbacPolicyEntityMetaDto.builder()
            .policyEntityClass(candidate)
            .resourceProperty(findMarkedPropertyName(candidate, PolicyResource.class))
            .actionProperty(findMarkedPropertyName(candidate, PolicyAction.class))
            .allowedRolesProperty(findMarkedPropertyName(candidate, PolicyAllowedRoles.class))
            .effectProperty(findMarkedPropertyName(candidate, PolicyEffect.class))
            .priority(priority)
            .build());
  }

  /**
   * Resolves whether {@link SecurityUserRoleEntity} scanning is enabled.
   *
   * @param marker optional annotation instance
   * @return {@code true} when enabled or absent
   */
  public static boolean resolveUserRoleEnabled(final SecurityUserRoleEntity marker) {
    if (Objects.isNull(marker)) {
      return true;
    }
    return marker.enabled();
  }

  /**
   * Resolves relative evaluation priority for a {@link SecurityPolicyEntity}.
   *
   * @param marker optional annotation instance
   * @return configured priority or default {@code 100}
   */
  public static int resolvePolicyPriority(final SecurityPolicyEntity marker) {
    if (Objects.isNull(marker)) {
      return DatabaseRbacConstant.DEFAULT_PRIORITY;
    }
    return marker.priority();
  }

  /**
   * Locates the first property name annotated with the specified marker annotation via field or
   * getter method.
   *
   * @param entityClass target entity class
   * @param annotationType field or getter marker annotation
   * @return property name or {@code null} when absent
   */
  public static String findMarkedPropertyName(
      final Class<?> entityClass, final Class<? extends Annotation> annotationType) {
    final List<Field> annotatedFields =
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(entityClass, annotationType);
    if (!annotatedFields.isEmpty()) {
      return annotatedFields.get(CommonConstant.ZERO).getName();
    }
    for (final Method method : entityClass.getMethods()) {
      if (method.isAnnotationPresent(annotationType)) {
        return DatabaseRbacPropertyUtil.derivePropertyNameFromGetter(method.getName());
      }
    }
    return null;
  }
}
