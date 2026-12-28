package io.github.natswarchuan.core.util;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.EntityPropertyGuardUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.dto.BulkImportRowContextDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless bulk-ingestion security guard enforcing maximum row ceilings, blocking
 * mass-assignment onto immutable audit columns, tenant/owner discriminators, and
 * {@code @FieldSecurity}-restricted fields, and injecting active RLS owner principals.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-08
 */
public final class CsvImportSecurityGuardUtil {

  private CsvImportSecurityGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Rejects bulk import payloads exceeding {@link CommonConstant#DEFAULT_MAX_IMPORT_ROWS}. */
  public static void validateImportRowLimit(final int dataRowCount) {
    if (dataRowCount > CommonConstant.DEFAULT_MAX_IMPORT_ROWS) {
      throw new InvalidParameterException(
          CommonConstant.STR_CSV, ErrorConstant.MSG_INVALID_PARAMETER);
    }
  }

  /** Rejects CSV column mappings targeting system, tenant, owner, or field-security attributes. */
  public static void assertImportableTargetFields(
      final Class<?> entityClass, final List<Field> targetFields) {
    assertImportableTargetFields(entityClass, targetFields, resolveOwnerFieldName(entityClass));
  }

  /** Rejects CSV column mappings using explicit optional {@code ownerField} metadata. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void assertImportableTargetFields(
      final Class<?> entityClass, final List<Field> targetFields, final String ownerField) {
    final String tenantFieldName = resolveTenantFieldName(entityClass);
    for (final Field field : targetFields) {
      if (Objects.isNull(field)) {
        continue;
      }
      assertSingleFieldAllowed(
          BulkImportRowContextDto.<Object>builder()
              .entityClass((Class<Object>) entityClass).field(field)
              .tenantFieldName(tenantFieldName).ownerField(ownerField).build());
    }
  }

  /** Validates every JSON object property name in a JSONL row against mass-assignment rules. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void assertJsonlPayloadAllowed(
      final Class<?> entityClass, final JsonNode payloadNode) {
    if (Objects.isNull(payloadNode)) {
      return;
    }
    if (!payloadNode.isObject()) {
      return;
    }
    final String tenantField = resolveTenantFieldName(entityClass);
    final String ownerField = resolveOwnerFieldName(entityClass);
    final Iterator<String> fieldNames = payloadNode.fieldNames();
    while (fieldNames.hasNext()) {
      final String fieldName = fieldNames.next();
      final Field resolved = ReflectionMetadataCacheUtil.resolveFieldByName(entityClass, fieldName);
      assertSingleFieldNameAllowed(
          BulkImportRowContextDto.<Object>builder()
              .entityClass((Class<Object>) entityClass).fieldName(fieldName).field(resolved)
              .tenantFieldName(tenantField).ownerField(ownerField).build());
    }
  }

  /** Checks one mapped column field against system, tenant, owner, and field-security guards. */
  public static <E> void assertSingleFieldAllowed(final BulkImportRowContextDto<E> guardCtx) {
    assertSingleFieldNameAllowed(
        BulkImportRowContextDto.<E>builder()
            .entityClass(guardCtx.getEntityClass())
            .fieldName(guardCtx.getField().getName()).field(guardCtx.getField())
            .tenantFieldName(guardCtx.getTenantFieldName()).ownerField(guardCtx.getOwnerField()).build());
  }

  /** Checks a raw property name and optional reflected field against mass-assignment rules. */
  public static void assertSingleFieldNameAllowed(final BulkImportRowContextDto<?> guardCtx) {
    final Class<?> entityClass = guardCtx.getEntityClass();
    final String fieldName = guardCtx.getFieldName();
    if (EntityPropertyGuardUtil.isImmutableSystemProperty(fieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (Objects.equals(fieldName, guardCtx.getTenantFieldName())) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (isNonBlankMatch(fieldName, guardCtx.getOwnerField())) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (Objects.isNull(guardCtx.getField())) {
      return;
    }
    if (Objects.nonNull(AnnotationReflectionUtil.findAnnotation(guardCtx.getField(), FieldSecurity.class))) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
  }

  /** Returns {@code true} when {@code expected} is non-blank and equals {@code fieldName}. */
  public static boolean isNonBlankMatch(final String fieldName, final String expected) {
    if (Objects.isNull(expected)) {
      return false;
    }
    if (expected.isBlank()) {
      return false;
    }
    return Objects.equals(fieldName, expected);
  }

  /** Injects tenant and owner metadata onto imported rows prior to chunked persistence. */
  public static <E> void injectSecurityScopesForImport(
      final Class<E> entityClass,
      final ProxyInvocationDependenciesHelper deps,
      final List<E> entities) {
    io.github.natswarchuan.common.util.ControllerProxyContextUtil.injectTenantIdForListIfPresent(
        deps, entities);
    injectOwnerFieldForListIfActive(entityClass, deps, entities);
  }

  /** Injects the active authenticated principal into {@code @EntitySecurity#ownerField()}. */
  public static <E> void injectOwnerFieldForListIfActive(
      final Class<E> entityClass,
      final ProxyInvocationDependenciesHelper deps,
      final List<E> entities) {
    if (Objects.isNull(deps)) {
      return;
    }
    if (Objects.isNull(entities)) {
      return;
    }
    final RowLevelSecurityFilterHelper rlsHelper = deps.getRowLevelSecurityFilterHelper();
    if (Objects.isNull(rlsHelper)) {
      return;
    }
    if (!rlsHelper.isRowLevelSecurityActive()) {
      return;
    }
    final EntitySecurity annotation = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (annotation.ownerField().isBlank()) {
      return;
    }
    if (rlsHelper.isBypassCallerPresent(annotation.bypassOwnerRoles())) {
      return;
    }
    final String principal = SecurityRuntimeBridge.getCurrentPrincipal();
    rlsHelper.assertCallerPrincipalPresent(principal);
    final Field ownerField =
        ReflectionMetadataCacheUtil.resolveFieldByName(entityClass, annotation.ownerField());
    if (Objects.isNull(ownerField)) {
      return;
    }
    ownerField.trySetAccessible();
    for (final E entity : entities) {
      assignOwnerSafely(entity, ownerField, principal);
    }
  }

  /** Writes active caller principal onto a single string owner field safely. */
  public static <E> void assignOwnerSafely(
      final E entity, final Field ownerField, final String principal) {
    try {
      ownerField.set(entity, principal);
    } catch (final IllegalAccessException ex) {
      throw new AccessDeniedBusinessException(
          entity.getClass().getSimpleName(), ownerField.getName());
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

  /** Resolves declared {@link EntitySecurity#ownerField()} on {@code entityClass}, if present. */
  public static String resolveOwnerFieldName(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return null;
    }
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(security)) {
      return null;
    }
    if (security.ownerField().isBlank()) {
      return null;
    }
    return security.ownerField();
  }
}
