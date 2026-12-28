package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless RFC-4180 CSV field introspection and cell serialization utility.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-15
 */
public final class CsvExportFormattingUtil {

  private CsvExportFormattingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Collects exportable scalar fields across the full class hierarchy of the target entity.
   *
   * @param entityClass entity class
   * @return list of exportable {@link Field} instances
   */
  public static List<Field> collectExportableFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (isExportableScalarField(field)) {
        fields.add(field);
      }
    }
    return fields;
  }

  /**
   * Checks whether a field represents an exportable scalar attribute (non-static, non-synthetic,
   * non-id duplicate, and non-association).
   *
   * @param field field to inspect
   * @return {@code true} if exportable
   */
  public static boolean isExportableScalarField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.isSynthetic()) {
      return false;
    }
    if (Objects.equals(field.getName(), CommonConstant.FIELD_ID)) {
      return false;
    }
    if (isAssociationField(field)) {
      return false;
    }
    return true;
  }

  /** Returns {@code true} when {@code field} declares a JPA singular or collection association. */
  public static boolean isAssociationField(final Field field) {
    if (field.isAnnotationPresent(OneToMany.class)) {
      return true;
    }
    if (field.isAnnotationPresent(ManyToMany.class)) {
      return true;
    }
    if (field.isAnnotationPresent(ManyToOne.class)) {
      return true;
    }
    if (field.isAnnotationPresent(OneToOne.class)) {
      return true;
    }
    return field.isAnnotationPresent(ElementCollection.class);
  }

  /**
   * Appends the CSV column header row to the string buffer.
   *
   * @param csvBuilder CSV string buffer
   * @param fields list of fields to export
   */
  public static void appendCsvHeaderRow(
      final StringBuilder csvBuilder, final List<Field> fields) {
    csvBuilder.append(CommonConstant.FIELD_ID);
    for (final Field field : fields) {
      csvBuilder.append(CommonConstant.COMMA_SEPARATOR).append(field.getName());
    }
    csvBuilder.append(EnterpriseOperationConstant.CSV_NEWLINE);
  }

  /**
   * Appends pre-extracted ID and cell strings as an escaped CSV data row.
   *
   * @param csvBuilder CSV string buffer
   * @param idString entity identifier string
   * @param cellValues extracted attribute string values
   */
  public static void appendFormattedCsvRow(
      final StringBuilder csvBuilder, final String idString, final List<String> cellValues) {
    csvBuilder.append(escapeCsvCell(idString));
    for (final String cellVal : cellValues) {
      csvBuilder.append(CommonConstant.COMMA_SEPARATOR).append(escapeCsvCell(cellVal));
    }
    csvBuilder.append(EnterpriseOperationConstant.CSV_NEWLINE);
  }

  /**
   * Escapes special characters and neutralizes spreadsheet formula injection in a CSV cell value
   * according to RFC-4180 and OWASP CSV injection hardening.
   *
   * @param rawValue unescaped raw string value
   * @return escaped and quoted CSV cell value
   */
  public static String escapeCsvCell(final String rawValue) {
    if (Objects.isNull(rawValue)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String neutralized = neutralizeFormulaInjection(rawValue);
    final String escaped =
        neutralized.replace(
            EnterpriseOperationConstant.CSV_QUOTE, EnterpriseOperationConstant.CSV_ESCAPED_QUOTE);
    return EnterpriseOperationConstant.CSV_QUOTE + escaped + EnterpriseOperationConstant.CSV_QUOTE;
  }

  /**
   * Prepends a single-quote neutralizer when a raw CSV cell starts with a spreadsheet formula
   * trigger character (directly, after a UTF-8 BOM, or after ASCII/Unicode whitespace).
   *
   * @param rawValue unescaped raw cell value
   * @return formula-safe cell text
   */
  public static String neutralizeFormulaInjection(final String rawValue) {
    if (rawValue.isEmpty()) {
      return rawValue;
    }
    final int firstIdx = findFirstSignificantCharIndex(rawValue);
    if (firstIdx >= rawValue.length()) {
      return rawValue;
    }
    if (isFormulaTriggerChar(rawValue.charAt(firstIdx))) {
      return EnterpriseOperationConstant.CSV_FORMULA_PREFIX + rawValue;
    }
    return rawValue;
  }

  /** Finds first character index ignoring UTF-8 BOM ({@code \uFEFF}) and Unicode whitespace. */
  public static int findFirstSignificantCharIndex(final String rawValue) {
    int index = CommonConstant.ZERO;
    while (index < rawValue.length()) {
      final char current = rawValue.charAt(index);
      if (isIgnorableLeadingCsvChar(current)) {
        index = index + CommonConstant.ONE;
        continue;
      }
      return index;
    }
    return index;
  }

  /** Returns {@code true} for leading BOM or Unicode/ASCII whitespace characters. */
  public static boolean isIgnorableLeadingCsvChar(final char candidate) {
    if (candidate == '\uFEFF') {
      return true;
    }
    if (Character.isWhitespace(candidate)) {
      return true;
    }
    return Character.isSpaceChar(candidate);
  }

  /**
   * Checks whether a leading character is in {@link
   * EnterpriseOperationConstant#CSV_FORMULA_TRIGGER_CHARS}.
   *
   * @param candidate leading character
   * @return {@code true} if potentially evaluated as a spreadsheet formula
   */
  public static boolean isFormulaTriggerChar(final char candidate) {
    return EnterpriseOperationConstant.CSV_FORMULA_TRIGGER_CHARS.indexOf(candidate)
        >= CommonConstant.ZERO;
  }
}

