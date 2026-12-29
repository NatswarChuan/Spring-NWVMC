package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.schema.constant.ZodSchemaConstant;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure stateless generator synthesizing TypeScript Zod validation schemas and zero-dependency
 * typed Fetch REST API clients from JPA entity metadata and Jakarta Validation annotations.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class ZodAndClientGeneratorUtil {

  private ZodAndClientGeneratorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Generates a complete Zod validation schema module and inferred input type for the entity.
   *
   * @param entityClass target JPA entity class
   * @return TypeScript module declaring the Zod schema and inferred type alias
   */
  public static String generateZodSchema(final Class<?> entityClass) {
    return generateZodSchema(entityClass, null);
  }

  /** Generates a caller-scoped Zod validation schema omitting {@code @FieldSecurity}-restricted fields. */
  public static String generateZodSchema(
      final Class<?> entityClass, final FieldSecurityMaskingHelper maskingHelper) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entityName = entityClass.getSimpleName();
    final StringBuilder builder = new StringBuilder();
    builder.append(ZodSchemaConstant.ZOD_IMPORT);
    builder.append(String.format(ZodSchemaConstant.ZOD_DOC_TEMPLATE, entityName));
    builder.append(String.format(ZodSchemaConstant.ZOD_SCHEMA_HEADER, entityName));
    for (final Field field :
        SchemaTypeMappingUtil.collectVisibleEntityFields(entityClass, maskingHelper)) {
      appendZodField(builder, field);
    }
    builder.append(ZodSchemaConstant.ZOD_OBJECT_CLOSE);
    builder.append(
        String.format(ZodSchemaConstant.ZOD_INFERRED_TYPE_TEMPLATE, entityName, entityName));
    return builder.toString();
  }

  /**
   * Appends a single entity field declaration with Zod type and constraint modifiers.
   *
   * @param builder destination TypeScript source buffer
   * @param field reflected entity field
   */
  public static void appendZodField(final StringBuilder builder, final Field field) {
    if (Objects.isNull(field)) {
      return;
    }
    builder.append(ZodSchemaConstant.INDENT_TWO);
    builder.append(field.getName());
    builder.append(ZodSchemaConstant.COLON_SPACE);
    builder.append(resolveZodFieldExpression(field));
    if (!SchemaTypeMappingUtil.isFieldRequired(field)) {
      builder.append(ZodSchemaConstant.MODIFIER_OPTIONAL);
    }
    builder.append(ZodSchemaConstant.COMMA_NEWLINE);
  }

  /**
   * Resolves the Zod expression string combining Java base type mapping and Jakarta constraints.
   *
   * @param field reflected entity field
   * @return chained Zod validator expression without optional suffix
   */
  public static String resolveZodFieldExpression(final Field field) {
    final Class<?> fieldType = field.getType();
    if (Objects.equals(fieldType, String.class)) {
      return appendStringModifiers(ZodSchemaConstant.Z_STRING, field);
    }
    if (Objects.equals(fieldType, UUID.class)) {
      return ZodSchemaConstant.Z_STRING_UUID;
    }
    if (Objects.equals(fieldType, LocalDate.class)) {
      return ZodSchemaConstant.Z_STRING_DATE;
    }
    if (SchemaTypeMappingUtil.isTemporalType(fieldType)) {
      return ZodSchemaConstant.Z_STRING_DATETIME;
    }
    if (SchemaTypeMappingUtil.isNumericType(fieldType)) {
      return appendNumericModifiers(resolveBaseNumericZod(fieldType), field);
    }
    if (SchemaTypeMappingUtil.isBooleanType(fieldType)) {
      return ZodSchemaConstant.Z_BOOLEAN;
    }
    if (Collection.class.isAssignableFrom(fieldType)) {
      return ZodSchemaConstant.Z_ARRAY_UNKNOWN;
    }
    return ZodSchemaConstant.Z_UNKNOWN;
  }

  /**
   * Resolves base Zod numeric expression with {@code .int()} suffix when integral.
   *
   * @param fieldType numeric Java field type
   * @return base {@code z.number()} or {@code z.number().int()} expression
   */
  public static String resolveBaseNumericZod(final Class<?> fieldType) {
    if (SchemaTypeMappingUtil.isIntegerType(fieldType)) {
      return ZodSchemaConstant.Z_NUMBER + ZodSchemaConstant.Z_INT_SUFFIX;
    }
    return ZodSchemaConstant.Z_NUMBER;
  }

  /**
   * Appends string validation modifiers derived from Jakarta {@code @NotBlank}, {@code @NotEmpty},
   * {@code @Size}, and {@code @Email} constraints.
   *
   * @param baseExpression initial Zod string expression
   * @param field reflected entity field
   * @return enriched Zod string expression
   */
  public static String appendStringModifiers(final String baseExpression, final Field field) {
    final StringBuilder expr = new StringBuilder(baseExpression);
    appendNotEmptyModifier(expr, field);
    if (Objects.nonNull(field.getAnnotation(Email.class))) {
      expr.append(ZodSchemaConstant.MODIFIER_EMAIL);
    }
    appendSizeBounds(expr, field.getAnnotation(Size.class));
    return expr.toString();
  }

  /**
   * Appends {@code .min(1)} when a string field is marked {@code @NotBlank} or {@code @NotEmpty}.
   *
   * @param expr expression buffer
   * @param field reflected entity field
   */
  public static void appendNotEmptyModifier(final StringBuilder expr, final Field field) {
    if (Objects.nonNull(field.getAnnotation(NotBlank.class))) {
      expr.append(ZodSchemaConstant.MODIFIER_MIN_ONE);
      return;
    }
    if (Objects.nonNull(field.getAnnotation(NotEmpty.class))) {
      expr.append(ZodSchemaConstant.MODIFIER_MIN_ONE);
    }
  }

  /**
   * Appends explicit {@code @Size} min and max bounds onto a Zod string expression buffer.
   *
   * @param expr expression buffer
   * @param size optional {@code @Size} annotation
   */
  public static void appendSizeBounds(final StringBuilder expr, final Size size) {
    if (Objects.isNull(size)) {
      return;
    }
    if (size.min() > CommonConstant.ZERO) {
      expr.append(ZodSchemaConstant.MODIFIER_MIN_PREFIX)
          .append(size.min())
          .append(ZodSchemaConstant.CLOSE_PAREN);
    }
    if (size.max() < Integer.MAX_VALUE) {
      expr.append(ZodSchemaConstant.MODIFIER_MAX_PREFIX)
          .append(size.max())
          .append(ZodSchemaConstant.CLOSE_PAREN);
    }
  }

  /**
   * Appends numeric constraint modifiers from {@code @Positive}, {@code @PositiveOrZero},
   * {@code @Min}, and {@code @Max} annotations.
   *
   * @param baseExpression initial numeric Zod expression
   * @param field reflected entity field
   * @return enriched numeric Zod expression
   */
  public static String appendNumericModifiers(final String baseExpression, final Field field) {
    final StringBuilder expr = new StringBuilder(baseExpression);
    if (Objects.nonNull(field.getAnnotation(Positive.class))) {
      expr.append(ZodSchemaConstant.MODIFIER_POSITIVE);
    }
    if (Objects.nonNull(field.getAnnotation(PositiveOrZero.class))) {
      expr.append(ZodSchemaConstant.MODIFIER_NONNEGATIVE);
    }
    final Min minAnnotation = field.getAnnotation(Min.class);
    if (Objects.nonNull(minAnnotation)) {
      expr.append(ZodSchemaConstant.MODIFIER_MIN_PREFIX)
          .append(minAnnotation.value())
          .append(ZodSchemaConstant.CLOSE_PAREN);
    }
    final Max maxAnnotation = field.getAnnotation(Max.class);
    if (Objects.nonNull(maxAnnotation)) {
      expr.append(ZodSchemaConstant.MODIFIER_MAX_PREFIX)
          .append(maxAnnotation.value())
          .append(ZodSchemaConstant.CLOSE_PAREN);
    }
    return expr.toString();
  }

  /**
   * Generates a typed, zero-dependency TypeScript Fetch API client module targeting the entity's
   * standardized REST base path resolved via {@link NamingConventionUtil#buildRestEndpointPath}.
   *
   * @param entityClass target JPA entity class
   * @return TypeScript Fetch client module source code
   */
  public static String generateTypedApiClient(final Class<?> entityClass) {
    return generateTypedApiClient(entityClass, null);
  }

  /** Generates a typed Fetch API client honoring an optional custom {@code @AutoRestController} path. */
  public static String generateTypedApiClient(
      final Class<?> entityClass, final String customBasePath) {
    if (Objects.isNull(entityClass)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String entityName = entityClass.getSimpleName();
    final String basePath = resolveClientBasePath(entityClass, customBasePath);
    final StringBuilder builder = new StringBuilder();
    builder.append(String.format(ZodSchemaConstant.CLIENT_DOC_TEMPLATE, entityName, basePath));
    builder.append(String.format(ZodSchemaConstant.CLIENT_ENTITY_IMPORT_TEMPLATE, entityName));
    builder.append(ZodSchemaConstant.CLIENT_TYPES_PREAMBLE);
    builder.append(ZodSchemaConstant.CLIENT_FETCH_HELPER);
    builder.append(String.format(ZodSchemaConstant.CLIENT_OBJECT_TEMPLATE, entityName, basePath));
    return builder.toString();
  }

  /** Resolves explicit custom path, annotation path, or default entity REST path. */
  public static String resolveClientBasePath(
      final Class<?> entityClass, final String customBasePath) {
    final String trimmedCustom = trimIfNonBlank(customBasePath);
    if (Objects.nonNull(trimmedCustom)) {
      return trimmedCustom;
    }
    final String annotatedPath = resolveAnnotationBasePath(entityClass);
    if (Objects.nonNull(annotatedPath)) {
      return annotatedPath;
    }
    return NamingConventionUtil.buildRestEndpointPath(entityClass.getSimpleName());
  }

  /** Extracts trimmed non-blank path declared on {@link AutoRestController}, or {@code null}. */
  public static String resolveAnnotationBasePath(final Class<?> entityClass) {
    final AutoRestController annotation = entityClass.getAnnotation(AutoRestController.class);
    if (Objects.isNull(annotation)) {
      return null;
    }
    final String base = trimIfNonBlank(annotation.basePath());
    if (Objects.nonNull(base)) {
      return base;
    }
    return trimIfNonBlank(annotation.path());
  }

  /** Returns trimmed value when non-null and non-blank, otherwise {@code null}. */
  public static String trimIfNonBlank(final String value) {
    if (Objects.isNull(value)) {
      return null;
    }
    final String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }
}
