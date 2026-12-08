package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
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
    final String strippedSql = stripSingleQuotedLiterals(sql);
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
}
