package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Field;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java stateless utility handling primitive field zeroing and fail-closed bypass-role checks
 * for {@link io.github.natswarchuan.module.security.helper.FieldMaskingExecutionHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class FieldMaskingPrimitiveUtil {

  private FieldMaskingPrimitiveUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resets a primitive field on the target instance to its typed JVM zero/false default value.
   *
   * @param target object instance
   * @param field primitive target field
   * @throws IllegalAccessException if reflective field write fails
   */
  public static void maskPrimitiveField(final Object target, final Field field)
      throws IllegalAccessException {
    final Class<?> fieldType = field.getType();
    if (fieldType.equals(boolean.class)) {
      field.setBoolean(target, false);
      return;
    }
    if (fieldType.equals(int.class)) {
      field.setInt(target, CommonConstant.ZERO);
      return;
    }
    if (fieldType.equals(long.class)) {
      field.setLong(target, CommonConstant.ZERO_LONG);
      return;
    }
    if (fieldType.equals(double.class)) {
      field.setDouble(target, CommonConstant.DOUBLE_ZERO);
      return;
    }
    if (fieldType.equals(float.class)) {
      field.setFloat(target, CommonConstant.FLOAT_ZERO);
      return;
    }
    if (fieldType.equals(short.class)) {
      field.setShort(target, CommonConstant.SHORT_ZERO);
      return;
    }
    if (fieldType.equals(byte.class)) {
      field.setByte(target, CommonConstant.BYTE_ZERO);
      return;
    }
    if (fieldType.equals(char.class)) {
      field.setChar(target, CommonConstant.CHAR_NULL);
    }
  }

  /**
   * Checks whether caller holds an explicitly configured security bypass role, returning {@code
   * false} whenever the bypass list or caller role set is null or empty (fail-closed).
   *
   * @param userRoles caller authority set
   * @param bypassRoles configured bypass role names
   * @return {@code true} only when caller holds an explicit bypass role
   */
  public static boolean hasAnyBypassRole(final Set<String> userRoles, final String[] bypassRoles) {
    if (Objects.isNull(userRoles)) {
      return false;
    }
    if (Objects.isNull(bypassRoles)) {
      return false;
    }
    if (bypassRoles.length == CommonConstant.ZERO) {
      return false;
    }
    return hasMatchingRole(userRoles, bypassRoles);
  }

  /**
   * Iterates configured candidate roles and checks whether the caller set contains any match.
   *
   * @param userRoles caller authority set
   * @param candidateRoles roles to match against
   * @return {@code true} on first match
   */
  public static boolean hasMatchingRole(final Set<String> userRoles, final String[] candidateRoles) {
    if (Objects.isNull(userRoles)) {
      return false;
    }
    for (final String role : candidateRoles) {
      if (userRoles.contains(role)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether caller holds any authority token within the provided DB permission set.
   *
   * @param userRoles caller authorities
   * @param permissions required permission set
   * @return {@code true} on overlap
   */
  public static boolean hasAnyAuthorityInSet(
      final Set<String> userRoles, final Set<String> permissions) {
    if (Objects.isNull(userRoles)) {
      return false;
    }
    if (Objects.isNull(permissions)) {
      return false;
    }
    if (permissions.isEmpty()) {
      return false;
    }
    for (final String permission : permissions) {
      if (userRoles.contains(permission)) {
        return true;
      }
    }
    return false;
  }
}
