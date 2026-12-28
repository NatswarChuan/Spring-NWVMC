package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure Java RFC-4180 CSV parser, snake/camel header normalizer, and scalar cell coercion utility.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class CsvParsingAndCoercionUtil {

  private CsvParsingAndCoercionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Splits raw CSV content into trimmed non-empty lines.
   *
   * @param csvContent raw CSV text
   * @return list of non-empty lines
   */
  public static List<String> parseCsvLines(final String csvContent) {
    final List<String> lines = new ArrayList<>();
    if (Objects.isNull(csvContent)) {
      return lines;
    }
    final String[] rawSplits = csvContent.split(EnterpriseOperationConstant.CSV_NEWLINE);
    for (final String line : rawSplits) {
      final String trimmed =
          line.replace(CommonConstant.STR_R, CommonConstant.EMPTY_STRING).trim();
      if (!trimmed.isEmpty()) {
        lines.add(trimmed);
      }
    }
    return lines;
  }

  /**
   * Parses a single CSV line into cell tokens adhering to RFC-4180 quote escaping rules.
   *
   * @param line CSV line text
   * @return list of unescaped cell values
   */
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
        final TextAndScannerContextDto quoteCtx =
            TextAndScannerContextDto.builder()
                .text(line)
                .index(i)
                .cellBuilder(cellBuilder)
                .inQuotes(inQuotes)
                .build();
        final int updatedIndex = processQuoteCharacter(quoteCtx);
        inQuotes = resolveNewQuoteState(inQuotes, updatedIndex, i);
        i = updatedIndex;
        continue;
      }
      if (shouldSplitAtComma(ch, inQuotes)) {
        tokens.add(unescapeCell(cellBuilder.toString()));
        cellBuilder.setLength(CommonConstant.ZERO);
        continue;
      }
      cellBuilder.append(ch);
    }
    tokens.add(unescapeCell(cellBuilder.toString()));
    return tokens;
  }

  /**
   * Determines whether character is an unquoted cell delimiter.
   *
   * @param ch character
   * @param inQuotes current quote state
   * @return {@code true} if delimiter
   */
  public static boolean shouldSplitAtComma(final char ch, final boolean inQuotes) {
    if (ch != ',') {
      return false;
    }
    return !inQuotes;
  }

  /**
   * Checks whether next character is an escaped quote per RFC-4180.
   *
   * @param line raw line
   * @param currentIndex current index
   * @return {@code true} if escaped quote follows
   */
  public static boolean isEscapedQuote(final String line, final int currentIndex) {
    final int nextIdx = currentIndex + CommonConstant.ONE;
    if (nextIdx >= line.length()) {
      return false;
    }
    return line.charAt(nextIdx) == '"';
  }

  /**
   * Processes quote character and appends escaped quote when inside quotes.
   *
   * @param ctx quote scanning context carrying line text, index, cell buffer, and quote flag
   * @return updated loop index
   */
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

  /**
   * Resolves new inQuotes state after quote processing.
   *
   * @param currentInQuotes current state
   * @param updatedIndex new index
   * @param originalIndex starting index
   * @return updated inQuotes flag
   */
  public static boolean resolveNewQuoteState(
      final boolean currentInQuotes, final int updatedIndex, final int originalIndex) {
    if (updatedIndex > originalIndex) {
      return currentInQuotes;
    }
    return !currentInQuotes;
  }

  /**
   * Strips outer quotes and unescapes internal double quotes.
   *
   * @param rawToken raw cell text
   * @return unescaped cell value
   */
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

  /**
   * Normalizes header name by stripping BOM characters and quotes.
   *
   * @param rawHeader raw column header
   * @return cleaned header name
   */
  public static String normalizeHeaderName(final String rawHeader) {
    if (Objects.isNull(rawHeader)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawHeader
        .replace(CommonConstant.STR_U_FEFF, CommonConstant.EMPTY_STRING)
        .replace(EnterpriseOperationConstant.CSV_QUOTE, CommonConstant.EMPTY_STRING)
        .trim();
  }

  /**
   * Converts snake_case text to camelCase.
   *
   * @param snakeCase snake_case input string
   * @return camelCase identifier string
   */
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

  /**
   * Appends a single capitalized word segment when non-empty.
   *
   * @param sb accumulator buffer
   * @param segment word segment
   */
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

  /**
   * Converts a CSV string cell into the target attribute Java type.
   *
   * @param cellValue raw cell value
   * @param targetType destination Java class
   * @return coerced typed value or {@code null}
   */
  public static Object convertValueToFieldType(
      final String cellValue, final Class<?> targetType) {
    return CsvCellTypeCoercionUtil.convertValueToFieldType(cellValue, targetType);
  }
}
