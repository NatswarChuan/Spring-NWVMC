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
import java.util.Set;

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
    appendDtoFields(sb, entityClass, fields);
    final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context =
        io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto.builder()
            .entityClass(entityClass).entityName(entityName).fields(fields).build();
    appendFromEntityMapper(sb, context);
    appendToEntityMapper(sb, context);
    appendApplyMutableFieldsMapper(sb, context);
    return sb.toString();
  }

  /** Appends eligible entity fields (audit/tenant/owner read-only, Jakarta annotations kept). */
  public static void appendDtoFields(final StringBuilder sb, final List<Field> fields) {
    appendDtoFields(sb, null, fields);
  }

  /** Appends eligible entity fields marking audit/tenant/owner fields {@code READ_ONLY}. */
  public static void appendDtoFields(
      final StringBuilder sb, final Class<?> entityClass, final List<Field> fields) {
    final Set<String> protectedFields =
        ControllerEjectionValidationUtil.resolveProtectedFieldNames(entityClass);
    for (final Field field : fields) {
      if (isEligibleDtoField(field)) {
        ControllerEjectionValidationUtil.appendSingleDtoField(sb, field, protectedFields);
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
   * @param context ejection template context carrying entity class, name, and fields
   */
  public static void appendFromEntityMapper(
      final StringBuilder sb,
      final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context) {
    final Class<?> entityClass = context.getEntityClass();
    final String entityName = context.getEntityName();
    final List<Field> fields = context.getFields();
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
   * @param context ejection template context carrying entity class, name, and fields
   */
  public static void appendToEntityMapper(
      final StringBuilder sb,
      final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context) {
    final Class<?> entityClass = context.getEntityClass();
    final String entityName = context.getEntityName();
    final List<Field> fields = context.getFields();
    final Set<String> protectedFields =
        ControllerEjectionValidationUtil.resolveProtectedFieldNames(entityClass);
    if (hasCompatibleBuilder(entityClass, fields)) {
      appendBuilderToEntity(sb, context, protectedFields);
      return;
    }
    sb.append(
        String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_HEADER, entityName));
    for (final Field field : fields) {
      appendSetterLineIfPresent(sb, context, field);
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_FOOTER);
  }

  /** Appends Builder-based {@code toEntity()} excluding protected audit/tenant/owner fields. */
  public static void appendBuilderToEntity(
      final StringBuilder sb, final String entityName, final List<Field> fields) {
    final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto ctx =
        io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto.builder()
            .entityName(entityName).fields(fields).build();
    appendBuilderToEntity(sb, ctx, EscapeHatchTemplateConstant.PROTECTED_AUDIT_FIELDS);
  }

  /** Appends Builder-based {@code toEntity()} lines cleanly without nested conditionals. */
  public static void appendBuilderToEntity(
      final StringBuilder sb,
      final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context,
      final Set<String> protectedFields) {
    sb.append(
        String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_HEADER, context.getEntityName()));
    for (final Field field : context.getFields()) {
      if (isCreateWritableField(field, protectedFields)) {
        sb.append(String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_LINE, field.getName()));
      }
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_BUILDER_CLOSE);
  }

  /** Returns {@code true} when {@code field} is DTO-eligible and not protected from create. */
  public static boolean isCreateWritableField(
      final Field field, final Set<String> protectedFields) {
    if (!isEligibleDtoField(field)) {
      return false;
    }
    return !protectedFields.contains(field.getName());
  }

  /** Appends {@code applyMutableFields(existing)} preserving audit/version/deleted/ID state. */
  public static void appendApplyMutableFieldsMapper(
      final StringBuilder sb,
      final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context) {
    ControllerEjectionMergeUtil.appendApplyMutableFieldsMapper(sb, context);
  }

  /** Checks whether {@code entityClass} declares an instance {@code toBuilder()} method. */
  public static boolean hasToBuilderMethod(final Class<?> entityClass, final List<Field> fields) {
    return ControllerEjectionMergeUtil.hasToBuilderMethod(entityClass, fields);
  }

  /** Checks whether a DTO field is eligible for mutation during {@code applyMutableFields}. */
  public static boolean isMutableDtoField(final Field field) {
    return ControllerEjectionMergeUtil.isMutableDtoField(field);
  }

  /** Appends a single setter assignment line if {@code entityClass} declares the matching setter. */
  public static void appendSetterLineIfPresent(
      final StringBuilder sb, final Class<?> entityClass, final Field field) {
    appendSetterLineIfPresent(
        sb,
        io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto.builder()
            .entityClass(entityClass).build(),
        field);
  }

  /** Appends one setter line for a create-writable field if declared on {@code context}. */
  public static void appendSetterLineIfPresent(
      final StringBuilder sb,
      final io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto context,
      final Field field) {
    final Class<?> entityClass = context.getEntityClass();
    final Set<String> protectedFields =
        ControllerEjectionValidationUtil.resolveProtectedFieldNames(entityClass);
    if (!isCreateWritableField(field, protectedFields)) {
      return;
    }
    final String capitalized = LambdaAccessorUtil.capitalizePropertyName(field.getName());
    final Method setter = ReflectionMetadataCacheUtil.resolveMethod(
        entityClass, CommonConstant.SETTER_PREFIX + capitalized, field.getType());
    if (Objects.nonNull(setter)) {
      sb.append(String.format(
          EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_SETTER_LINE, capitalized, field.getName()));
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
