package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.module.security.dto.FieldPolicyCheckDto;
import io.github.natswarchuan.module.security.helper.FieldMaskingExecutionHelper;
import java.lang.reflect.Field;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Pure Java stateless utility checking whether an authenticated principal holds visibility
 * permission for protected fields before analytics, distinct, aggregation, or diff exposure.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class FieldSecurityPolicyUtil {

  private FieldSecurityPolicyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves dot-separated field path to its leaf {@link Field} descriptor across class
   * hierarchies cleanly.
   *
   * @param entityClass root entity class
   * @param fieldPath attribute or association dot-path
   * @return resolved leaf {@link Field} or {@code null} when unknown
   */
  public static Field resolveLeafField(final Class<?> entityClass, final String fieldPath) {
    if (Objects.isNull(entityClass)) {
      return null;
    }
    if (Objects.isNull(fieldPath)) {
      return null;
    }
    final String[] segments = fieldPath.trim().split(CommonConstant.DOT_REGEX);
    Class<?> currentClass = entityClass;
    Field resolved = null;
    for (final String segment : segments) {
      resolved = ReflectionMetadataCacheUtil.resolveFieldByName(currentClass, segment);
      if (Objects.isNull(resolved)) {
        return null;
      }
      currentClass = resolved.getType();
    }
    return resolved;
  }

  /**
   * Evaluates whether {@code userRoles} satisfies {@code @FieldSecurity}, {@code @HumanPolicy}, or
   * DB {@code @PermissionFieldMask} visibility rules on a leaf field path.
   *
   * @param entityClass root entity class
   * @param fieldPath target field or dot-path
   * @param executionHelper field masking execution helper
   * @return {@code true} if caller may inspect or aggregate raw unmasked values
   */
  public static boolean canCallerViewField(
      final Class<?> entityClass,
      final String fieldPath,
      final FieldMaskingExecutionHelper executionHelper) {
    if (Objects.isNull(executionHelper)) {
      return true;
    }
    final Field field = resolveLeafField(entityClass, fieldPath);
    if (Objects.isNull(field)) {
      return true;
    }
    final Set<String> userRoles =
        Set.copyOf(io.github.natswarchuan.core.bridge.SecurityRuntimeBridge.getCurrentAuthorities());
    final Class<?> declaringClass = field.getDeclaringClass();
    final FieldSecurity annotation =
        AnnotationReflectionUtil.findAnnotation(field, FieldSecurity.class);
    final Set<String> dbPerms =
        executionHelper.resolveDbFieldMaskPermissions(declaringClass, field.getName());
    if (Objects.nonNull(annotation)) {
      return executionHelper.hasAnnotationOrDbPermission(
          userRoles, annotation.viewRoles(), dbPerms);
    }
    if (!dbPerms.isEmpty()) {
      return executionHelper.hasAnyAuthorityInSet(userRoles, dbPerms);
    }
    return isPermittedByHumanPolicy(
        FieldPolicyCheckDto.builder()
            .targetClass(declaringClass)
            .fieldName(field.getName())
            .userRoles(userRoles)
            .executionHelper(executionHelper)
            .build());
  }

  /**
   * Checks optional human-policy field mask roles when no annotation or DB rule overrides visibility.
   *
   * @param check field policy evaluation context
   * @return {@code true} when permitted
   */
  public static boolean isPermittedByHumanPolicy(final FieldPolicyCheckDto check) {
    final FieldMaskingExecutionHelper executionHelper = check.getExecutionHelper();
    if (!executionHelper.hasHumanPolicyForClass(check.getTargetClass())) {
      return true;
    }
    final Optional<HumanFieldMaskPolicyDto> maskOpt =
        executionHelper.resolveHumanPolicyFieldMask(check.getTargetClass(), check.getFieldName());
    if (maskOpt.isEmpty()) {
      return true;
    }
    return executionHelper.hasAnyRole(
        check.getUserRoles(), maskOpt.get().getViewRoles().toArray(new String[CommonConstant.ZERO]));
  }
}
