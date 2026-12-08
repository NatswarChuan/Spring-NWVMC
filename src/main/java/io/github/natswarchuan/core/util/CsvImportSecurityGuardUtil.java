package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.EntityPropertyGuardUtil;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless CSV bulk-ingestion security guard enforcing maximum row ceilings and rejecting
 * mass-assignment onto immutable audit columns, multi-tenant discriminators, and
 * {@code @FieldSecurity}-restricted fields.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CsvImportSecurityGuardUtil {

  private CsvImportSecurityGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates that incoming CSV data rows do not exceed {@link
   * CommonConstant#DEFAULT_MAX_IMPORT_ROWS}.
   *
   * @param dataRowCount number of non-header data lines
   */
  public static void validateImportRowLimit(final int dataRowCount) {
    if (dataRowCount > CommonConstant.DEFAULT_MAX_IMPORT_ROWS) {
      throw new InvalidParameterException(
          CommonConstant.STR_CSV, ErrorConstant.MSG_INVALID_PARAMETER);
    }
  }

  /**
   * Rejects CSV column mappings targeting protected audit/identity fields, {@link MultiTenant}
   * discriminator columns, or {@link FieldSecurity}-protected attributes.
   *
   * @param entityClass target JPA entity class
   * @param targetFields resolved header fields in column order
   */
  public static void assertImportableTargetFields(
      final Class<?> entityClass, final List<Field> targetFields) {
    final String tenantFieldName = resolveTenantFieldName(entityClass);
    for (final Field field : targetFields) {
      if (Objects.isNull(field)) {
        continue;
      }
      assertSingleFieldAllowed(entityClass, field, tenantFieldName);
    }
  }

  /** Checks one mapped CSV column field against system, tenant, and field-security guards. */
  public static void assertSingleFieldAllowed(
      final Class<?> entityClass, final Field field, final String tenantFieldName) {
    final String fieldName = field.getName();
    if (EntityPropertyGuardUtil.isImmutableSystemProperty(fieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (Objects.equals(fieldName, tenantFieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (Objects.nonNull(AnnotationReflectionUtil.findAnnotation(field, FieldSecurity.class))) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
  }

  /** Resolves declared {@link MultiTenant#tenantField()} on {@code entityClass}, if present. */
  public static String resolveTenantFieldName(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return null;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return null;
    }
    return multiTenant.tenantField();
  }
}
