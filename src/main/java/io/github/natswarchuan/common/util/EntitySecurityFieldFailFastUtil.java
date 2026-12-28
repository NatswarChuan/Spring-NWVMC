package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.core.annotation.AutoSlug;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Field;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java startup validator checking {@link EntitySecurity#ownerField()}, {@link
 * AutoSlug#sourceField()}, and empty {@link FieldSecurity#viewRoles()} declarations.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
public final class EntitySecurityFieldFailFastUtil {

  private EntitySecurityFieldFailFastUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Verifies {@link EntitySecurity#ownerField()} exists in the entity class hierarchy. */
  public static void validateEntitySecurityOwnerField(final Class<?> entityClass) {
    if (!entityClass.isAnnotationPresent(EntitySecurity.class)) {
      return;
    }
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    final String ownerField = security.ownerField();
    if (Objects.isNull(ownerField)) {
      return;
    }
    if (ownerField.isBlank()) {
      return;
    }
    if (Objects.isNull(EntityFailFastValidatorUtil.findFieldInHierarchy(entityClass, ownerField.trim()))) {
      throw new InvalidConfigurationException(
          DiagnosticsFailFastConstant.ERR_OWNER_FIELD_CONFIG,
          String.format(
              DiagnosticsFailFastConstant.MSG_OWNER_FIELD_NOT_FOUND,
              entityClass.getSimpleName(),
              ownerField));
    }
  }

  /** Checks {@link AutoSlug#sourceField()} existence and warns on empty {@link FieldSecurity}. */
  public static void validateAutoSlugAndFieldSecurity(final Class<?> entityClass) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      validateSingleAutoSlugField(entityClass, field);
      warnIfEmptyFieldSecurityRoles(entityClass, field);
    }
  }

  /** Verifies one {@link AutoSlug} field references an existing source field in the hierarchy. */
  public static void validateSingleAutoSlugField(final Class<?> entityClass, final Field field) {
    if (!field.isAnnotationPresent(AutoSlug.class)) {
      return;
    }
    final String sourceField = field.getAnnotation(AutoSlug.class).sourceField();
    if (Objects.nonNull(EntityFailFastValidatorUtil.findFieldInHierarchy(entityClass, sourceField))) {
      return;
    }
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_AUTO_SLUG_CONFIG,
        String.format(
            DiagnosticsFailFastConstant.MSG_AUTO_SLUG_FIELD_NOT_FOUND,
            entityClass.getSimpleName(),
            field.getName(),
            sourceField));
  }

  /** Emits a startup security warning when {@link FieldSecurity#viewRoles()} is empty. */
  public static void warnIfEmptyFieldSecurityRoles(final Class<?> entityClass, final Field field) {
    if (!field.isAnnotationPresent(FieldSecurity.class)) {
      return;
    }
    final String[] viewRoles = field.getAnnotation(FieldSecurity.class).viewRoles();
    if (viewRoles.length > CommonConstant.ZERO) {
      return;
    }
    log.warn(
        DiagnosticsFailFastConstant.LOG_FIELD_SECURITY_EMPTY_ROLES,
        entityClass.getSimpleName(),
        field.getName());
  }
}
