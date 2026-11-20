package io.github.natswarchuan.common.constant;

/**
 * Centralized constants for Stage 3 Query DoS Guardrails configuration, validation bounds,
 * and diagnostic error messages.
 *
 * <p>Strictly enforces Zero Magic Strings and Zero Magic Numbers across dynamic query parsing,
 * Criteria API join traversal, and nested sub-resource filtering.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class QueryGuardrailConstant {

  private QueryGuardrailConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configuration property prefix binding {@code app.framework.query-guardrails.*}. */
  public static final String CONFIG_PREFIX_QUERY_GUARDRAILS = "app.framework.query-guardrails";

  /** Default maximum nested association join depth permitted in dynamic filters and sorting. */
  public static final int DEFAULT_MAX_JOIN_DEPTH = 3;

  /** Default maximum number of filter criteria allowed per single dynamic API query request. */
  public static final int DEFAULT_MAX_FILTER_CRITERIA = 25;

  /** Default maximum page size enforced across auto-generated collection endpoints. */
  public static final int DEFAULT_MAX_PAGE_SIZE = 200;

  /** Default safety ceiling enforced on unpaged collection fetches ({@code GET /all}). */
  public static final int DEFAULT_MAX_UNPAGED_FETCH_LIMIT = 5000;

  /** Fail-Fast message when configured {@code max-unpaged-fetch-limit} is below 1. */
  public static final String MSG_INVALID_MAX_UNPAGED_FETCH_LIMIT =
      "Fail-Fast Configuration Error: Property 'app.framework.query-guardrails.max-unpaged-fetch-limit' must be at least 1.";

  /** Minimum valid positive lower bound for numeric guardrail properties. */
  public static final int MIN_GUARDRAIL_LIMIT = 1;

  /** Wildcard token permitting any safe field path within an allowlist configuration. */
  public static final String WILD_CARD_ALLOWLIST = "*";

  /** Fail-Fast configuration error code for invalid positive guardrail boundaries. */
  public static final String ERR_INVALID_GUARDRAIL_LIMIT =
      "error.configuration.invalid.query.guardrail";

  /** Fail-Fast message when configured {@code max-join-depth} is below 1. */
  public static final String MSG_INVALID_MAX_JOIN_DEPTH =
      "Fail-Fast Configuration Error: Property 'app.framework.query-guardrails.max-join-depth' must be at least 1.";

  /** Fail-Fast message when configured {@code max-filter-criteria} is below 1. */
  public static final String MSG_INVALID_MAX_FILTER_CRITERIA =
      "Fail-Fast Configuration Error: Property 'app.framework.query-guardrails.max-filter-criteria' must be at least 1.";

  /** Fail-Fast message when configured {@code max-page-size} is below 1. */
  public static final String MSG_INVALID_GUARDRAIL_PAGE_SIZE =
      "Fail-Fast Configuration Error: Property 'app.framework.query-guardrails.max-page-size' must be at least 1.";

  /** Error identifier emitted when a filter or sort path exceeds configured relationship join depth. */
  public static final String ERR_JOIN_DEPTH_EXCEEDED = "error.query.guardrail.join.depth.exceeded";

  /** Detailed error description emitted when join depth violates guardrail configuration. */
  public static final String MSG_JOIN_DEPTH_EXCEEDED =
      "Query relationship join depth exceeds configured security guardrail limit";

  /** Error identifier emitted when dynamic filter criteria count exceeds guardrail limit. */
  public static final String ERR_FILTER_COUNT_EXCEEDED =
      "error.query.guardrail.filter.count.exceeded";

  /** Detailed error description emitted when filter criteria count exceeds configured limit. */
  public static final String MSG_FILTER_COUNT_EXCEEDED =
      "Dynamic filter criteria count exceeds configured maximum query guardrail";

  /** Error identifier emitted when a requested filter or sort field is outside the allowlist. */
  public static final String ERR_FIELD_NOT_ALLOWED = "error.query.guardrail.field.not.allowed";

  /** Detailed error description when a filter field path is absent from configured allowlist. */
  public static final String MSG_FILTER_FIELD_NOT_ALLOWED =
      "Requested filter field is not permitted by configured query guardrail allowlist";

  /** Detailed error description when a sort field path is absent from configured allowlist. */
  public static final String MSG_SORT_FIELD_NOT_ALLOWED =
      "Requested sort field is not permitted by configured query guardrail allowlist";

  /** Debug log emitted before enforcing dynamic filter guardrails on parsed criteria count. */
  public static final String LOG_START_FILTER_GUARDRAIL =
      "Starting query guardrail check on {} filter criteria";

  /** Debug log emitted after completing dynamic filter guardrail checks. */
  public static final String LOG_FINISH_FILTER_GUARDRAIL =
      "Finished query guardrail check for dynamic filter criteria";
}
