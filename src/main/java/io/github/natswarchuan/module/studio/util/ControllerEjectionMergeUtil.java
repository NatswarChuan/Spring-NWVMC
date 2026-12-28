package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchTemplateConstant;
import io.github.natswarchuan.common.util.LambdaAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.studio.dto.EjectionTemplateContextDto;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure static utility generating {@code applyMutableFields(existing)} merge mappers that preserve
 * immutable audit, version, soft-delete, tenant, owner, and primary key fields on ejected DTOs.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-21
 */
public final class ControllerEjectionMergeUtil {

  private ControllerEjectionMergeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Appends {@code applyMutableFields(existing)} preserving audit/tenant/owner/ID fields. */
  public static void appendApplyMutableFieldsMapper(
      final StringBuilder sb, final EjectionTemplateContextDto context) {
    final Class<?> entityClass = context.getEntityClass();
    final String entityName = context.getEntityName();
    final List<Field> fields = context.getFields();
    final Set<String> protectedFields =
        ControllerEjectionValidationUtil.resolveProtectedFieldNames(entityClass);
    if (hasToBuilderMethod(entityClass, fields, protectedFields)) {
      appendBuilderMergeLines(sb, context, protectedFields);
      return;
    }
    sb.append(
        String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_MERGE_SETTER_HEADER, entityName));
    for (final Field field : fields) {
      if (isMutableDtoField(field, protectedFields)) {
        appendMergeSetterLineIfPresent(sb, entityClass, field);
      }
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_MERGE_SETTER_FOOTER);
  }

  /** Appends builder-based merge lines preserving immutable audit attributes. */
  public static void appendBuilderMergeLines(
      final StringBuilder sb, final String entityName, final List<Field> fields) {
    appendBuilderMergeLines(
        sb,
        EjectionTemplateContextDto.builder().entityName(entityName).fields(fields).build(),
        EscapeHatchTemplateConstant.PROTECTED_AUDIT_FIELDS);
  }

  /** Appends builder-based merge field lines preserving all protected entity attributes. */
  public static void appendBuilderMergeLines(
      final StringBuilder sb,
      final EjectionTemplateContextDto context,
      final Set<String> protectedFields) {
    sb.append(
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_DTO_MERGE_BUILDER_HEADER,
            context.getEntityName()));
    for (final Field field : context.getFields()) {
      if (isMutableDtoField(field, protectedFields)) {
        sb.append(
            String.format(EscapeHatchTemplateConstant.TEMPLATE_DTO_TO_LINE, field.getName()));
      }
    }
    sb.append(EscapeHatchTemplateConstant.TEMPLATE_DTO_MERGE_BUILDER_FOOTER);
  }

  /** Appends a single {@code existing.setX(this.x)} line when a matching setter exists. */
  public static void appendMergeSetterLineIfPresent(
      final StringBuilder sb, final Class<?> entityClass, final Field field) {
    final String capitalized = LambdaAccessorUtil.capitalizePropertyName(field.getName());
    final Method setter =
        ReflectionMetadataCacheUtil.resolveMethod(
            entityClass, CommonConstant.SETTER_PREFIX + capitalized, field.getType());
    if (Objects.nonNull(setter)) {
      sb.append(
          String.format(
              EscapeHatchTemplateConstant.TEMPLATE_DTO_MERGE_SETTER_LINE,
              capitalized,
              field.getName()));
    }
  }

  /** Checks whether {@code entityClass} declares an instance {@code toBuilder()} method. */
  public static boolean hasToBuilderMethod(final Class<?> entityClass, final List<Field> fields) {
    return hasToBuilderMethod(
        entityClass, fields, EscapeHatchTemplateConstant.PROTECTED_AUDIT_FIELDS);
  }

  /** Checks whether {@code entityClass} supports {@code toBuilder()} for all mutable fields. */
  public static boolean hasToBuilderMethod(
      final Class<?> entityClass, final List<Field> fields, final Set<String> protectedFields) {
    final Method toBuilder =
        ReflectionMetadataCacheUtil.resolveMethod(
            entityClass, EscapeHatchTemplateConstant.METHOD_TO_BUILDER);
    if (Objects.isNull(toBuilder)) {
      return false;
    }
    if (Modifier.isStatic(toBuilder.getModifiers())) {
      return false;
    }
    final Class<?> builderType = toBuilder.getReturnType();
    for (final Field field : fields) {
      if (!isMutableDtoField(field, protectedFields)) {
        continue;
      }
      if (Objects.isNull(
          ReflectionMetadataCacheUtil.resolveMethod(
              builderType, field.getName(), field.getType()))) {
        return false;
      }
    }
    return true;
  }

  /** Checks whether a DTO field is eligible for mutation using default protected audit fields. */
  public static boolean isMutableDtoField(final Field field) {
    return isMutableDtoField(field, EscapeHatchTemplateConstant.PROTECTED_AUDIT_FIELDS);
  }

  /** Checks whether a DTO field is eligible for mutation outside {@code protectedFields}. */
  public static boolean isMutableDtoField(final Field field, final Set<String> protectedFields) {
    if (!ControllerEjectionDtoUtil.isEligibleDtoField(field)) {
      return false;
    }
    return !protectedFields.contains(field.getName());
  }
}
