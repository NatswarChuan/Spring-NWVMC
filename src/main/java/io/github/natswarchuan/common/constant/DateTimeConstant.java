package io.github.natswarchuan.common.constant;

/**
 * Standardized date-time formatting patterns and time zone constants adhering to ISO-8601 UTC.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class DateTimeConstant {

  private DateTimeConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Standard ISO-8601 date-time format pattern with milliseconds. */
  public static final String ISO_DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS";

  /** Standard ISO-8601 date format pattern. */
  public static final String ISO_DATE_PATTERN = "yyyy-MM-dd";

  /** International standard Coordinated Universal Time (UTC) identifier. */
  public static final String TIMEZONE_UTC = "UTC";

  /** Default UTC Zone offset string (+00:00). */
  public static final String ZONE_OFFSET_UTC = "+00:00";

  /** Standard ISO-8601 Instant format with offset pattern. */
  public static final String ISO_OFFSET_DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX";

  /** Standard ISO-8601 LocalTime pattern (HH:mm:ss.SSS). */
  public static final String ISO_TIME_PATTERN = "HH:mm:ss.SSS";

  /** Standard ISO-8601 OffsetTime pattern (HH:mm:ss.SSSXXX). */
  public static final String ISO_OFFSET_TIME_PATTERN = "HH:mm:ss.SSSXXX";

  /** Standard ISO-8601 YearMonth pattern (yyyy-MM). */
  public static final String ISO_YEAR_MONTH_PATTERN = "yyyy-MM";

  /** Standard ISO-8601 MonthDay pattern (--MM-dd). */
  public static final String ISO_MONTH_DAY_PATTERN = "--MM-dd";

  /** Standard ISO-8601 Year pattern (yyyy). */
  public static final String ISO_YEAR_PATTERN = "yyyy";
}
