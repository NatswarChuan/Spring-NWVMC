package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchTemplateConstant;
import io.github.natswarchuan.common.util.LambdaAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;

/**
 * Pure static DTO code synthesis helper extracting entity hierarchy fields, compilable getter/
 * setter mappings, and Builder-compatible {@code fromEntity} / {@code toEntity} methods for
 * ejected Spring Boot 3 artifacts.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class ControllerEjectionDtoUtil {

  private ControllerEjectionDtoUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds standalone DTO source code complete with matching filename class name, Builder-based
   * {@code fromEntity}, and compilable {@code toEntity} conversion.
   *
   * @param entityClass target entity class
   * @param dtoPkg destination package for generated DTO
   * @param entityPkg package declaring entity class
   * @return formatted Java source string
   */
  public static String buildDtoSource(
      final Class<?> entityClass, final String dtoPkg, final String entityPkg) {
    final String entityName = entityClass.getSimpleName();
    final StringBuilder sb = new StringBuilder();
    sb.append(
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_DTO_HEADER, dtoPkg, entityPkg, entityName));
    final List<Field> fields = ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass);
    appendDtoFields(sb, fields);
    appendFromEntityMapper(sb, entityClass, entityName, fields);
    appendToEntityMapper(sb, entityClass, entityName, fields);
    appendApplyMutableFieldsMapper(sb, entityClass, entityName, fields);
    return sb.toString();
  }

  /**
   * Appends eligible entity fields to generated DTO body using compilable Java type names.
   *
   * @param sb target buffer
   * @param fields entity hierarchy fields
   */
  public static void appendDtoFields(final StringBuilder sb, final List<Field> fields) {
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        final String typeName = resolveFieldTypeName(field);
        sb.append(
            String.format(
                EscapeHatchTemplateConstant.TEMPLATE_DTO_FIELD, typeName, field.getName()));
      }
    }
  }

  /**
   * Resolves a compilable Java type name preserving generic arguments cleanly.
   *
   * @param field reflected entity field
   * @return canonical or parameterized Java type name
   */
  public static String resolveFieldTypeName(final Field field) {
    final String genericName = field.getGenericType().getTypeName();
    if (Objects.nonNull(genericName)) {
      return genericName.replace(
          EscapeHatchTemplateConstant.PREFIX_DOLLAR_SYNTHETIC, CommonConstant.DOT_SEPARATOR);
    }
    return field.getType().getCanonicalName();
  }

  /**
   * Appends Builder-based {@code fromEntity} mapper lines using verified getter methods.
   *
   * @param sb target buffer
   * @param entityClass target entity class
   * @param entityName entity simple name
   * @param fields entity hierarchy fields
   */
  public static void appendFromEntityMapper(
      final StringBuilder sb,
      final Class<?> entityClass,
      final String entityName,
      final List<Field> fields) {
    sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_MAPPERS_HEADER, entityName));
    for (final Field field : fields) {
      if (!isEligibleDtoField(field)) {
        continue;
      }
      final String capitalized = LambdaAccessorUtil.capitalizePropertyName(field.getName());
      final String getterTemplate = resolveGetterLineTemplate(entityClass, field, capitalized);
      if (Objects.nonNull(getterTemplate)) {
        sb.append(String.format(getterTemplate, field.getName(), capitalized));
      }
    }
  }

  /**
   * Resolves the getter line template matching an existing public accessor on {@code entityClass}.
   *
   * @param entityClass entity class
   * @param field field metadata
   * @param capitalized capitalized property name
   * @return getter format template or {@code null} when no readable accessor exists
   */
  public static String resolveGetterLineTemplate(
      final Class<?> entityClass, final Field field, final String capitalized) {
    final Method stdGetter =
        ReflectionMetadataCacheUtil.resolveMethod(
            entityClass, CommonConstant.GETTER_PREFIX + capitalized);
    if (Objects.nonNull(stdGetter)) {
      return EscapeHatchTemplateConstant.TEMPLATE_DTO_FROM_LINE;
    }
    if (!Objects.equals(field.getType(), boolean.class)) {
      return null;
    }
    final Method boolGetter =
        ReflectionMetadataCacheUtil.resolveMethod(
            entityClass, CommonConstant.IS_PREFIX + capitalized);
    if (Objects.nonNull(boolGetter)) {
      return EscapeHatchTemplateConstant.TEMPLATE_DTO_FROM_BOOL_LINE;
    }
    return null;
  }

  /**
   * Appends either builder-based or constructor+setter {@code toEntity()} lines depending on the
   * actual methods declared by {@code entityClass}.
   *
   * @param sb target buffer
   * @param entityClass entity class
   * @param entityName entity simple name
   * @param fields entity hierarchy fields
   */
  public static void appendToEntityMapper(
      final StringBuilder sb,
      final Class<?> entityClass,
      final String entityName,
      final List<Field> fields) {
    if (hasCompatibleBuilder(entityClass, fields)) {
      appendBuilderToEntity(sb, entityName, fields);
      return;
    }
    sb.append(
        String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_HEADER, entityName));
    for (final Field field : fields) {
      appendSetterLineIfPresent(sb, entityClass, field);
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_FOOTER);
  }

  /**
   * Appends Builder-based {@code toEntity()} lines cleanly without nested conditionals.
   *
   * @param sb target source buffer
   * @param entityName entity simple name
   * @param fields entity hierarchy fields
   */
  public static void appendBuilderToEntity(
      final StringBuilder sb, final String entityName, final List<Field> fields) {
    sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_HEADER, entityName));
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_LINE, field.getName()));
      }
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_BUILDER_CLOSE);
  }

  /** Appends {@code applyMutableFields(existing)} preserving audit/version/deleted/ID state. */
  public static void appendApplyMutableFieldsMapper(
      final StringBuilder sb,
      final Class<?> entityClass,
      final String entityName,
      final List<Field> fields) {
    ControllerEjectionMergeUtil.appendApplyMutableFieldsMapper(
        sb, entityClass, entityName, fields);
  }

  /** Checks whether {@code entityClass} declares an instance {@code toBuilder()} method. */
  public static boolean hasToBuilderMethod(final Class<?> entityClass, final List<Field> fields) {
    return ControllerEjectionMergeUtil.hasToBuilderMethod(entityClass, fields);
  }

  /** Checks whether a DTO field is eligible for mutation during {@code applyMutableFields}. */
  public static boolean isMutableDtoField(final Field field) {
    return ControllerEjectionMergeUtil.isMutableDtoField(field);
  }

  /**
   * Appends a single setter assignment line if {@code entityClass} declares the matching setter.
   *
   * @param sb target source buffer
   * @param entityClass entity class
   * @param field candidate field
   */
  public static void appendSetterLineIfPresent(
      final StringBuilder sb, final Class<?> entityClass, final Field field) {
    if (!isEligibleDtoField(field)) {
      return;
    }
    final String capitalized = LambdaAccessorUtil.capitalizePropertyName(field.getName());
    final Method setter =
        ReflectionMetadataCacheUtil.resolveMethod(
            entityClass, CommonConstant.SETTER_PREFIX + capitalized, field.getType());
    if (Objects.nonNull(setter)) {
      sb.append(
          String.format(
              EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_LINE,
              capitalized,
              field.getName()));
    }
  }

  /**
   * Verifies whether {@code entityClass} exposes a static {@code builder()} method supporting all
   * eligible fields.
   *
   * @param entityClass entity class
   * @param fields eligible entity fields
   * @return {@code true} when {@code Entity.builder()} compiles for all fields
   */
  public static boolean hasCompatibleBuilder(
      final Class<?> entityClass, final List<Field> fields) {
    final Method builderFactory =
        ReflectionMetadataCacheUtil.resolveMethod(entityClass, CommonConstant.METHOD_BUILDER);
    if (Objects.isNull(builderFactory)) {
      return false;
    }
    if (!Modifier.isStatic(builderFactory.getModifiers())) {
      return false;
    }
    final Class<?> builderType = builderFactory.getReturnType();
    for (final Field field : fields) {
      if (!isEligibleDtoField(field)) {
        continue;
      }
      final Method builderMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builderType, field.getName(), field.getType());
      if (Objects.isNull(builderMethod)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Checks whether field should appear inside generated DTO source code.
   *
   * @param field candidate entity field
   * @return {@code true} if non-static and non-synthetic
   */
  public static boolean isEligibleDtoField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.getName().startsWith(EscapeHatchTemplateConstant.PREFIX_DOLLAR_SYNTHETIC)) {
      return false;
    }
    return !Objects.equals(field.getName(), EscapeHatchTemplateConstant.FIELD_SERIAL_VERSION_UID);
  }
}
