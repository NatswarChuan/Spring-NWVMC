package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * SQL parameter parser utility stripping quoted string literals before verifying exact named
 * parameter boundary tokens ({@code :paramName}) so prefix overlaps like {@code :id} vs {@code
 * :identity} or literal SQL constants never bind unintended parameters.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CustomSqlParameterParserUtil {

  private CustomSqlParameterParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether {@code sql} contains an unquoted named parameter matching {@code :paramName} at
   * identifier boundaries.
   *
   * @param sql raw JPQL or native SQL statement
   * @param paramName parameter identifier name without leading colon
   * @return {@code true} if an unquoted exact {@code :paramName} token exists
   */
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

  /**
   * Removes single-quoted SQL string literal contents while preserving escaped doubled quotes.
   *
   * @param sql raw SQL text
   * @return SQL text with single-quoted literals blanked out
   */
  public static String stripSingleQuotedLiterals(final String sql) {
    if (Objects.isNull(sql)) {
      return CommonConstant.EMPTY_STRING;
    }
    return CustomSqlConstant.PATTERN_SINGLE_QUOTED_LITERAL
        .matcher(sql)
        .replaceAll(CustomSqlConstant.SPACE_REPLACEMENT);
  }

  /** Strips SQL block comments, line comments, and single-quoted string literals. */
  public static String stripSqlCommentsAndLiterals(final String sql) {
    if (Objects.isNull(sql)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String noBlocks =
        CustomSqlConstant.PATTERN_BLOCK_COMMENT
            .matcher(sql)
            .replaceAll(CustomSqlConstant.SPACE_REPLACEMENT);
    final String noLines =
        CustomSqlConstant.PATTERN_LINE_COMMENT
            .matcher(noBlocks)
            .replaceAll(CustomSqlConstant.SPACE_REPLACEMENT);
    return stripSingleQuotedLiterals(noLines);
  }

  /** Rejects mutating SQL verbs when {@code @CustomQuery(modifying = false)} is enforced. */
  public static void assertReadOnlySql(final String sql) {
    final String sanitized = stripSqlCommentsAndLiterals(sql);
    if (CustomSqlConstant.PATTERN_MUTATING_SQL.matcher(sanitized).find()) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MUTATING_SQL_FORBIDDEN);
    }
  }
}
