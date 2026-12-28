package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchTemplateConstant;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure static utility resolving protected mass-assignment field names and preserving Jakarta Bean
 * Validation constraint annotations during Spring-NWVMC code ejection.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-28
 */
public final class ControllerEjectionValidationUtil {

  private ControllerEjectionValidationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves audit, multi-tenant discriminator, and row-owner field names excluded from ejected
   * {@code toEntity()} create mappings and marked {@code READ_ONLY} on generated DTOs.
   *
   * @param entityClass source JPA entity class
   * @return mutable set of protected field names
   */
  public static Set<String> resolveProtectedFieldNames(final Class<?> entityClass) {
    final Set<String> protectedFields =
        new LinkedHashSet<>(EscapeHatchTemplateConstant.PROTECTED_AUDIT_FIELDS);
    if (Objects.isNull(entityClass)) {
      return protectedFields;
    }
    addAnnotationFieldIfNonBlank(protectedFields, resolveTenantField(entityClass));
    addAnnotationFieldIfNonBlank(protectedFields, resolveOwnerField(entityClass));
    return protectedFields;
  }

  /** Extracts {@code @MultiTenant#tenantField()} when declared on {@code entityClass}. */
  public static String resolveTenantField(final Class<?> entityClass) {
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return null;
    }
    return multiTenant.tenantField();
  }

  /** Extracts {@code @EntitySecurity#ownerField()} when declared on {@code entityClass}. */
  public static String resolveOwnerField(final Class<?> entityClass) {
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(security)) {
      return null;
    }
    return security.ownerField();
  }

  /** Adds a field identifier to {@code target} when non-null and non-blank. */
  public static void addAnnotationFieldIfNonBlank(
      final Set<String> target, final String fieldName) {
    if (Objects.isNull(fieldName)) {
      return;
    }
    if (!fieldName.isBlank()) {
      target.add(fieldName.trim());
    }
  }

  /**
   * Appends fully qualified {@code jakarta.validation.constraints.*} annotations declared on
   * {@code field} with non-default scalar attributes so ejected standalone DTOs retain {@code
   * @Valid} constraints cleanly.
   *
   * @param sb destination DTO source buffer
   * @param field source entity field
   */
  public static void appendJakartaValidationAnnotations(
      final StringBuilder sb, final Field field) {
    for (final Annotation annotation : field.getAnnotations()) {
      final Class<? extends Annotation> annType = annotation.annotationType();
      final String fqcn = annType.getName();
      if (!fqcn.startsWith(EscapeHatchTemplateConstant.PREFIX_JAKARTA_CONSTRAINTS)) {
        continue;
      }
      sb.append(EscapeHatchTemplateConstant.PREFIX_INDENT_ANNOTATION)
          .append(fqcn)
          .append(formatNonDefaultAttributes(annType, annotation))
          .append(EscapeHatchTemplateConstant.DTO_NEWLINE);
    }
  }

  /** Formats compilable non-default scalar attributes of a Jakarta constraint annotation. */
  public static String formatNonDefaultAttributes(
      final Class<? extends Annotation> annType, final Annotation annotation) {
    final List<String> entries = new ArrayList<>();
    for (final Method attr : annType.getDeclaredMethods()) {
      final String formatted = formatSingleAttribute(attr, annotation);
      if (Objects.nonNull(formatted)) {
        entries.add(formatted);
      }
    }
    if (entries.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    return EscapeHatchTemplateConstant.ANN_OPEN_PAREN
        + String.join(EscapeHatchTemplateConstant.ANN_ATTR_SEP, entries)
        + EscapeHatchTemplateConstant.ANN_CLOSE_PAREN;
  }

  /** Formats one non-default scalar attribute entry, or returns {@code null} when skipped. */
  public static String formatSingleAttribute(final Method attr, final Annotation annotation) {
    final String name = attr.getName();
    if (isSkippedValidationAttribute(name)) {
      return null;
    }
    try {
      final Object value = attr.invoke(annotation);
      if (Objects.isNull(value)) {
        return null;
      }
      if (Objects.equals(value, attr.getDefaultValue())) {
        return null;
      }
      return formatScalarAttributeValue(name, value);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /** Returns {@code true} for boilerplate Jakarta attributes omitted from ejected DTOs. */
  public static boolean isSkippedValidationAttribute(final String name) {
    if (Objects.equals(name, EscapeHatchTemplateConstant.ATTR_GROUPS)) {
      return true;
    }
    if (Objects.equals(name, EscapeHatchTemplateConstant.ATTR_PAYLOAD)) {
      return true;
    }
    return Objects.equals(name, EscapeHatchTemplateConstant.ATTR_MESSAGE);
  }

  /** Renders supported scalar annotation attribute values as valid Java literal assignments. */
  public static String formatScalarAttributeValue(final String name, final Object value) {
    if (value instanceof String strValue) {
      final String escaped =
          strValue
              .replace(CommonConstant.STR_SYMBOL_22, CommonConstant.STR_SYMBOL_22 + CommonConstant.STR_SYMBOL_22)
              .replace(EscapeHatchTemplateConstant.ANN_QUOTE, CommonConstant.STR_SYMBOL_22 + EscapeHatchTemplateConstant.ANN_QUOTE);
      return name
          + EscapeHatchTemplateConstant.ANN_ATTR_EQ
          + EscapeHatchTemplateConstant.ANN_QUOTE
          + escaped
          + EscapeHatchTemplateConstant.ANN_QUOTE;
    }
    if (value instanceof Long longVal) {
      return name
          + EscapeHatchTemplateConstant.ANN_ATTR_EQ
          + longVal
          + io.github.natswarchuan.common.constant.EscapeHatchConstant.LITERAL_SUFFIX_LONG;
    }
    if (value instanceof Float floatVal) {
      if (!Float.isFinite(floatVal)) {
        return null;
      }
      return name
          + EscapeHatchTemplateConstant.ANN_ATTR_EQ
          + floatVal
          + io.github.natswarchuan.common.constant.EscapeHatchConstant.LITERAL_SUFFIX_FLOAT;
    }
    if (value instanceof Double doubleVal) {
      if (!Double.isFinite(doubleVal)) {
        return null;
      }
      return name
          + EscapeHatchTemplateConstant.ANN_ATTR_EQ
          + doubleVal
          + io.github.natswarchuan.common.constant.EscapeHatchConstant.LITERAL_SUFFIX_DOUBLE;
    }
    if (value instanceof Number) {
      return name + EscapeHatchTemplateConstant.ANN_ATTR_EQ + value;
    }
    if (value instanceof Boolean) {
      return name + EscapeHatchTemplateConstant.ANN_ATTR_EQ + value;
    }
    return null;
  }

  /** Appends one DTO field marked {@code READ_ONLY} or preserving Jakarta validation metadata. */
  public static void appendSingleDtoField(
      final StringBuilder sb, final Field field, final Set<String> protectedFields) {
    if (protectedFields.contains(field.getName())) {
      sb.append(EscapeHatchTemplateConstant.ANNOTATION_READ_ONLY_FIELD);
    } else {
      appendJakartaValidationAnnotations(sb, field);
    }
    final String typeName = ControllerEjectionDtoUtil.resolveFieldTypeName(field);
    sb.append(
        String.format(
            EscapeHatchTemplateConstant.TEMPLATE_DTO_FIELD, typeName, field.getName()));
  }
}
