package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Single-pass SQL lexer and guardrail utility scanning string literals ({@code '...'}, {@code
 * "..."}, {@code $$...$$}) before comments ({@code --}, block comments), blocking interior
 * semicolons, and enforcing read-only SQL verb allowlists.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-08
 */
public final class CustomSqlParameterParserUtil {

  private CustomSqlParameterParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Checks whether {@code sql} contains an unquoted exact named parameter ({@code :paramName}). */
  public static boolean containsNamedParameter(final String sql, final String paramName) {
    if (Objects.isNull(sql)) {
      return false;
    }
    if (Objects.isNull(paramName)) {
      return false;
    }
    if (paramName.isBlank()) {
      return false;
    }
    final String strippedSql = stripSqlCommentsAndLiterals(sql);
    final String tokenRegex =
        CustomSqlConstant.REGEX_NAMED_PARAM_PREFIX
            + Pattern.quote(paramName)
            + CustomSqlConstant.REGEX_NAMED_PARAM_SUFFIX;
    return Pattern.compile(tokenRegex).matcher(strippedSql).find();
  }

  /** Removes single-quoted SQL string literal contents safely via the single-pass lexer. */
  public static String stripSingleQuotedLiterals(final String sql) {
    return stripSqlCommentsAndLiterals(sql);
  }

  /** Single-pass lexer blanking literals ({@code '...'}, {@code "..."}, {@code $$...$$}) and comments. */
  public static String stripSqlCommentsAndLiterals(final String sql) {
    if (Objects.isNull(sql)) {
      return CommonConstant.EMPTY_STRING;
    }
    final StringBuilder out = new StringBuilder(sql.length());
    int idx = CommonConstant.ZERO;
    while (idx < sql.length()) {
      idx = advanceLexerStep(sql, idx, out);
    }
    return out.toString();
  }

  /** Advances the single-pass SQL lexer one token/character from {@code idx}. */
  public static int advanceLexerStep(final String sql, final int idx, final StringBuilder out) {
    final char ch = sql.charAt(idx);
    if (ch == CustomSqlConstant.CHAR_SINGLE_QUOTE) {
      out.append(CustomSqlConstant.SPACE_REPLACEMENT);
      return skipQuotedLiteral(sql, idx + CommonConstant.ONE, CustomSqlConstant.CHAR_SINGLE_QUOTE);
    }
    if (ch == CustomSqlConstant.CHAR_DOUBLE_QUOTE) {
      out.append(CustomSqlConstant.SPACE_REPLACEMENT);
      return skipQuotedLiteral(sql, idx + CommonConstant.ONE, CustomSqlConstant.CHAR_DOUBLE_QUOTE);
    }
    if (isDollarQuoteStart(sql, idx)) {
      out.append(CustomSqlConstant.SPACE_REPLACEMENT);
      return skipDollarQuotedLiteral(sql, idx + CommonConstant.TWO);
    }
    if (isLineCommentStart(sql, idx)) {
      out.append(CustomSqlConstant.SPACE_REPLACEMENT);
      return skipLineComment(sql, idx + CommonConstant.TWO);
    }
    if (isBlockCommentStart(sql, idx)) {
      out.append(CustomSqlConstant.SPACE_REPLACEMENT);
      return skipBlockComment(sql, idx + CommonConstant.TWO);
    }
    out.append(ch);
    return idx + CommonConstant.ONE;
  }

  /** Returns {@code true} when {@code $$} starts at {@code idx}. */
  public static boolean isDollarQuoteStart(final String sql, final int idx) {
    if (idx + CommonConstant.ONE >= sql.length()) {
      return false;
    }
    if (sql.charAt(idx) != CustomSqlConstant.CHAR_DOLLAR) {
      return false;
    }
    return sql.charAt(idx + CommonConstant.ONE) == CustomSqlConstant.CHAR_DOLLAR;
  }

  /** Returns {@code true} when {@code --} starts at {@code idx}. */
  public static boolean isLineCommentStart(final String sql, final int idx) {
    if (idx + CommonConstant.ONE >= sql.length()) {
      return false;
    }
    if (sql.charAt(idx) != CustomSqlConstant.CHAR_HYPHEN) {
      return false;
    }
    return sql.charAt(idx + CommonConstant.ONE) == CustomSqlConstant.CHAR_HYPHEN;
  }

  /** Returns {@code true} when a block comment opens at {@code idx}. */
  public static boolean isBlockCommentStart(final String sql, final int idx) {
    if (idx + CommonConstant.ONE >= sql.length()) {
      return false;
    }
    if (sql.charAt(idx) != CustomSqlConstant.CHAR_SLASH) {
      return false;
    }
    return sql.charAt(idx + CommonConstant.ONE) == CustomSqlConstant.CHAR_STAR;
  }

  /** Skips a single- or double-quoted literal honoring doubled escape delimiters. */
  public static int skipQuotedLiteral(final String sql, final int start, final char quote) {
    int idx = start;
    while (idx < sql.length()) {
      if (sql.charAt(idx) != quote) {
        idx = idx + CommonConstant.ONE;
        continue;
      }
      if (hasDoubledQuote(sql, idx, quote)) {
        idx = idx + CommonConstant.TWO;
        continue;
      }
      return idx + CommonConstant.ONE;
    }
    return sql.length();
  }

  /** Returns {@code true} when the delimiter at {@code idx} is escaped by doubling. */
  public static boolean hasDoubledQuote(final String sql, final int idx, final char quote) {
    if (idx + CommonConstant.ONE >= sql.length()) {
      return false;
    }
    return sql.charAt(idx + CommonConstant.ONE) == quote;
  }

  /** Skips a PostgreSQL {@code $$...$$} dollar-quoted literal. */
  public static int skipDollarQuotedLiteral(final String sql, final int start) {
    int idx = start;
    while (idx < sql.length()) {
      if (isDollarQuoteStart(sql, idx)) {
        return idx + CommonConstant.TWO;
      }
      idx = idx + CommonConstant.ONE;
    }
    return sql.length();
  }

  /** Skips characters until newline or EOF for a {@code --} line comment. */
  public static int skipLineComment(final String sql, final int start) {
    int idx = start;
    while (idx < sql.length()) {
      final char ch = sql.charAt(idx);
      if (ch == '\n') {
        return idx + CommonConstant.ONE;
      }
      if (ch == '\r') {
        return idx + CommonConstant.ONE;
      }
      idx = idx + CommonConstant.ONE;
    }
    return sql.length();
  }

  /** Skips characters until closing block comment delimiter or EOF. */
  public static int skipBlockComment(final String sql, final int start) {
    int idx = start;
    while (idx + CommonConstant.ONE < sql.length()) {
      if (isBlockCommentEnd(sql, idx)) {
        return idx + CommonConstant.TWO;
      }
      idx = idx + CommonConstant.ONE;
    }
    return sql.length();
  }

  /** Returns {@code true} when closing block comment delimiter starts at {@code idx}. */
  public static boolean isBlockCommentEnd(final String sql, final int idx) {
    if (sql.charAt(idx) != CustomSqlConstant.CHAR_STAR) {
      return false;
    }
    return sql.charAt(idx + CommonConstant.ONE) == CustomSqlConstant.CHAR_SLASH;
  }

  /** Trims one harmless trailing semicolon and rejects interior multi-statement semicolons. */
  public static String stripSingleTrailingSemicolonAndRejectStacked(final String sql) {
    if (Objects.isNull(sql)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String stripped = stripSqlCommentsAndLiterals(sql).trim();
    if (stripped.isEmpty()) {
      return stripped;
    }
    final String withoutTrailing = removeSingleTrailingSemicolon(stripped);
    if (withoutTrailing.indexOf(CustomSqlConstant.CHAR_SEMICOLON) >= CommonConstant.ZERO) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MULTI_STATEMENT_SQL_FORBIDDEN);
    }
    return withoutTrailing;
  }

  /** Strips at most one trailing semicolon from sanitized SQL text. */
  public static String removeSingleTrailingSemicolon(final String sanitizedSql) {
    if (sanitizedSql.charAt(sanitizedSql.length() - CommonConstant.ONE)
        != CustomSqlConstant.CHAR_SEMICOLON) {
      return sanitizedSql;
    }
    return sanitizedSql.substring(CommonConstant.ZERO, sanitizedSql.length() - CommonConstant.ONE);
  }

  /** Rejects multi-statement SQL and mutating/procedural verbs on read-only {@code @CustomQuery}. */
  public static void assertReadOnlySql(final String sql) {
    final String sanitized = stripSingleTrailingSemicolonAndRejectStacked(sql);
    if (CustomSqlConstant.PATTERN_MUTATING_SQL.matcher(sanitized).find()) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MUTATING_SQL_FORBIDDEN);
    }
  }
}
