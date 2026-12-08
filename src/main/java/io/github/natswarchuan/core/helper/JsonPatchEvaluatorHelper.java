package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.util.EntityPropertyGuardUtil;
import io.github.natswarchuan.common.util.JsonPatchReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise evaluator for RFC 6902 JSON Patch operations.
 *
 * <p>Applies atomic modifications (replace, test, copy, move, remove, add) on entity attributes
 * with strict optimistic precondition checking and type coercion.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class JsonPatchEvaluatorHelper {

  private final ObjectMapper objectMapper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Constructs standalone evaluator without optional field-security masking enforcement. */
  public JsonPatchEvaluatorHelper(final ObjectMapper objectMapper) {
    this(objectMapper, null);
  }

  /** Constructs DI evaluator enforcing {@code @FieldSecurity} guards on patch reads and writes. */
  public JsonPatchEvaluatorHelper(
      final ObjectMapper objectMapper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.objectMapper = objectMapper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /**
   * Applies a sequence of RFC 6902 JSON Patch operations to target entity instance.
   *
   * @param <E> entity type
   * @param entity target entity to modify
   * @param operations list of patch operations
   * @return modified entity instance
   */
  public <E> E applyPatch(final E entity, final List<JsonPatchOperationDto> operations) {
    Objects.requireNonNull(entity);
    if (Objects.isNull(operations)) {
      return entity;
    }
    if (operations.isEmpty()) {
      return entity;
    }

    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_PATCH_RFC6902, entity.getClass().getSimpleName(), operations.size());

    for (final JsonPatchOperationDto op : operations) {
      applySingleOperation(entity, op);
    }

    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_PATCH_RFC6902, entity.getClass().getSimpleName());
    return entity;
  }

  /**
   * Applies an individual patch operation.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void applySingleOperation(final E entity, final JsonPatchOperationDto op) {
    if (Objects.isNull(op)) {
      return;
    }
    final String opType = op.getOp();
    if (Objects.isNull(opType)) {
      throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, ErrorConstant.MSG_BUSINESS_RULE_VIOLATION);
    }

    if (Objects.equals(opType, CommonConstant.OP_TEST)) {
      executeTestOperation(entity, op);
      return;
    }
    if (Objects.equals(opType, CommonConstant.OP_REPLACE)) {
      executeReplaceOperation(entity, op);
      return;
    }
    if (Objects.equals(opType, CommonConstant.OP_ADD)) {
      executeReplaceOperation(entity, op);
      return;
    }
    if (Objects.equals(opType, CommonConstant.OP_REMOVE)) {
      executeRemoveOperation(entity, op);
      return;
    }
    if (Objects.equals(opType, CommonConstant.OP_COPY)) {
      executeCopyOperation(entity, op);
      return;
    }
    if (Objects.equals(opType, CommonConstant.OP_MOVE)) {
      executeMoveOperation(entity, op);
      return;
    }

    throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, CommonConstant.STR_UNSUPPORTED_PATCH_OPERATION + opType);
  }

  /**
   * Asserts precondition value for 'test' operation (RFC 6902 section 4.6).
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void executeTestOperation(final E entity, final JsonPatchOperationDto op) {
    final String fieldName = extractFieldNameFromPointer(op.getPath());
    assertCallerCanViewField(entity.getClass(), fieldName);
    final Field field = JsonPatchReflectionUtil.findEntityField(entity.getClass(), fieldName);
    final Object currentValue = JsonPatchReflectionUtil.getFieldValue(entity, field);
    final Object expectedValue = op.getValue();

    if (Objects.isNull(currentValue)) {
      assertNullExpectation(fieldName, expectedValue);
      return;
    }

    final Object coercedExpected =
        JsonPatchReflectionUtil.coerceValueToFieldType(expectedValue, field.getType(), objectMapper);
    if (isPatchValueMatch(currentValue, coercedExpected)) {
      return;
    }
    throw new BaseBusinessException(
        StandardHttpStatus.PRECONDITION_FAILED,
        ErrorConstant.ERR_BUSINESS_RULE_VIOLATION,
        CommonConstant.STR_PRECONDITION_TEST_FAILED_ON_FIELD + fieldName);
  }

  /**
   * Replaces field value for 'replace' and 'add' operations.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void executeReplaceOperation(final E entity, final JsonPatchOperationDto op) {
    final String fieldName = extractFieldNameFromPointer(op.getPath());
    assertWritablePatchField(entity.getClass(), fieldName);
    final Field field = JsonPatchReflectionUtil.findEntityField(entity.getClass(), fieldName);
    final Object coerced =
        JsonPatchReflectionUtil.coerceValueToFieldType(op.getValue(), field.getType(), objectMapper);
    JsonPatchReflectionUtil.setFieldValue(entity, field, coerced);
  }

  /**
   * Sets field value to null for 'remove' operation.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void executeRemoveOperation(final E entity, final JsonPatchOperationDto op) {
    final String fieldName = extractFieldNameFromPointer(op.getPath());
    assertWritablePatchField(entity.getClass(), fieldName);
    final Field field = JsonPatchReflectionUtil.findEntityField(entity.getClass(), fieldName);
    JsonPatchReflectionUtil.setFieldValue(entity, field, null);
  }

  /**
   * Copies value from source field to destination field for 'copy' operation.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void executeCopyOperation(final E entity, final JsonPatchOperationDto op) {
    final String fromField = extractFieldNameFromPointer(op.getFrom());
    final String toField = extractFieldNameFromPointer(op.getPath());
    assertCallerCanViewField(entity.getClass(), fromField);
    assertWritablePatchField(entity.getClass(), toField);
    final Field srcField = JsonPatchReflectionUtil.findEntityField(entity.getClass(), fromField);
    final Field dstField = JsonPatchReflectionUtil.findEntityField(entity.getClass(), toField);

    final Object val = JsonPatchReflectionUtil.getFieldValue(entity, srcField);
    final Object coerced =
        JsonPatchReflectionUtil.coerceValueToFieldType(val, dstField.getType(), objectMapper);
    JsonPatchReflectionUtil.setFieldValue(entity, dstField, coerced);
  }

  /**
   * Moves value from source field to destination field, setting source to null for 'move' operation.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param op patch operation
   */
  public <E> void executeMoveOperation(final E entity, final JsonPatchOperationDto op) {
    final String fromField = extractFieldNameFromPointer(op.getFrom());
    final String toField = extractFieldNameFromPointer(op.getPath());
    assertCallerCanViewField(entity.getClass(), fromField);
    assertWritablePatchField(entity.getClass(), fromField);
    assertWritablePatchField(entity.getClass(), toField);
    final Field srcField = JsonPatchReflectionUtil.findEntityField(entity.getClass(), fromField);
    final Field dstField = JsonPatchReflectionUtil.findEntityField(entity.getClass(), toField);

    final Object val = JsonPatchReflectionUtil.getFieldValue(entity, srcField);
    final Object coerced =
        JsonPatchReflectionUtil.coerceValueToFieldType(val, dstField.getType(), objectMapper);
    JsonPatchReflectionUtil.setFieldValue(entity, dstField, coerced);
    JsonPatchReflectionUtil.setFieldValue(entity, srcField, null);
  }

  /** Verifies patch value equality with numeric {@link BigDecimal#compareTo} support. */
  public boolean isPatchValueMatch(final Object currentValue, final Object expectedValue) {
    if (!(currentValue instanceof BigDecimal currentDecimal)) {
      return Objects.equals(currentValue, expectedValue);
    }
    if (!(expectedValue instanceof BigDecimal expectedDecimal)) {
      return Objects.equals(currentValue, expectedValue);
    }
    return currentDecimal.compareTo(expectedDecimal) == CommonConstant.ZERO;
  }

  /** Blocks modifications to immutable system, tenant, audit, computed, or hidden fields. */
  public void assertWritablePatchField(final Class<?> entityClass, final String fieldName) {
    if (EntityPropertyGuardUtil.isImmutableSystemProperty(fieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    if (EntityPropertyGuardUtil.isProtectedByEntityAnnotation(entityClass, fieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
    assertCallerCanViewField(entityClass, fieldName);
  }

  /** Blocks read/test/copy access on {@code @FieldSecurity} fields the caller cannot view. */
  public void assertCallerCanViewField(final Class<?> entityClass, final String fieldName) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return;
    }
    if (!fieldSecurityMaskingHelper.canCallerViewField(entityClass, fieldName)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), fieldName);
    }
  }

  /**
   * Normalizes JSON Pointer path (/customerName) to entity attribute name (customerName).
   *
   * @param path JSON pointer string
   * @return attribute name
   */
  public String extractFieldNameFromPointer(final String path) {
    if (Objects.isNull(path)) {
      throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, CommonConstant.STR_JSON_PATCH_PATH_CANNOT_BE_NULL);
    }
    String normalized = path.trim();
    if (normalized.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      normalized = normalized.substring(CommonConstant.ONE);
    }
    if (normalized.isEmpty()) {
      throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, CommonConstant.STR_JSON_PATCH_PATH_TARGET_CANNOT_BE_EMP);
    }
    return normalized;
  }

  /**
   * Asserts that expected value is {@code null} when existing attribute value is {@code null}.
   *
   * @param fieldName target attribute name
   * @param expectedValue precondition value from patch payload
   */
  public void assertNullExpectation(final String fieldName, final Object expectedValue) {
    if (Objects.isNull(expectedValue)) {
      return;
    }
    throw new BaseBusinessException(
        StandardHttpStatus.PRECONDITION_FAILED,
        ErrorConstant.ERR_BUSINESS_RULE_VIOLATION,
        CommonConstant.STR_PRECONDITION_TEST_FAILED_ON_FIELD + fieldName);
  }
}
