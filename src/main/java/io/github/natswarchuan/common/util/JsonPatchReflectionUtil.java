package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.BaseBusinessException;
import java.lang.reflect.Field;
import java.util.Objects;

/**
 * Pure Java reflection field lookup, access, and type coercion utility supporting RFC-6902 JSON
 * Patch evaluations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class JsonPatchReflectionUtil {

  private JsonPatchReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Locates an entity field by name across the class hierarchy using cached reflection metadata.
   *
   * @param clazz entity class
   * @param fieldName attribute name
   * @return resolved accessible {@link Field}
   * @throws BaseBusinessException when field does not exist
   */
  public static Field findEntityField(final Class<?> clazz, final String fieldName) {
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(clazz, fieldName);
    if (Objects.nonNull(field)) {
      field.trySetAccessible();
      return field;
    }
    throw new BaseBusinessException(
        StandardHttpStatus.BAD_REQUEST,
        ErrorConstant.ERR_INVALID_PARAMETER,
        CommonConstant.STR_FIELD_NOT_FOUND_ON_ENTITY + fieldName);
  }

  /**
   * Reads a field value from an entity instance using reflection.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field target field
   * @return current field value
   */
  public static <E> Object getFieldValue(final E entity, final Field field) {
    try {
      field.trySetAccessible();
      return field.get(entity);
    } catch (final IllegalAccessException ex) {
      throw new BaseBusinessException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          ErrorConstant.ERR_BUSINESS_RULE_VIOLATION,
          CommonConstant.STR_UNABLE_TO_ACCESS_FIELD + field.getName());
    }
  }

  /**
   * Writes a field value onto an entity instance using reflection.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field target field
   * @param value value to assign
   */
  public static <E> void setFieldValue(final E entity, final Field field, final Object value) {
    try {
      field.trySetAccessible();
      field.set(entity, value);
    } catch (final IllegalAccessException ex) {
      throw new BaseBusinessException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          ErrorConstant.ERR_BUSINESS_RULE_VIOLATION,
          CommonConstant.STR_UNABLE_TO_UPDATE_FIELD + field.getName());
    }
  }

  /**
   * Coerces a raw patch payload value into the target field type using Jackson.
   *
   * @param rawValue raw patch value
   * @param targetType destination field type
   * @param objectMapper configured Jackson mapper
   * @return typed value or {@code null}
   */
  public static Object coerceValueToFieldType(
      final Object rawValue, final Class<?> targetType, final ObjectMapper objectMapper) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    if (targetType.isInstance(rawValue)) {
      return rawValue;
    }
    return objectMapper.convertValue(rawValue, targetType);
  }
}

