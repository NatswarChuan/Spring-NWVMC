package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.module.security.util.FieldMaskingPrimitiveUtil;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper executing reflection-based field masking across {@code @FieldSecurity},
 * {@code @HumanPolicy}, and dynamic database {@code @PermissionFieldMask} rules.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class FieldMaskingExecutionHelper {

  private final HumanPolicyRegistryHelper humanPolicyRegistryHelper;
  private final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper;

  /**
   * Evaluates human-policy and dynamic DB field mask rules across hierarchy fields.
   *
   * @param target target instance
   * @param userRoles active caller authorities
   */
  public void evaluateDynamicHierarchyMasks(final Object target, final Set<String> userRoles) {
    final Class<?> targetClass = target.getClass();
    final boolean hasHumanPolicy = hasHumanPolicyForClass(targetClass);
    final boolean hasDbRbac = Objects.nonNull(this.databaseRbacProviderHelper);
    if (!isAnyDynamicMaskActive(hasHumanPolicy, hasDbRbac)) {
      return;
    }
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      if (hasHumanPolicy) {
        evaluateHumanPolicyMask(target, field, userRoles);
      }
      if (hasDbRbac) {
        evaluateDatabaseFieldMask(target, field, userRoles);
      }
    }
  }

  /**
   * Returns whether the class carries an active {@link HumanPolicyDefinitionDto}.
   *
   * @param targetClass entity class
   * @return {@code true} if policy registered
   */
  public boolean hasHumanPolicyForClass(final Class<?> targetClass) {
    if (Objects.isNull(this.humanPolicyRegistryHelper)) {
      return false;
    }
    return this.humanPolicyRegistryHelper.resolvePolicy(targetClass).isPresent();
  }

  /** Resolves optional human-policy field mask rule for an entity attribute. */
  public Optional<HumanFieldMaskPolicyDto> resolveHumanPolicyFieldMask(
      final Class<?> targetClass, final String fieldName) {
    if (Objects.isNull(this.humanPolicyRegistryHelper)) {
      return Optional.empty();
    }
    return this.humanPolicyRegistryHelper.resolveFieldMask(targetClass, fieldName);
  }

  /**
   * Evaluates {@code @FieldSecurity} masking, also unlocking unmasked view via DB field-mask
   * permissions when configured.
   *
   * @param target object containing field
   * @param field reflection field descriptor
   * @param userRoles caller authorities
   */
  public void evaluateAnnotationMask(
      final Object target, final Field field, final Set<String> userRoles) {
    final FieldSecurity annotation =
        AnnotationReflectionUtil.findAnnotation(field, FieldSecurity.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    final Set<String> dbPerms = resolveDbFieldMaskPermissions(target.getClass(), field.getName());
    if (hasAnnotationOrDbPermission(userRoles, annotation.viewRoles(), dbPerms)) {
      return;
    }
    maskFieldReflectively(target, field, resolveEffectivePattern(annotation));
  }

  /**
   * Evaluates database RBAC {@code @PermissionFieldMask} permissions for unannotated fields.
   *
   * @param target target instance
   * @param field target field
   * @param userRoles caller authorities
   */
  public void evaluateDatabaseFieldMask(
      final Object target, final Field field, final Set<String> userRoles) {
    if (AnnotationReflectionUtil.hasAnnotation(field, FieldSecurity.class.getName())) {
      return;
    }
    final Set<String> dbPerms = resolveDbFieldMaskPermissions(target.getClass(), field.getName());
    if (dbPerms.isEmpty()) {
      return;
    }
    if (hasAnyAuthorityInSet(userRoles, dbPerms)) {
      return;
    }
    maskFieldReflectively(target, field, AopConstant.MASK_DEFAULT_PATTERN);
  }

  /**
   * Evaluates and applies {@code @HumanPolicy} masking when caller lacks required roles.
   *
   * @param target target instance
   * @param field target field
   * @param userRoles caller authorities
   */
  public void evaluateHumanPolicyMask(
      final Object target, final Field field, final Set<String> userRoles) {
    if (Objects.isNull(humanPolicyRegistryHelper)) {
      return;
    }
    final Optional<HumanFieldMaskPolicyDto> maskOpt =
        humanPolicyRegistryHelper.resolveFieldMask(target.getClass(), field.getName());
    if (maskOpt.isEmpty()) {
      return;
    }
    final HumanFieldMaskPolicyDto maskDto = maskOpt.get();
    if (hasAnyRole(userRoles, maskDto.getViewRoles().toArray(new String[CommonConstant.ZERO]))) {
      return;
    }
    if (maskDto.isNullifyInsteadOfMask()) {
      maskFieldReflectively(target, field, null);
      return;
    }
    maskFieldReflectively(target, field, maskDto.getMaskPattern());
  }

  /**
   * Resolves DB field mask permissions if dynamic database RBAC is wired.
   *
   * @param entityClass target entity class
   * @param fieldName attribute name
   * @return permission code set
   */
  public Set<String> resolveDbFieldMaskPermissions(
      final Class<?> entityClass, final String fieldName) {
    if (Objects.isNull(this.databaseRbacProviderHelper)) {
      return Collections.emptySet();
    }
    return this.databaseRbacProviderHelper.resolveDatabaseFieldMaskPermissions(
        entityClass, fieldName);
  }

  /**
   * Determines whether caller possesses static view roles or DB field-mask permissions.
   *
   * @param userRoles caller authorities
   * @param staticRoles {@code @FieldSecurity.viewRoles()}
   * @param dbPerms database field mask permissions
   * @return {@code true} when unmasked access is permitted
   */
  public boolean hasAnnotationOrDbPermission(
      final Set<String> userRoles, final String[] staticRoles, final Set<String> dbPerms) {
    if (hasAnyAuthorityInSet(userRoles, dbPerms)) {
      return true;
    }
    if (hasStaticViewRoles(staticRoles)) {
      return hasAnyRole(userRoles, staticRoles);
    }
    return dbPerms.isEmpty();
  }

  /**
   * Checks whether either a human policy or dynamic database RBAC mask rule is active.
   *
   * @param hasHumanPolicy human policy flag
   * @param hasDbRbac database RBAC provider presence flag
   * @return {@code true} if either dynamic masking channel is active
   */
  public boolean isAnyDynamicMaskActive(
      final boolean hasHumanPolicy, final boolean hasDbRbac) {
    if (hasHumanPolicy) {
      return true;
    }
    return hasDbRbac;
  }

  /**
   * Returns {@code true} when {@code staticRoles} contains at least one explicit role entry.
   *
   * @param staticRoles configured {@code @FieldSecurity.viewRoles()} array
   * @return {@code true} if non-empty
   */
  public boolean hasStaticViewRoles(final String[] staticRoles) {
    if (Objects.isNull(staticRoles)) {
      return false;
    }
    return staticRoles.length > CommonConstant.ZERO;
  }

  /**
   * Resolves effective mask replacement pattern or {@code null} when nullification is selected.
   *
   * @param annotation FieldSecurity annotation instance
   * @return pattern string or {@code null}
   */
  public String resolveEffectivePattern(final FieldSecurity annotation) {
    if (annotation.nullifyInsteadOfMask()) {
      return null;
    }
    return annotation.maskPattern();
  }

  /**
   * Safely sets field accessibility and replaces or nullifies its value, assigning typed zero
   * defaults when the declared field type is a Java primitive.
   *
   * @param target object instance
   * @param field target field
   * @param maskPattern replacement string or {@code null}
   */
  public void maskFieldReflectively(
      final Object target, final Field field, final String maskPattern) {
    try {
      field.trySetAccessible();
      if (field.getType().isPrimitive()) {
        FieldMaskingPrimitiveUtil.maskPrimitiveField(target, field);
        return;
      }
      if (Objects.isNull(maskPattern)) {
        field.set(target, null);
        return;
      }
      if (field.getType().equals(String.class)) {
        field.set(target, maskPattern);
        return;
      }
      field.set(target, null);
    } catch (final IllegalAccessException ex) {
      log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    }
  }

  /**
   * Checks whether caller holds at least one required role.
   *
   * @param userRoles caller authority set
   * @param requiredRoles required roles array
   * @return {@code true} if authorized or empty
   */
  public boolean hasAnyRole(final Set<String> userRoles, final String[] requiredRoles) {
    if (Objects.isNull(requiredRoles)) {
      return true;
    }
    if (requiredRoles.length == CommonConstant.ZERO) {
      return true;
    }
    return FieldMaskingPrimitiveUtil.hasMatchingRole(userRoles, requiredRoles);
  }

  /**
   * Checks whether caller holds an explicitly configured security bypass role, returning {@code
   * false} whenever the bypass list or caller role set is null or empty (fail-closed).
   *
   * @param userRoles caller authority set
   * @param bypassRoles configured bypass role names
   * @return {@code true} only when caller holds an explicit bypass role
   */
  public boolean hasAnyBypassRole(final Set<String> userRoles, final String[] bypassRoles) {
    return FieldMaskingPrimitiveUtil.hasAnyBypassRole(userRoles, bypassRoles);
  }

  /**
   * Checks whether caller holds any permission in the provided set.
   *
   * @param userRoles caller authorities
   * @param permissions required permission set
   * @return {@code true} on overlap
   */
  public boolean hasAnyAuthorityInSet(final Set<String> userRoles, final Set<String> permissions) {
    return FieldMaskingPrimitiveUtil.hasAnyAuthorityInSet(userRoles, permissions);
  }
}
