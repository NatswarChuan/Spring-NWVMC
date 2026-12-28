package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure Java RFC-4180 CSV parser supporting quoted multi-line records (CRLF/LF/CR), snake/camel
 * header normalization, and unclosed-quote rejection.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-14
 */
public final class CsvParsingAndCoercionUtil {

  private CsvParsingAndCoercionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Splits raw CSV content into RFC-4180 logical records preserving embedded quoted newlines. */
  public static List<String> parseCsvLines(final String csvContent) {
    final List<String> records = new ArrayList<>();
    if (Objects.isNull(csvContent)) {
      return records;
    }
    final StringBuilder current = new StringBuilder();
    boolean inQuotes = false;
    for (int i = CommonConstant.ZERO; i < csvContent.length(); i = i + CommonConstant.ONE) {
      final char ch = csvContent.charAt(i);
      if (ch == '"') {
        final int updated =
            processQuoteCharacter(
                TextAndScannerContextDto.builder()
                    .text(csvContent).index(i).cellBuilder(current).inQuotes(inQuotes).build());
        inQuotes = resolveNewQuoteState(inQuotes, updated, i);
        if (updated == i) {
          current.append(ch);
        } else {
          current.append('"');
        }
        i = updated;
        continue;
      }
      if (isUnquotedLineBreak(ch, inQuotes)) {
        flushRecordIfNonBlank(current, records);
        i = skipOptionalLfAfterCr(csvContent, i, ch);
        continue;
      }
      current.append(ch);
    }
    if (inQuotes) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, EnterpriseOperationConstant.CSV_QUOTE);
    }
    flushRecordIfNonBlank(current, records);
    return records;
  }

  /** Returns {@code true} when {@code ch} terminates an unquoted CSV record. */
  public static boolean isUnquotedLineBreak(final char ch, final boolean inQuotes) {
    if (inQuotes) {
      return false;
    }
    if (ch == '\n') {
      return true;
    }
    return ch == '\r';
  }

  /** Advances past LF immediately following CR in CRLF records. */
  public static int skipOptionalLfAfterCr(final String text, final int index, final char ch) {
    if (ch != '\r') {
      return index;
    }
    final int next = index + CommonConstant.ONE;
    if (next < text.length()) {
      if (text.charAt(next) == '\n') {
        return next;
      }
    }
    return index;
  }

  /** Appends accumulated record when non-blank and resets the buffer. */
  public static void flushRecordIfNonBlank(final StringBuilder current, final List<String> records) {
    final String candidate = current.toString().trim();
    current.setLength(CommonConstant.ZERO);
    if (!candidate.isEmpty()) {
      records.add(candidate);
    }
  }

  /** Parses one RFC-4180 record into tokens without double-stripping quotes via {@code unescapeCell}. */
  public static List<String> parseCsvRowTokens(final String line) {
    final List<String> tokens = new ArrayList<>();
    if (Objects.isNull(line)) {
      return tokens;
    }
    final StringBuilder cellBuilder = new StringBuilder();
    boolean inQuotes = false;
    for (int i = CommonConstant.ZERO; i < line.length(); i = i + CommonConstant.ONE) {
      final char ch = line.charAt(i);
      if (ch == '"') {
        final int updatedIndex =
            processQuoteCharacter(
                TextAndScannerContextDto.builder()
                    .text(line).index(i).cellBuilder(cellBuilder).inQuotes(inQuotes).build());
        inQuotes = resolveNewQuoteState(inQuotes, updatedIndex, i);
        i = updatedIndex;
        continue;
      }
      if (shouldSplitAtComma(ch, inQuotes)) {
        tokens.add(cellBuilder.toString().trim());
        cellBuilder.setLength(CommonConstant.ZERO);
        continue;
      }
      cellBuilder.append(ch);
    }
    if (inQuotes) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, EnterpriseOperationConstant.CSV_QUOTE);
    }
    tokens.add(cellBuilder.toString().trim());
    return tokens;
  }

  /** Determines whether character is an unquoted cell delimiter. */
  public static boolean shouldSplitAtComma(final char ch, final boolean inQuotes) {
    if (ch != ',') {
      return false;
    }
    return !inQuotes;
  }

  /** Checks whether next character is an escaped quote per RFC-4180. */
  public static boolean isEscapedQuote(final String line, final int currentIndex) {
    final int nextIdx = currentIndex + CommonConstant.ONE;
    if (nextIdx >= line.length()) {
      return false;
    }
    return line.charAt(nextIdx) == '"';
  }

  /** Processes quote character and appends escaped quote when inside quotes. */
  public static int processQuoteCharacter(final TextAndScannerContextDto ctx) {
    if (!ctx.isInQuotes()) {
      return ctx.getIndex();
    }
    if (isEscapedQuote(ctx.getText(), ctx.getIndex())) {
      ctx.getCellBuilder().append('"');
      return ctx.getIndex() + CommonConstant.ONE;
    }
    return ctx.getIndex();
  }

  /** Resolves new inQuotes state after quote processing. */
  public static boolean resolveNewQuoteState(
      final boolean currentInQuotes, final int updatedIndex, final int originalIndex) {
    if (updatedIndex > originalIndex) {
      return currentInQuotes;
    }
    return !currentInQuotes;
  }

  /** Strips outer quotes and unescapes internal double quotes (legacy helper). */
  public static String unescapeCell(final String rawToken) {
    if (Objects.isNull(rawToken)) {
      return CommonConstant.EMPTY_STRING;
    }
    String result = rawToken.trim();
    if (result.startsWith(EnterpriseOperationConstant.CSV_QUOTE)) {
      result = result.substring(CommonConstant.ONE);
    }
    if (result.endsWith(EnterpriseOperationConstant.CSV_QUOTE)) {
      result = result.substring(CommonConstant.ZERO, result.length() - CommonConstant.ONE);
    }
    return result
        .replace(EnterpriseOperationConstant.CSV_ESCAPED_QUOTE, EnterpriseOperationConstant.CSV_QUOTE)
        .trim();
  }

  /** Normalizes header name by stripping BOM characters and quotes. */
  public static String normalizeHeaderName(final String rawHeader) {
    if (Objects.isNull(rawHeader)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawHeader
        .replace(CommonConstant.STR_U_FEFF, CommonConstant.EMPTY_STRING)
        .replace(EnterpriseOperationConstant.CSV_QUOTE, CommonConstant.EMPTY_STRING)
        .trim();
  }

  /** Converts snake_case text to camelCase. */
  public static String toCamelCaseFromSnakeCase(final String snakeCase) {
    if (Objects.isNull(snakeCase)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String[] parts = snakeCase.split(EnterpriseOperationConstant.UNDERSCORE_SEPARATOR);
    if (parts.length <= CommonConstant.ONE) {
      return snakeCase;
    }
    final StringBuilder sb = new StringBuilder(parts[CommonConstant.ZERO].toLowerCase(Locale.ROOT));
    for (int i = CommonConstant.ONE; i < parts.length; i = i + CommonConstant.ONE) {
      appendCapitalizedWord(sb, parts[i]);
    }
    return sb.toString();
  }

  /** Appends a single capitalized word segment when non-empty. */
  public static void appendCapitalizedWord(final StringBuilder sb, final String segment) {
    if (Objects.isNull(segment)) {
      return;
    }
    if (segment.isEmpty()) {
      return;
    }
    sb.append(Character.toUpperCase(segment.charAt(CommonConstant.ZERO)));
    if (segment.length() > CommonConstant.ONE) {
      sb.append(segment.substring(CommonConstant.ONE).toLowerCase(Locale.ROOT));
    }
  }

  /** Converts a CSV string cell into the target attribute Java type. */
  public static Object convertValueToFieldType(
      final String cellValue, final Class<?> targetType) {
    return CsvCellTypeCoercionUtil.convertValueToFieldType(cellValue, targetType);
  }
}
