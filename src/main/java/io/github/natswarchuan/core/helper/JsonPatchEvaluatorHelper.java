package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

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
@RequiredArgsConstructor
public final class JsonPatchEvaluatorHelper {

  private final ObjectMapper objectMapper;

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

    throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, "Unsupported patch operation: " + opType);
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
    final Field field = findEntityField(entity.getClass(), fieldName);
    final Object currentValue = getFieldValue(entity, field);
    final Object expectedValue = op.getValue();

    if (Objects.isNull(currentValue)) {
      if (Objects.isNull(expectedValue)) {
        return;
      }
      throw new BaseBusinessException(StandardHttpStatus.PRECONDITION_FAILED, ErrorConstant.ERR_BUSINESS_RULE_VIOLATION, "Precondition test failed on field: " + fieldName + ", expected: " + expectedValue + ", actual: null");
    }

    final Object coercedExpected = coerceValueToFieldType(expectedValue, field.getType());
    final boolean matches = Objects.equals(currentValue, coercedExpected);
    if (!matches) {
      throw new BaseBusinessException(StandardHttpStatus.PRECONDITION_FAILED, ErrorConstant.ERR_BUSINESS_RULE_VIOLATION, "Precondition test failed on field: " + fieldName + ", expected: " + expectedValue + ", actual: " + currentValue);
    }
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
    final Field field = findEntityField(entity.getClass(), fieldName);
    final Object coerced = coerceValueToFieldType(op.getValue(), field.getType());
    setFieldValue(entity, field, coerced);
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
    final Field field = findEntityField(entity.getClass(), fieldName);
    setFieldValue(entity, field, null);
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
    final Field srcField = findEntityField(entity.getClass(), fromField);
    final Field dstField = findEntityField(entity.getClass(), toField);

    final Object val = getFieldValue(entity, srcField);
    final Object coerced = coerceValueToFieldType(val, dstField.getType());
    setFieldValue(entity, dstField, coerced);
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
    final Field srcField = findEntityField(entity.getClass(), fromField);
    final Field dstField = findEntityField(entity.getClass(), toField);

    final Object val = getFieldValue(entity, srcField);
    final Object coerced = coerceValueToFieldType(val, dstField.getType());
    setFieldValue(entity, dstField, coerced);
    setFieldValue(entity, srcField, null);
  }

  /**
   * Normalizes JSON Pointer path (/customerName) to entity attribute name (customerName).
   *
   * @param path JSON pointer string
   * @return attribute name
   */
  public String extractFieldNameFromPointer(final String path) {
    if (Objects.isNull(path)) {
      throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, "JSON Patch path cannot be null");
    }
    String normalized = path.trim();
    if (normalized.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      normalized = normalized.substring(CommonConstant.ONE);
    }
    if (normalized.isEmpty()) {
      throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, "JSON Patch path target cannot be empty");
    }
    return normalized;
  }

  /**
   * Locates entity field by name across class hierarchy.
   *
   * @param clazz entity class
   * @param fieldName attribute name
   * @return resolved {@link Field}
   */
  public Field findEntityField(final Class<?> clazz, final String fieldName) {
    Class<?> current = clazz;
    while (Objects.nonNull(current)) {
      if (Objects.equals(current, Object.class)) {
        break;
      }
      try {
        final Field field = current.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field;
      } catch (NoSuchFieldException e) {
        current = current.getSuperclass();
      }
    }
    throw new BaseBusinessException(StandardHttpStatus.BAD_REQUEST, ErrorConstant.ERR_INVALID_PARAMETER, "Field not found on entity: " + fieldName);
  }

  /**
   * Gets field value via reflection.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field target field
   * @return attribute value
   */
  public <E> Object getFieldValue(final E entity, final Field field) {
    try {
      field.setAccessible(true);
      return field.get(entity);
    } catch (IllegalAccessException e) {
      throw new BaseBusinessException(StandardHttpStatus.INTERNAL_SERVER_ERROR, ErrorConstant.ERR_BUSINESS_RULE_VIOLATION, "Unable to access field: " + field.getName());
    }
  }

  /**
   * Sets field value via reflection.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field target field
   * @param value new value
   */
  public <E> void setFieldValue(final E entity, final Field field, final Object value) {
    try {
      field.setAccessible(true);
      field.set(entity, value);
    } catch (IllegalAccessException e) {
      throw new BaseBusinessException(StandardHttpStatus.INTERNAL_SERVER_ERROR, ErrorConstant.ERR_BUSINESS_RULE_VIOLATION, "Unable to update field: " + field.getName());
    }
  }

  /**
   * Coerces raw Object value to target field type using ObjectMapper.
   *
   * @param rawValue raw object or primitive
   * @param targetType target class
   * @return coerced value
   */
  public Object coerceValueToFieldType(final Object rawValue, final Class<?> targetType) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    if (targetType.isInstance(rawValue)) {
      return rawValue;
    }
    return objectMapper.convertValue(rawValue, targetType);
  }
}
