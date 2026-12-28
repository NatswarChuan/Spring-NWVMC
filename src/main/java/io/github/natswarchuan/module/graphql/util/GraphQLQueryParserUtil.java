package io.github.natswarchuan.module.graphql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLParsedOperationDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java balanced GraphQL document parser supporting nested selection sets, field aliases,
 * single-pass {@code $variable} substitution, operation caps, and typed argument extraction.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class GraphQLQueryParserUtil {

  private GraphQLQueryParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Performs single-pass {@code $variable} replacement so substituted values containing {@code $var}
   * markers are never re-expanded, enforcing a {@code 64 KiB} expanded query cap.
   */
  public static String substituteVariablesSinglePass(
      final String unwrappedQuery, final Map<String, ?> variables) {
    if (Objects.isNull(variables)) {
      return unwrappedQuery;
    }
    if (variables.isEmpty()) {
      return unwrappedQuery;
    }
    final Matcher matcher = GraphQLConstant.VARIABLE_TOKEN_PATTERN.matcher(unwrappedQuery);
    final StringBuilder output = new StringBuilder(unwrappedQuery.length());
    while (matcher.find()) {
      final String key = matcher.group(CommonConstant.ONE);
      if (variables.containsKey(key)) {
        final String replacement =
            GraphQLQueryIntrospectionUtil.formatVariableLiteral(variables.get(key));
        matcher.appendReplacement(output, Matcher.quoteReplacement(replacement));
      } else {
        matcher.appendReplacement(output, Matcher.quoteReplacement(matcher.group()));
      }
      assertExpandedQuerySizeWithinCap(output.length());
    }
    matcher.appendTail(output);
    assertExpandedQuerySizeWithinCap(output.length());
    return output.toString();
  }

  /** Rejects expanded GraphQL documents exceeding {@code 64 KiB} to block expansion bombs. */
  public static void assertExpandedQuerySizeWithinCap(final int currentLength) {
    if (currentLength > io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_GRAPHQL_EXPANDED_QUERY_BYTES) {
      throw new InvalidParameterException(
          GraphQLConstant.KEYWORD_QUERY, GraphQLConstant.MSG_TOO_MANY_OPERATIONS);
    }
  }

  /** Parses top-level GraphQL operations with balanced braces/parens and operation count cap. */
  public static List<GraphQLParsedOperationDto> parseOperations(
      final String queryText, final int maxOperations) {
    final List<GraphQLParsedOperationDto> ops = new ArrayList<>();
    if (Objects.isNull(queryText)) {
      return ops;
    }
    int idx = CommonConstant.ZERO;
    final int len = queryText.length();
    while (idx < len) {
      idx = skipWhitespaceAndCommas(queryText, idx);
      if (idx >= len) {
        break;
      }
      final int headerStart = idx;
      idx = advancePastIdentifierAndAlias(queryText, idx);
      final String rawHeader = queryText.substring(headerStart, idx).trim();
      if (rawHeader.isEmpty()) {
        idx = idx + CommonConstant.ONE;
        continue;
      }
      idx = skipWhitespaceAndCommas(queryText, idx);
      final int argsEnd = findOptionalBlockEnd(queryText, idx, GraphQLConstant.CHAR_OPEN_PAREN);
      final String argsText = extractTrimmedBlock(queryText, idx, argsEnd);
      if (argsEnd > idx) {
        idx = skipWhitespaceAndCommas(queryText, argsEnd + CommonConstant.ONE);
      }
      final int fieldsEnd = findOptionalBlockEnd(queryText, idx, GraphQLConstant.CHAR_OPEN_BRACE);
      final String fieldsText = extractTrimmedBlock(queryText, idx, fieldsEnd);
      if (fieldsEnd > idx) {
        idx = fieldsEnd + CommonConstant.ONE;
      }
      ops.add(buildParsedOperation(rawHeader, argsText, fieldsText));
      if (ops.size() > maxOperations) {
        throw new InvalidParameterException(
            GraphQLConstant.KEYWORD_QUERY, GraphQLConstant.MSG_TOO_MANY_OPERATIONS);
      }
    }
    return ops;
  }

  /** Returns the matching closing delimiter index for an optional block, or {@code idx}. */
  public static int findOptionalBlockEnd(
      final String queryText, final int idx, final char openChar) {
    if (!hasCharAt(queryText, idx, openChar)) {
      return idx;
    }
    return findBalancedClose(queryText, idx, openChar);
  }

  /** Extracts trimmed content inside {@code (openIdx, closeIdx)} or empty string when absent. */
  public static String extractTrimmedBlock(
      final String queryText, final int openIdx, final int closeIdx) {
    if (closeIdx <= openIdx) {
      return CommonConstant.EMPTY_STRING;
    }
    return queryText.substring(openIdx + CommonConstant.ONE, closeIdx).trim();
  }

  /** Constructs a parsed operation DTO splitting optional {@code alias: field} headers. */
  public static GraphQLParsedOperationDto buildParsedOperation(
      final String rawHeader, final String argsText, final String fieldsText) {
    final Matcher aliasMatcher = GraphQLConstant.ALIAS_PREFIX_PATTERN.matcher(rawHeader);
    if (aliasMatcher.matches()) {
      return GraphQLParsedOperationDto.builder()
          .alias(aliasMatcher.group(CommonConstant.ONE))
          .operationName(aliasMatcher.group(CommonConstant.TWO))
          .argsString(argsText)
          .fieldsString(fieldsText)
          .build();
    }
    return GraphQLParsedOperationDto.builder()
        .operationName(rawHeader)
        .argsString(argsText)
        .fieldsString(fieldsText)
        .build();
  }

  /** Finds the matching closing delimiter respecting quoted strings and escaped quotes. */
  public static int findBalancedClose(
      final String text, final int openIndex, final char openChar) {
    char closeChar = GraphQLConstant.CHAR_CLOSE_BRACE;
    if (openChar == GraphQLConstant.CHAR_OPEN_PAREN) {
      closeChar = GraphQLConstant.CHAR_CLOSE_PAREN;
    }
    int depth = CommonConstant.ZERO;
    boolean inQuotes = false;
    for (int i = openIndex; i < text.length(); i++) {
      final char ch = text.charAt(i);
      if (ch == '"') {
        inQuotes = GraphQLQueryGuardUtil.toggleQuoteIfUnescaped(text, i, inQuotes);
        continue;
      }
      if (inQuotes) {
        continue;
      }
      if (ch == openChar) {
        depth = depth + CommonConstant.ONE;
      }
      if (ch != closeChar) {
        continue;
      }
      depth = depth - CommonConstant.ONE;
      if (depth == CommonConstant.ZERO) {
        return i;
      }
    }
    throw new InvalidParameterException(
        GraphQLConstant.KEYWORD_QUERY, GraphQLConstant.MSG_ERR_EMPTY_QUERY);
  }

  /** Advances cursor past whitespace, GraphQL insignificant commas, and {@code #} comment lines. */
  public static int skipWhitespaceAndCommas(final String text, final int start) {
    int idx = start;
    while (idx < text.length()) {
      final char ch = text.charAt(idx);
      if (ch == io.github.natswarchuan.common.constant.BatchCopyConstant.CHAR_HASH) {
        idx = skipCommentLine(text, idx);
        continue;
      }
      if (Character.isWhitespace(ch)) {
        idx = idx + CommonConstant.ONE;
        continue;
      }
      if (ch == ',') {
        idx = idx + CommonConstant.ONE;
        continue;
      }
      break;
    }
    return idx;
  }

  /** Advances cursor to the end of a {@code # ...} GraphQL line comment. */
  public static int skipCommentLine(final String text, final int hashIndex) {
    int idx = hashIndex;
    while (idx < text.length()) {
      final char ch = text.charAt(idx);
      idx = idx + CommonConstant.ONE;
      if (ch == CommonConstant.CHAR_LF) {
        break;
      }
      if (ch == CommonConstant.CHAR_CR) {
        break;
      }
    }
    return idx;
  }

  /** Advances past identifier characters, whitespace, and optional {@code alias:} colon. */
  public static int advancePastIdentifierAndAlias(final String text, final int start) {
    int idx = start;
    while (idx < text.length()) {
      final char ch = text.charAt(idx);
      if (ch == GraphQLConstant.CHAR_OPEN_PAREN) {
        break;
      }
      if (ch == GraphQLConstant.CHAR_OPEN_BRACE) {
        break;
      }
      if (!Character.isWhitespace(ch)) {
        idx = idx + CommonConstant.ONE;
        continue;
      }
      final int next = skipWhitespaceAndCommas(text, idx);
      if (hasCharAt(text, next, GraphQLConstant.CHAR_COLON)) {
        idx = skipWhitespaceAndCommas(text, next + CommonConstant.ONE);
        continue;
      }
      break;
    }
    return idx;
  }

  /** Returns {@code true} when {@code index} is within bounds and matches {@code expected}. */
  public static boolean hasCharAt(final String text, final int index, final char expected) {
    if (index < CommonConstant.ZERO) {
      return false;
    }
    if (index >= text.length()) {
      return false;
    }
    return text.charAt(index) == expected;
  }

  /** Extracts an integer argument value, rejecting overflowing values with HTTP 400. */
  public static int extractIntArg(
      final String argsString, final String argName, final int fallback) {
    if (Objects.isNull(argsString)) {
      return fallback;
    }
    final Pattern pattern =
        Pattern.compile("\\b" + Pattern.quote(argName) + "\\s*:\\s*(-?\\d+)");
    final Matcher matcher = pattern.matcher(argsString);
    if (!matcher.find()) {
      return fallback;
    }
    try {
      return Integer.parseInt(matcher.group(CommonConstant.ONE));
    } catch (final NumberFormatException ex) {
      throw new InvalidParameterException(argName, matcher.group(CommonConstant.ONE));
    }
  }

  /** Extracts a quoted string argument value from a GraphQL argument list or returns {@code null}. */
  public static String extractStringArg(final String argsString, final String argName) {
    if (Objects.isNull(argsString)) {
      return null;
    }
    final Pattern pattern =
        Pattern.compile("\\b" + Pattern.quote(argName) + "\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    final Matcher matcher = pattern.matcher(argsString);
    if (!matcher.find()) {
      return null;
    }
    return matcher.group(CommonConstant.ONE).replace("\\\"", "\"");
  }
}
