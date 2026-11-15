package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure stateless utility mapping Java entity field reflection metadata and Jakarta Validation
 * constraints into TypeScript types and Draft-07 JSON Schema primitives and examples.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class SchemaTypeMappingUtil {

  private SchemaTypeMappingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Recursively collects non-synthetic declared fields from the class hierarchy.
   *
   * @param entityClass target entity class
   * @return list of reflected entity fields
   */
  public static List<Field> collectEntityFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (!field.getName().startsWith(SchemaConstant.DOLLAR_PREFIX)) {
        fields.add(field);
      }
    }
    return fields;
  }

  /**
   * Determines whether a field carries mandatory Jakarta Validation constraints.
   *
   * @param field candidate field
   * @return {@code true} if annotated with {@code @NotNull}, {@code @NotBlank}, or {@code @NotEmpty}
   */
  public static boolean isFieldRequired(final Field field) {
    if (Objects.isNull(field)) {
      return false;
    }
    if (Objects.nonNull(field.getAnnotation(NotNull.class))) {
      return true;
    }
    if (Objects.nonNull(field.getAnnotation(NotBlank.class))) {
      return true;
    }
    return Objects.nonNull(field.getAnnotation(NotEmpty.class));
  }

  /**
   * Maps a Java class to an equivalent TypeScript type identifier.
   *
   * @param fieldType Java class
   * @return TypeScript type keyword
   */
  public static String mapJavaTypeToTypeScript(final Class<?> fieldType) {
    if (Objects.isNull(fieldType)) {
      return SchemaConstant.TS_TYPE_ANY;
    }
    if (Objects.equals(fieldType, String.class)) {
      return SchemaConstant.TS_TYPE_STRING;
    }
    if (Objects.equals(fieldType, UUID.class)) {
      return SchemaConstant.TS_TYPE_STRING;
    }
    if (isTemporalType(fieldType)) {
      return SchemaConstant.TS_TYPE_STRING;
    }
    if (isNumericType(fieldType)) {
      return SchemaConstant.TS_TYPE_NUMBER;
    }
    if (isBooleanType(fieldType)) {
      return SchemaConstant.TS_TYPE_BOOLEAN;
    }
    if (Collection.class.isAssignableFrom(fieldType)) {
      return SchemaConstant.TS_TYPE_ARRAY_ANY;
    }
    return SchemaConstant.TS_TYPE_ANY;
  }

  /**
   * Maps a Java class to a JSON Schema Draft-07 primitive type keyword.
   *
   * @param fieldType Java class
   * @return JSON Schema type keyword
   */
  public static String mapJavaTypeToJsonType(final Class<?> fieldType) {
    if (Objects.isNull(fieldType)) {
      return SchemaConstant.JSON_TYPE_STRING;
    }
    if (Objects.equals(fieldType, String.class)) {
      return SchemaConstant.JSON_TYPE_STRING;
    }
    if (Objects.equals(fieldType, UUID.class)) {
      return SchemaConstant.JSON_TYPE_STRING;
    }
    if (isTemporalType(fieldType)) {
      return SchemaConstant.JSON_TYPE_STRING;
    }
    if (isIntegerType(fieldType)) {
      return SchemaConstant.JSON_TYPE_INTEGER;
    }
    if (isNumericType(fieldType)) {
      return SchemaConstant.JSON_TYPE_NUMBER;
    }
    if (isBooleanType(fieldType)) {
      return SchemaConstant.JSON_TYPE_BOOLEAN;
    }
    if (Collection.class.isAssignableFrom(fieldType)) {
      return SchemaConstant.JSON_TYPE_ARRAY;
    }
    return SchemaConstant.JSON_TYPE_STRING;
  }

  /**
   * Maps a Java class to a semantic JSON Schema format when applicable.
   *
   * @param fieldType Java class
   * @return format string or {@code null}
   */
  public static String mapJavaTypeToJsonFormat(final Class<?> fieldType) {
    if (Objects.isNull(fieldType)) {
      return null;
    }
    if (Objects.equals(fieldType, UUID.class)) {
      return SchemaConstant.JSON_FORMAT_UUID;
    }
    if (isTemporalType(fieldType)) {
      return SchemaConstant.JSON_FORMAT_DATE_TIME;
    }
    return null;
  }

  /**
   * Generates a realistic sample value based on field type and property name.
   *
   * @param fieldType property Java class
   * @param fieldName property name
   * @return sample value text
   */
  public static String generateExampleValue(final Class<?> fieldType, final String fieldName) {
    if (Objects.isNull(fieldType)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (Objects.equals(fieldType, UUID.class)) {
      return SchemaConstant.DEFAULT_UUID_EXAMPLE;
    }
    if (isTemporalType(fieldType)) {
      return SchemaConstant.DEFAULT_TIMESTAMP_EXAMPLE;
    }
    if (isNumericType(fieldType)) {
      return SchemaConstant.DEFAULT_NUMERIC_EXAMPLE;
    }
    if (isBooleanType(fieldType)) {
      return SchemaConstant.STRING_TRUE;
    }
    return fieldName + SchemaConstant.SAMPLE_SUFFIX;
  }

  /**
   * Checks whether class represents a supported temporal date or instant type.
   *
   * @param clazz candidate class
   * @return {@code true} if temporal
   */
  public static boolean isTemporalType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Date.class)) {
      return true;
    }
    if (Objects.equals(clazz, Instant.class)) {
      return true;
    }
    if (Objects.equals(clazz, LocalDateTime.class)) {
      return true;
    }
    return Objects.equals(clazz, LocalDate.class);
  }

  /**
   * Checks whether class represents a wrapper or primitive numeric type.
   *
   * @param clazz candidate class
   * @return {@code true} if numeric
   */
  public static boolean isNumericType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Number.class.isAssignableFrom(clazz)) {
      return true;
    }
    if (clazz.isPrimitive()) {
      return isPrimitiveNumeric(clazz);
    }
    return false;
  }

  /**
   * Checks whether a primitive class represents a numeric scalar.
   *
   * @param clazz primitive class
   * @return {@code true} if primitive numeric
   */
  public static boolean isPrimitiveNumeric(final Class<?> clazz) {
    if (Objects.equals(clazz, int.class)) {
      return true;
    }
    if (Objects.equals(clazz, long.class)) {
      return true;
    }
    if (Objects.equals(clazz, double.class)) {
      return true;
    }
    if (Objects.equals(clazz, float.class)) {
      return true;
    }
    if (Objects.equals(clazz, short.class)) {
      return true;
    }
    return Objects.equals(clazz, byte.class);
  }

  /**
   * Checks whether class represents an integral integer or long type.
   *
   * @param clazz candidate class
   * @return {@code true} if integer or long
   */
  public static boolean isIntegerType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Integer.class)) {
      return true;
    }
    if (Objects.equals(clazz, Long.class)) {
      return true;
    }
    if (Objects.equals(clazz, int.class)) {
      return true;
    }
    return Objects.equals(clazz, long.class);
  }

  /**
   * Checks whether class represents a wrapper or primitive boolean type.
   *
   * @param clazz candidate class
   * @return {@code true} if boolean
   */
  public static boolean isBooleanType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Boolean.class)) {
      return true;
    }
    return Objects.equals(clazz, boolean.class);
  }
}

