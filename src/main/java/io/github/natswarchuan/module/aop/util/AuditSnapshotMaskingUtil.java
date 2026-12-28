package io.github.natswarchuan.module.aop.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import jakarta.persistence.Entity;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility redacting {@link FieldSecurity} and secret-named attributes and avoiding
 * unsafe {@code toString()} calls on associated JPA entities or collections during audit capture.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class AuditSnapshotMaskingUtil {

  private AuditSnapshotMaskingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns {@code true} when {@code field} must be redacted as {@code [REDACTED]}. */
  public static boolean isRedactedField(final Field field) {
    if (Objects.isNull(field)) {
      return false;
    }
    if (Objects.nonNull(field.getAnnotation(FieldSecurity.class))) {
      return true;
    }
    final String lower = field.getName().toLowerCase(Locale.ROOT);
    for (final String fragment : AopConstant.SECRET_FIELD_NAME_FRAGMENTS) {
      if (lower.contains(fragment)) {
        return true;
      }
    }
    return false;
  }

  /** Formats a field value safely for audit diffs without exposing secrets or entity graphs. */
  public static String formatSafeAuditValue(final Field field, final Object rawValue) {
    if (isRedactedField(field)) {
      return AopConstant.AUDIT_REDACTED_VALUE;
    }
    if (Objects.isNull(rawValue)) {
      return CommonConstant.STR_NULL;
    }
    final Object unwrapped = JpaProxyUnwrapUtil.unwrapIfProxy(rawValue);
    if (unwrapped instanceof Collection<?> col) {
      return unwrapped.getClass().getSimpleName()
          + AopConstant.AUDIT_SIZE_OPEN
          + col.size()
          + AopConstant.AUDIT_SIZE_CLOSE;
    }
    if (unwrapped instanceof Map<?, ?> map) {
      return unwrapped.getClass().getSimpleName()
          + AopConstant.AUDIT_SIZE_OPEN
          + map.size()
          + AopConstant.AUDIT_SIZE_CLOSE;
    }
    if (Objects.nonNull(unwrapped.getClass().getAnnotation(Entity.class))) {
      return formatEntityReference(unwrapped);
    }
    return unwrapped.toString();
  }

  /** Formats a JPA entity reference as {@code ClassName#id} without calling entity {@code toString()}. */
  public static String formatEntityReference(final Object entity) {
    final String name = entity.getClass().getSimpleName();
    if (entity instanceof BaseAuditEntity baseEntity) {
      if (Objects.nonNull(baseEntity.getId())) {
        return name + AopConstant.AUDIT_REF_SEPARATOR + baseEntity.getId();
      }
    }
    return name;
  }
}
