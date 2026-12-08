package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * OpenAPI 3.0 component schema synthesizer generating structured {@code components.schemas}
 * entries for registered {@code @AutoRestController} entity/DTO classes while flagging {@link
 * FieldSecurity}-restricted attributes cleanly.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class OpenApiSchemaSynthesisUtil {

  private OpenApiSchemaSynthesisUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers an entity or DTO type for automatic inclusion in generated OpenAPI {@code
   * components.schemas}.
   *
   * @param schemaClass entity or DTO class
   */
  public static void registerSchemaClass(final Class<?> schemaClass) {
    if (Objects.isNull(schemaClass)) {
      return;
    }
    if (schemaClass.isInterface()) {
      return;
    }
    if (schemaClass.isPrimitive()) {
      return;
    }
    if (Objects.equals(schemaClass, Object.class)) {
      return;
    }
    if (Objects.equals(schemaClass, Void.class)) {
      return;
    }
    OpenApiConstant.REGISTERED_SCHEMA_ENTITIES.add(schemaClass);
  }

  /**
   * Synthesizes schemas for all registered entities into {@code openApi.getComponents().getSchemas()}
   * without overwriting explicitly customized host component schemas.
   *
   * @param openApi target OpenAPI model
   */
  public static void populateRegisteredEntitySchemas(final OpenAPI openApi) {
    if (Objects.isNull(openApi)) {
      return;
    }
    Components components = openApi.getComponents();
    if (Objects.isNull(components)) {
      components = new Components();
      openApi.setComponents(components);
    }
    for (final Class<?> entityClass : OpenApiConstant.REGISTERED_SCHEMA_ENTITIES) {
      final String schemaName = entityClass.getSimpleName();
      if (!hasExistingSchema(components, schemaName)) {
        components.addSchemas(schemaName, buildObjectSchema(entityClass));
      }
    }
  }

  /** Checks whether {@code components} already holds a schema definition named {@code name}. */
  public static boolean hasExistingSchema(final Components components, final String name) {
    if (Objects.isNull(components.getSchemas())) {
      return false;
    }
    return components.getSchemas().containsKey(name);
  }

  /**
   * Constructs an OpenAPI object {@link Schema} inspecting declared fields and marking {@link
   * FieldSecurity}-restricted attributes.
   *
   * @param targetClass target entity or DTO class
   * @return synthesized OpenAPI {@link Schema}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_RAWTYPES)
  public static Schema<?> buildObjectSchema(final Class<?> targetClass) {
    final Schema<?> objectSchema = new Schema<>().type(OpenApiConstant.TYPE_OBJECT);
    final Map<String, Schema> properties = new LinkedHashMap<>();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      properties.put(field.getName(), buildFieldSchema(field));
    }
    objectSchema.setProperties(properties);
    return objectSchema;
  }

  /** Synthesizes a property {@link Schema} honoring Java type mapping and {@link FieldSecurity}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_RAWTYPES)
  public static Schema<?> buildFieldSchema(final Field field) {
    final Schema<?> propSchema = resolveScalarSchema(field.getType());
    final FieldSecurity fieldSecurity =
        AnnotationReflectionUtil.findAnnotation(field, FieldSecurity.class);
    if (Objects.nonNull(fieldSecurity)) {
      propSchema.nullable(Boolean.TRUE);
      propSchema.setDescription(
          buildProtectedDescription(propSchema.getDescription(), fieldSecurity));
      propSchema.addExtension(OpenApiConstant.EXT_FIELD_SECURITY_MASKED, Boolean.TRUE);
    }
    return propSchema;
  }

  /** Appends clear {@code @FieldSecurity} notice to field description metadata. */
  public static String buildProtectedDescription(
      final String baseDesc, final FieldSecurity fieldSecurity) {
    if (Objects.nonNull(baseDesc)) {
      return baseDesc + OpenApiConstant.SCHEMA_FIELD_SECURITY_MASKED_NOTE;
    }
    if (fieldSecurity.nullifyInsteadOfMask()) {
      return OpenApiConstant.SCHEMA_FIELD_SECURITY_MASKED_NOTE.trim();
    }
    return OpenApiConstant.SCHEMA_FIELD_SECURITY_MASKED_NOTE.trim();
  }

  /** Maps common Java field types to OpenAPI 3.0 type/format definitions. */
  @SuppressWarnings(CommonConstant.SUPPRESS_RAWTYPES)
  public static Schema<?> resolveScalarSchema(final Class<?> fieldType) {
    if (Objects.equals(fieldType, UUID.class)) {
      return new Schema<>().type(OpenApiConstant.TYPE_STRING).format(OpenApiConstant.FORMAT_UUID);
    }
    if (Objects.equals(fieldType, LocalDate.class)) {
      return new Schema<>().type(OpenApiConstant.TYPE_STRING).format(OpenApiConstant.FORMAT_DATE);
    }
    if (isDateTimeType(fieldType)) {
      return new Schema<>()
          .type(OpenApiConstant.TYPE_STRING)
          .format(OpenApiConstant.FORMAT_DATE_TIME);
    }
    if (isBooleanType(fieldType)) {
      return new Schema<>().type(OpenApiConstant.TYPE_BOOLEAN);
    }
    if (isIntegerType(fieldType)) {
      return new Schema<>().type(OpenApiConstant.TYPE_INTEGER);
    }
    if (isNumberType(fieldType)) {
      return new Schema<>().type(OpenApiConstant.TYPE_NUMBER);
    }
    if (Collection.class.isAssignableFrom(fieldType)) {
      return new Schema<>().type(OpenApiConstant.TYPE_ARRAY);
    }
    return new Schema<>().type(OpenApiConstant.TYPE_STRING);
  }

  /** Checks date-time classes mapped to OpenAPI {@code date-time}. */
  public static boolean isDateTimeType(final Class<?> type) {
    if (Objects.equals(type, LocalDateTime.class)) {
      return true;
    }
    if (Objects.equals(type, Instant.class)) {
      return true;
    }
    return Objects.equals(type, OffsetDateTime.class);
  }

  /** Checks primitive and boxed boolean types. */
  public static boolean isBooleanType(final Class<?> type) {
    if (Objects.equals(type, boolean.class)) {
      return true;
    }
    return Objects.equals(type, Boolean.class);
  }

  /** Checks primitive and boxed integer/long types. */
  public static boolean isIntegerType(final Class<?> type) {
    if (Objects.equals(type, int.class)) {
      return true;
    }
    if (Objects.equals(type, Integer.class)) {
      return true;
    }
    if (Objects.equals(type, long.class)) {
      return true;
    }
    return Objects.equals(type, Long.class);
  }

  /** Checks decimal/floating numeric types. */
  public static boolean isNumberType(final Class<?> type) {
    if (Objects.equals(type, BigDecimal.class)) {
      return true;
    }
    if (Objects.equals(type, double.class)) {
      return true;
    }
    return Objects.equals(type, Double.class);
  }
}
