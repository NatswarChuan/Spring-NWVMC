package io.github.natswarchuan.core.customsql.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.regex.Pattern;

/**
 * Constants for Custom SQL literal stripping and exact named-parameter boundary matching.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CustomSqlConstant {

  private CustomSqlConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Compiled pattern stripping SQL single-quoted string literals with doubled-quote support. */
  public static final Pattern PATTERN_SINGLE_QUOTED_LITERAL =
      Pattern.compile("'([^']|'')*'");

  /** Lookbehind prefix ensuring colon-named parameter does not follow identifier/colon chars. */
  public static final String REGEX_NAMED_PARAM_PREFIX = "(?<![A-Za-z0-9_:]):";

  /** Lookahead suffix ensuring named parameter matches complete identifier boundary. */
  public static final String REGEX_NAMED_PARAM_SUFFIX = "(?![A-Za-z0-9_])";

  /** Single space replacement keeping token boundaries intact after literal stripping. */
  public static final String SPACE_REPLACEMENT = " ";

  /** Pattern stripping SQL single-line {@code --} comments. */
  public static final Pattern PATTERN_LINE_COMMENT = Pattern.compile("--[^\\r\\n]*");

  /** Pattern stripping SQL block {@code /* ... *\/} comments. */
  public static final Pattern PATTERN_BLOCK_COMMENT =
      Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);

  /** Pattern detecting mutative SQL verbs inside read-only {@code @CustomQuery} statements. */
  public static final Pattern PATTERN_MUTATING_SQL =
      Pattern.compile(
          "(?i)\\b(INSERT|UPDATE|DELETE|DROP|TRUNCATE|ALTER|MERGE|CREATE|GRANT|REVOKE)\\b");

  /** Error message when a read-only {@code @CustomQuery} contains a mutative SQL verb. */
  public static final String MSG_MUTATING_SQL_FORBIDDEN =
      "Read-only @CustomQuery must not execute mutating SQL; set modifying=true explicitly";

  /** Error message when a singular {@code @CustomQuery} returns more than one row. */
  public static final String MSG_SINGULAR_QUERY_MULTIPLE_ROWS =
      "Singular @CustomQuery returned more than one row";

  /** Error code emitted when singular {@code @CustomQuery} returns multiple rows. */
  public static final String ERR_CUSTOM_QUERY_CONFLICT = "error.custom_query.multiple_rows";
}
