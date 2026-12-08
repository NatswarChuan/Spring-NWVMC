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
}
