package io.github.natswarchuan.module.schema.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.module.schema.constant.SchemaLogConstant;
import io.github.natswarchuan.module.schema.dto.EntityJsonSchemaDto;
import io.github.natswarchuan.module.schema.dto.PropertySchemaDto;
import io.github.natswarchuan.module.schema.util.SchemaTypeMappingUtil;
import io.github.natswarchuan.module.schema.util.ZodAndClientGeneratorUtil;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper generating TypeScript interface definitions and Draft-07 JSON Schema representations
 * dynamically by introspecting JPA Entity classes and their validation metadata.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class TypeScriptSchemaGeneratorHelper {

  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Standalone constructor without caller field-security visibility filtering. */
  public TypeScriptSchemaGeneratorHelper() {
    this(null);
  }

  /** Primary DI constructor stripping {@code @FieldSecurity}-restricted attributes from schemas. */
  public TypeScriptSchemaGeneratorHelper(
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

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

    for (final Field field :
        SchemaTypeMappingUtil.collectVisibleEntityFields(entityClass, fieldSecurityMaskingHelper)) {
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
    final String tsType = SchemaTypeMappingUtil.mapJavaTypeToTypeScript(field.getType());
    builder.append(SchemaConstant.TS_INDENT);
    builder.append(field.getName());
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
    for (final Field field :
        SchemaTypeMappingUtil.collectVisibleEntityFields(entityClass, fieldSecurityMaskingHelper)) {
      populatePropertySchema(field, propertyMap, requiredFields);
    }

    final EntityJsonSchemaDto dto =
        EntityJsonSchemaDto.builder()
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
    final PropertySchemaDto propertyDto =
        PropertySchemaDto.builder()
            .type(SchemaTypeMappingUtil.mapJavaTypeToJsonType(fieldType))
            .format(SchemaTypeMappingUtil.mapJavaTypeToJsonFormat(fieldType))
            .description(fieldName)
            .example(SchemaTypeMappingUtil.generateExampleValue(fieldType, fieldName))
            .build();
    propertyMap.put(fieldName, propertyDto);
    if (SchemaTypeMappingUtil.isFieldRequired(field)) {
      requiredFields.add(fieldName);
    }
  }

  /**
   * Delegates checking whether class represents a wrapper or primitive numeric type.
   *
   * @param clazz candidate class
   * @return {@code true} if numeric
   */
  public boolean isNumericType(final Class<?> clazz) {
    return SchemaTypeMappingUtil.isNumericType(clazz);
  }

  /**
   * Delegates checking whether class represents a wrapper or primitive boolean type.
   *
   * @param clazz candidate class
   * @return {@code true} if boolean
   */
  public boolean isBooleanType(final Class<?> clazz) {
    return SchemaTypeMappingUtil.isBooleanType(clazz);
  }

  /**
   * Generates a TypeScript Zod validation schema module for the target entity class.
   *
   * @param entityClass target JPA entity class
   * @return TypeScript Zod validation module source code
   */
  public String generateZodSchema(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entityName = entityClass.getSimpleName();
    log.info(SchemaLogConstant.LOG_START_GENERATE_ZOD, entityName);
    final String generated =
        ZodAndClientGeneratorUtil.generateZodSchema(entityClass, fieldSecurityMaskingHelper);
    log.info(SchemaLogConstant.LOG_FINISH_GENERATE_ZOD, entityName, generated.length());
    return generated;
  }

  /**
   * Generates a typed, zero-dependency TypeScript Fetch REST client module for the target entity.
   *
   * @param entityClass target JPA entity class
   * @return TypeScript Fetch API client module source code
   */
  public String generateTypedApiClient(final Class<?> entityClass) {
    return generateTypedApiClient(entityClass, null);
  }

  /**
   * Generates a typed, zero-dependency TypeScript Fetch REST client module for the target entity
   * honoring an optional custom controller {@code basePath}.
   *
   * @param entityClass target JPA entity class
   * @param basePath optional custom controller base path
   * @return TypeScript Fetch API client module source code
   */
  public String generateTypedApiClient(final Class<?> entityClass, final String basePath) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entityName = entityClass.getSimpleName();
    log.info(SchemaLogConstant.LOG_START_GENERATE_CLIENT, entityName);
    final String generated =
        ZodAndClientGeneratorUtil.generateTypedApiClient(entityClass, basePath);
    log.info(SchemaLogConstant.LOG_FINISH_GENERATE_CLIENT, entityName, generated.length());
    return generated;
  }

  /** Generates typed {@code @tanstack/react-query} v5 hooks for {@code entityClass}. */
  public String generateTanStackQueryHooks(final Class<?> entityClass) {
    return generateTanStackQueryHooks(entityClass, null);
  }

  /** Generates typed {@code @tanstack/react-query} v5 hooks targeting {@code basePath}. */
  public String generateTanStackQueryHooks(final Class<?> entityClass, final String basePath) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    return io.github.natswarchuan.module.schema.util.TanStackQueryCodegenUtil
        .generateTanStackHooks(entityClass, basePath);
  }

  /**
   * Dispatches any schema or typed client generation method onto a standardized {@link ApiResponse}.
   *
   * @param methodName invoked read controller schema method name
   * @param entityClass target JPA entity class
   * @return {@link ApiResponse} wrapping generated schema payload
   */
  public ApiResponse<?> generateSchemaResponse(
      final String methodName, final Class<?> entityClass) {
    return generateSchemaResponse(methodName, entityClass, null);
  }

  /** Dispatches schema generation forwarding resolved controller {@code basePath}. */
  public ApiResponse<?> generateSchemaResponse(
      final String methodName, final Class<?> entityClass, final String basePath) {
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_JSON)) {
      return ApiResponse.success(generateJsonSchema(entityClass));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_ZOD)) {
      return ApiResponse.success(generateZodSchema(entityClass));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_CLIENT)) {
      return ApiResponse.success(generateTypedApiClient(entityClass, basePath));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_TANSTACK)) {
      return ApiResponse.success(generateTanStackQueryHooks(entityClass, basePath));
    }
    return ApiResponse.success(generateTypeScriptDefinition(entityClass));
  }
}
