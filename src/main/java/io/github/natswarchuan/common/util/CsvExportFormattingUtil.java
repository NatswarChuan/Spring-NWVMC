package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless RFC-4180 CSV field introspection and cell serialization utility.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class CsvExportFormattingUtil {

  private CsvExportFormattingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Collects exportable scalar fields from the target entity class.
   *
   * @param entityClass entity class
   * @return list of exportable {@link Field} instances
   */
  public static List<Field> collectExportableFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    for (final Field field : entityClass.getDeclaredFields()) {
      if (isExportableScalarField(field)) {
        fields.add(field);
      }
    }
    return fields;
  }

  /**
   * Checks whether a field represents an exportable scalar attribute (non-static and non-collection).
   *
   * @param field field to inspect
   * @return {@code true} if exportable
   */
  public static boolean isExportableScalarField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.isAnnotationPresent(OneToMany.class)) {
      return false;
    }
    return !field.isAnnotationPresent(ManyToMany.class);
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
   * trigger character (either directly or after leading horizontal whitespace).
   *
   * @param rawValue unescaped raw cell value
   * @return formula-safe cell text
   */
  public static String neutralizeFormulaInjection(final String rawValue) {
    if (rawValue.isEmpty()) {
      return rawValue;
    }
    if (isFormulaTriggerChar(rawValue.charAt(CommonConstant.ZERO))) {
      return EnterpriseOperationConstant.CSV_FORMULA_PREFIX + rawValue;
    }
    final String trimmed = rawValue.trim();
    if (trimmed.isEmpty()) {
      return rawValue;
    }
    if (isFormulaTriggerChar(trimmed.charAt(CommonConstant.ZERO))) {
      return EnterpriseOperationConstant.CSV_FORMULA_PREFIX + rawValue;
    }
    return rawValue;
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

