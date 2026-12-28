package io.github.natswarchuan.core.customsql.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.regex.Pattern;

/**
 * Constants for Custom SQL lexical stripping, mutation blocking, and parameter boundary matching.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-08
 */
public final class CustomSqlConstant {

  private CustomSqlConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Compiled pattern stripping SQL single-quoted string literals with doubled-quote support. */
  public static final Pattern PATTERN_SINGLE_QUOTED_LITERAL = Pattern.compile("'([^']|'')*'");

  /** Lookbehind prefix ensuring colon-named parameter does not follow identifier/colon chars. */
  public static final String REGEX_NAMED_PARAM_PREFIX = "(?<![A-Za-z0-9_:]):";

  /** Lookahead suffix ensuring named parameter matches complete identifier boundary. */
  public static final String REGEX_NAMED_PARAM_SUFFIX = "(?![A-Za-z0-9_])";

  /** Single space replacement keeping token boundaries intact after literal stripping. */
  public static final String SPACE_REPLACEMENT = " ";

  /** Pattern stripping SQL single-line {@code --} comments. */
  public static final Pattern PATTERN_LINE_COMMENT = Pattern.compile("--[^\\r\\n]*");

  /** Pattern stripping SQL block comments. */
  public static final Pattern PATTERN_BLOCK_COMMENT =
      Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);

  /** Pattern detecting mutative, procedural, or session-altering SQL verbs. */
  public static final Pattern PATTERN_MUTATING_SQL =
      Pattern.compile(
          "(?i)\\b(INSERT|UPDATE|DELETE|DROP|TRUNCATE|ALTER|MERGE|CREATE|GRANT|REVOKE|CALL|EXEC|EXECUTE|DO|COPY|SET|PRAGMA)\\b");

  /** Error message when a read-only {@code @CustomQuery} contains a mutative SQL verb. */
  public static final String MSG_MUTATING_SQL_FORBIDDEN =
      "Read-only @CustomQuery must not execute mutating, procedural, or session-altering SQL; set modifying=true explicitly";

  /** Error message when a {@code @CustomQuery} contains multiple semicolon-separated statements. */
  public static final String MSG_MULTI_STATEMENT_SQL_FORBIDDEN =
      "Multi-statement SQL containing interior ';' is forbidden in @CustomQuery";

  /** Error message when a modifying {@code @CustomQuery} targets a {@code @MultiTenant} entity without tenant scoping. */
  public static final String MSG_MODIFYING_TENANT_REQUIRED =
      "Modifying @CustomQuery on @MultiTenant entity requires a bound ':tenantId' parameter or ROLE_SUPER_ADMIN authority";

  /** Error message when a singular {@code @CustomQuery} returns more than one row. */
  public static final String MSG_SINGULAR_QUERY_MULTIPLE_ROWS =
      "Singular @CustomQuery returned more than one row";

  /** Error code emitted when singular {@code @CustomQuery} returns multiple rows. */
  public static final String ERR_CUSTOM_QUERY_CONFLICT = "error.custom_query.multiple_rows";

  /** Single-quote SQL string delimiter. */
  public static final char CHAR_SINGLE_QUOTE = '\'';

  /** Double-quote SQL identifier delimiter. */
  public static final char CHAR_DOUBLE_QUOTE = '"';

  /** Dollar-quote PostgreSQL literal delimiter. */
  public static final char CHAR_DOLLAR = '$';

  /** Hyphen character starting SQL line comments. */
  public static final char CHAR_HYPHEN = '-';

  /** Forward-slash character starting/ending SQL block comments. */
  public static final char CHAR_SLASH = '/';

  /** Asterisk character starting/ending SQL block comments. */
  public static final char CHAR_STAR = '*';

  /** Semicolon SQL statement terminator. */
  public static final char CHAR_SEMICOLON = ';';

  /** Named parameter name checked on modifying {@code @CustomQuery} for {@code @MultiTenant}. */
  public static final String PARAM_TENANT_ID = "tenantId";

  /** Super-admin role exempt from modifying {@code @CustomQuery} tenant parameter guard. */
  public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

  /** Package prefix identifying {@code java.time.*} scalar value types for native Tuple unpacking. */
  public static final String PREFIX_JAVA_TIME = "java.time.";
}
