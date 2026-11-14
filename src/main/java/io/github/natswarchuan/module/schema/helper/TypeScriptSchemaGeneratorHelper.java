package io.github.natswarchuan.module.schema.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.module.schema.constant.SchemaLogConstant;
import io.github.natswarchuan.module.schema.dto.EntityJsonSchemaDto;
import io.github.natswarchuan.module.schema.dto.PropertySchemaDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper generating TypeScript interface definitions and Draft-07 JSON Schema
 * representations dynamically by introspecting JPA Entity classes and their validation metadata.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class TypeScriptSchemaGeneratorHelper {

  /**
   * Generates a clean, production-ready TypeScript interface definition for the given entity class.
   *
   * @param entityClass target entity class
   * @return TypeScript code string
   */
  public String generateTypeScriptDefinition(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entityName = entityClass.getSimpleName();
    log.info(SchemaLogConstant.LOG_START_GENERATE_TS, entityName);

    final StringBuilder builder = new StringBuilder();
    builder.append(String.format(SchemaConstant.TS_HEADER_LINE_1, entityName));
    builder.append(SchemaConstant.TS_HEADER_LINE_2);
    builder.append(SchemaConstant.TS_INTERFACE_PREFIX);
    builder.append(entityName);
    builder.append(SchemaConstant.TS_OPEN_BRACE);

    final List<Field> fields = collectEntityFields(entityClass);
    for (final Field field : fields) {
      appendTypeScriptField(builder, field);
    }

    builder.append(SchemaConstant.TS_CLOSE_BRACE);
    final String result = builder.toString();
    log.info(SchemaLogConstant.LOG_FINISH_GENERATE_TS, entityName, result.length());
    return result;
  }

  /**
   * Appends an individual property line to the TypeScript interface buffer.
   *
   * @param builder destination buffer
   * @param field property field descriptor
   */
  public void appendTypeScriptField(final StringBuilder builder, final Field field) {
    if (Objects.isNull(field)) {
      return;
    }
    final String fieldName = field.getName();
    final String tsType = mapJavaTypeToTypeScript(field.getType());

    builder.append(SchemaConstant.TS_INDENT);
    builder.append(fieldName);
    builder.append(SchemaConstant.TS_OPTIONAL_COLON);
    builder.append(tsType);
    builder.append(SchemaConstant.TS_SEMICOLON_NEWLINE);
  }

  /**
   * Generates a strongly-typed Draft-07 JSON Schema DTO for the given entity class.
   *
   * @param entityClass target entity class
   * @return {@link EntityJsonSchemaDto}
   */
  public EntityJsonSchemaDto generateJsonSchema(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return EntityJsonSchemaDto.builder().build();
    }
    final String entityName = entityClass.getSimpleName();
    log.info(SchemaLogConstant.LOG_START_GENERATE_JSON, entityName);

    final Map<String, PropertySchemaDto> propertyMap = new LinkedHashMap<>();
    final List<String> requiredFields = new ArrayList<>();
    final List<Field> fields = collectEntityFields(entityClass);

    for (final Field field : fields) {
      populatePropertySchema(field, propertyMap, requiredFields);
    }

    final EntityJsonSchemaDto dto = EntityJsonSchemaDto.builder()
        .schema(SchemaConstant.JSON_SCHEMA_DRAFT_07)
        .title(entityName)
        .type(SchemaConstant.JSON_TYPE_OBJECT)
        .properties(propertyMap)
        .required(requiredFields)
        .build();

    log.info(SchemaLogConstant.LOG_FINISH_GENERATE_JSON, entityName, propertyMap.size());
    return dto;
  }

  /**
   * Populates property schema metadata and checks required status.
   *
   * @param field property field
   * @param propertyMap target map of properties
   * @param requiredFields list of required property names
   */
  public void populatePropertySchema(
      final Field field,
      final Map<String, PropertySchemaDto> propertyMap,
      final List<String> requiredFields) {
    if (Objects.isNull(field)) {
      return;
    }
    final String fieldName = field.getName();
    final Class<?> fieldType = field.getType();

    final PropertySchemaDto propertyDto = PropertySchemaDto.builder()
        .type(mapJavaTypeToJsonType(fieldType))
        .format(mapJavaTypeToJsonFormat(fieldType))
        .description(fieldName)
        .example(generateExampleValue(fieldType, fieldName))
        .build();

    propertyMap.put(fieldName, propertyDto);
    if (isFieldRequired(field)) {
      requiredFields.add(fieldName);
    }
  }

  /**
   * Recursively collects declared fields from the class and its superclasses.
   *
   * @param entityClass target class
   * @return list of reflected fields
   */
  public List<Field> collectEntityFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (!field.getName().startsWith(SchemaConstant.DOLLAR_PREFIX)) {
        fields.add(field);
      }
    }
    return fields;
  }

  /**
   * Determines if a field has Jakarta validation constraints indicating it is mandatory.
   *
   * @param field target field
   * @return true if mandatory
   */
  public boolean isFieldRequired(final Field field) {
    if (Objects.isNull(field)) {
      return false;
    }
    if (Objects.nonNull(field.getAnnotation(NotNull.class))) {
      return true;
    }
    if (Objects.nonNull(field.getAnnotation(NotBlank.class))) {
      return true;
    }
    if (Objects.nonNull(field.getAnnotation(NotEmpty.class))) {
      return true;
    }
    return false;
  }

  /**
   * Maps a Java type to an equivalent TypeScript type identifier.
   *
   * @param fieldType Java class
   * @return TypeScript type string
   */
  public String mapJavaTypeToTypeScript(final Class<?> fieldType) {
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
   * Maps a Java type to a JSON Schema Draft-07 primitive type.
   *
   * @param fieldType Java class
   * @return JSON Schema type keyword
   */
  public String mapJavaTypeToJsonType(final Class<?> fieldType) {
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
   * Maps a Java type to a semantic JSON Schema format if applicable.
   *
   * @param fieldType Java class
   * @return format string or null
   */
  public String mapJavaTypeToJsonFormat(final Class<?> fieldType) {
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
   * Generates a realistic example value based on property type and name.
   *
   * @param fieldType property Java class
   * @param fieldName property name
   * @return example string
   */
  public String generateExampleValue(final Class<?> fieldType, final String fieldName) {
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
   * Checks if class is a temporal date/time type.
   *
   * @param clazz candidate type
   * @return true if temporal
   */
  public boolean isTemporalType(final Class<?> clazz) {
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
    if (Objects.equals(clazz, LocalDate.class)) {
      return true;
    }
    return false;
  }

  /**
   * Checks if class is a numeric type.
   *
   * @param clazz candidate type
   * @return true if numeric
   */
  public boolean isNumericType(final Class<?> clazz) {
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
   * Checks if primitive type is numeric.
   *
   * @param clazz primitive type
   * @return true if primitive numeric
   */
  public boolean isPrimitiveNumeric(final Class<?> clazz) {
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
    if (Objects.equals(clazz, byte.class)) {
      return true;
    }
    return false;
  }

  /**
   * Checks if class is an integer/long type.
   *
   * @param clazz candidate type
   * @return true if integer
   */
  public boolean isIntegerType(final Class<?> clazz) {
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
    if (Objects.equals(clazz, long.class)) {
      return true;
    }
    return false;
  }

  /**
   * Checks if class is a boolean type.
   *
   * @param clazz candidate type
   * @return true if boolean
   */
  public boolean isBooleanType(final Class<?> clazz) {
    if (Objects.isNull(clazz)) {
      return false;
    }
    if (Objects.equals(clazz, Boolean.class)) {
      return true;
    }
    if (Objects.equals(clazz, boolean.class)) {
      return true;
    }
    return false;
  }
}

