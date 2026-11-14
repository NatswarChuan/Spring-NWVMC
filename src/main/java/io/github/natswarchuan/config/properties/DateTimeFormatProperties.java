package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.DateTimeConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Enterprise configuration properties for DateTime format, ISO-8601 formatting, and TimeZone handling.
 *
 * <p>Enables customization of default timezone (defaults to UTC+0) and ISO-8601 patterns
 * to adapt to localized regional business requirements in implementation modules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class DateTimeFormatProperties {

  /**
   * Default timezone identifier (defaults to "UTC" for UTC+0).
   * Can be configured to regional zones such as "Asia/Ho_Chi_Minh", "Asia/Tokyo", "Europe/London".
   */
  private String defaultTimezone = DateTimeConstant.TIMEZONE_UTC;

  /**
   * ISO-8601 datetime pattern for formatting local date time (without zone offset).
   */
  private String localDateTimePattern = DateTimeConstant.ISO_DATETIME_PATTERN;

  /**
   * ISO-8601 date pattern (e.g. yyyy-MM-dd).
   */
  private String localDatePattern = DateTimeConstant.ISO_DATE_PATTERN;

  /**
   * ISO-8601 Zoned / Offset DateTime pattern with timezone offset.
   */
  private String offsetDateTimePattern = DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN;

  /**
   * ISO-8601 LocalTime pattern (without zone offset).
   */
  private String localTimePattern = DateTimeConstant.ISO_TIME_PATTERN;

  /**
   * ISO-8601 OffsetTime pattern (with zone offset).
   */
  private String offsetTimePattern = DateTimeConstant.ISO_OFFSET_TIME_PATTERN;

  /**
   * ISO-8601 YearMonth pattern.
   */
  private String yearMonthPattern = DateTimeConstant.ISO_YEAR_MONTH_PATTERN;

  /**
   * ISO-8601 MonthDay pattern.
   */
  private String monthDayPattern = DateTimeConstant.ISO_MONTH_DAY_PATTERN;

  /**
   * ISO-8601 Year pattern.
   */
  private String yearPattern = DateTimeConstant.ISO_YEAR_PATTERN;

  /**
   * Toggle enabling reading and applying client timezone from HTTP request headers (X-Timezone, Time-Zone).
   */
  private boolean enableHeaderTimezone = true;
}
