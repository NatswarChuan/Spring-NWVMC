package io.github.natswarchuan.common.constant;

import java.util.regex.Pattern;

/**
 * Standardized constants for enterprise operations including Derived Query Methods,
 * State Machine transitions, automatic code generation ({@code @AutoCode}/{@code @AutoSlug}),
 * computed fields ({@code @ComputedField}), entity cloning, and CSV reporting.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class EnterpriseOperationConstant {

  private EnterpriseOperationConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Prefix for derived query methods returning a single record. */
  public static final String PREFIX_FIND_BY = "findBy";

  /** Prefix for derived query methods returning a collection of records. */
  public static final String PREFIX_FIND_ALL_BY = "findAllBy";

  /** Prefix for derived query methods counting matching records. */
  public static final String PREFIX_COUNT_BY = "countBy";

  /** Prefix for derived query methods verifying record existence. */
  public static final String PREFIX_EXISTS_BY = "existsBy";

  /** Conjunction keyword for combining query conditions with logical AND in derived queries. */
  public static final String DERIVED_AND_TOKEN = "And";

  /** Sorting keyword specifying OrderBy clauses in derived queries. */
  public static final String DERIVED_ORDER_BY_TOKEN = "OrderBy";

  /** Suffix denoting descending sort direction in derived queries. */
  public static final String DERIVED_DESC_SUFFIX = "Desc";

  /** Suffix denoting ascending sort direction in derived queries. */
  public static final String DERIVED_ASC_SUFFIX = "Asc";

  /** Suffix for the greater-than-or-equal comparison operator in derived queries. */
  public static final String SUFFIX_GREATER_THAN_EQUAL = "GreaterThanEqual";

  /** Suffix for the less-than-or-equal comparison operator in derived queries. */
  public static final String SUFFIX_LESS_THAN_EQUAL = "LessThanEqual";

  /** Suffix for the greater-than comparison operator in derived queries. */
  public static final String SUFFIX_GREATER_THAN = "GreaterThan";

  /** Suffix for the less-than comparison operator in derived queries. */
  public static final String SUFFIX_LESS_THAN = "LessThan";

  /** Suffix for substring containment comparison in derived queries. */
  public static final String SUFFIX_CONTAINING = "Containing";

  /** Suffix for prefix matching comparison in derived queries. */
  public static final String SUFFIX_STARTING_WITH = "StartingWith";

  /** Suffix for suffix matching comparison in derived queries. */
  public static final String SUFFIX_ENDING_WITH = "EndingWith";

  /** Suffix denoting case-insensitive string comparisons in derived queries. */
  public static final String SUFFIX_IGNORE_CASE = "IgnoreCase";

  /** Suffix for collection membership matching in derived queries. */
  public static final String SUFFIX_IN = "In";

  /** Suffix for negation comparison in derived queries. */
  public static final String SUFFIX_NOT = "Not";

  /** Operation type multiplying numeric fields within the same entity in {@code @ComputedField}. */
  public static final String COMPUTE_MULTIPLY = "MULTIPLY";

  /** Operation type summing numeric fields across a child collection in {@code @ComputedField}. */
  public static final String COMPUTE_SUM_COLLECTION = "SUM_COLLECTION";

  /** Colon delimiter separating source state from destination state in StateMachine definitions. */
  public static final String COLON_SEPARATOR = ":";

  /** Standard quotation mark used for CSV field escaping. */
  public static final String CSV_QUOTE = "\"";

  /** Escaped quotation mark sequence for CSV formatting. */
  public static final String CSV_ESCAPED_QUOTE = "\"\"";

  /** Standard newline delimiter in CSV exports. */
  public static final String CSV_NEWLINE = "\n";

  /** Single-quote neutralization prefix prepended to CSV cells starting with formula triggers. */
  public static final String CSV_FORMULA_PREFIX = "'";

  /** Spreadsheet formula-injection leading trigger characters neutralized on CSV export. */
  public static final String CSV_FORMULA_TRIGGER_CHARS = "=+-@\t\r";

  /** Underscore delimiter character. */
  public static final String UNDERSCORE_SEPARATOR = "_";

  /** Default name suffix appended when creating a clone of an entity. */
  public static final String CLONE_SUFFIX = "-copy-";

  /** Truncated code length derived from UUIDv7 for {@code @AutoCode}. */
  public static final int SHORT_CODE_LENGTH = 8;

  /** Default limit applied when querying Top-N records. */
  public static final int DEFAULT_TOP_LIMIT = 5;

  /** Regular expression matching Unicode diacritical marks during slug generation. */
  public static final String REGEX_DIACRITICAL_MARKS = "\\p{InCombiningDiacriticalMarks}+";

  /** Regular expression matching non-alphanumeric character sequences during slug generation. */
  public static final String REGEX_NON_ALPHANUMERIC = "[^a-z0-9]+";

  /** Regular expression trimming leading and trailing hyphens from slugs. */
  public static final String REGEX_TRIM_HYPHEN = "^-+|-+$";

  /** Pre-compiled regex pattern matching Unicode diacritical marks for zero-allocation slugging. */
  public static final Pattern PATTERN_DIACRITICAL_MARKS =
      Pattern.compile(REGEX_DIACRITICAL_MARKS);

  /** Pre-compiled regex pattern matching non-alphanumeric sequences for zero-allocation slugging. */
  public static final Pattern PATTERN_NON_ALPHANUMERIC =
      Pattern.compile(REGEX_NON_ALPHANUMERIC);

  /** Pre-compiled regex pattern trimming leading/trailing hyphens for zero-allocation slugging. */
  public static final Pattern PATTERN_TRIM_HYPHEN = Pattern.compile(REGEX_TRIM_HYPHEN);

  /** Lowercase Vietnamese barred letter 'đ'. */
  public static final char CHAR_VIETNAMESE_D_LOWER = 'đ';

  /** Uppercase Vietnamese barred letter 'Đ'. */
  public static final char CHAR_VIETNAMESE_D_UPPER = 'Đ';

  /** Standard ASCII lowercase letter 'd'. */
  public static final char CHAR_ASCII_D_LOWER = 'd';

  /**
   * Boundary-safe regex splitting derived query {@code And} conjunctions without breaking
   * lower-case substrings inside attribute names such as {@code brand} or {@code standard}.
   */
  public static final String REGEX_DERIVED_AND_BOUNDARY = "(?<=[a-z0-9])And(?=[A-Z])";

  /** Random tail start index within a 36-char UUIDv7 string for collision-free clone suffixes. */
  public static final int CLONE_UUID_TAIL_START = 24;

  /** Random tail end index within a 36-char UUIDv7 string for collision-free clone suffixes. */
  public static final int CLONE_UUID_TAIL_END = 36;

  /** Escape character used for JPQL/SQL LIKE pattern sanitization. */
  public static final char SQL_LIKE_ESCAPE_CHAR = '\\';

  /** Literal escape string prepended during SQL LIKE wildcard escaping. */
  public static final String SQL_LIKE_ESCAPE_STR = "\\";

  /** Doubled escape string replacing literal backslashes inside SQL LIKE patterns. */
  public static final String SQL_LIKE_ESCAPED_ESCAPE = "\\\\";

  /** SQL LIKE multi-character wildcard token. */
  public static final String SQL_LIKE_PERCENT = "%";

  /** Escaped SQL LIKE multi-character wildcard token. */
  public static final String SQL_LIKE_ESCAPED_PERCENT = "\\%";

  /** SQL LIKE single-character wildcard token. */
  public static final String SQL_LIKE_UNDERSCORE = "_";

  /** Escaped SQL LIKE single-character wildcard token. */
  public static final String SQL_LIKE_ESCAPED_UNDERSCORE = "\\_";
}
