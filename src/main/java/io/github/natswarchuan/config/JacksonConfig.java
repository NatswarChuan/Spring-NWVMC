package io.github.natswarchuan.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.MonthDayDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.OffsetTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.YearDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.YearMonthDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.MonthDaySerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.YearMonthSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.YearSerializer;
import io.github.natswarchuan.common.constant.DateTimeConstant;
import io.github.natswarchuan.config.jackson.IsoOffsetDateTimeDeserializer;
import io.github.natswarchuan.config.jackson.IsoOffsetTimeSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareCalendarSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareInstantSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareLegacyDateSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareOffsetDateTimeSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareZonedDateTimeSerializer;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Enterprise configuration for {@link ObjectMapper} standardizing ISO-8601 UTC DateTime formatting.
 *
 * <p>Exhaustively covers all 15 Java date/time types across modern JSR-310 and legacy APIs:
 * <ul>
 *   <li>{@link Instant}, {@link ZonedDateTime}, {@link OffsetDateTime}</li>
 *   <li>{@link LocalDateTime}, {@link LocalDate}, {@link LocalTime}</li>
 *   <li>{@link OffsetTime}, {@link YearMonth}, {@link MonthDay}, {@link Year}</li>
 *   <li>{@link Date}, {@link Calendar}, {@link Timestamp}, {@link java.sql.Date}, {@link java.sql.Time}</li>
 * </ul>
 *
 * <p>Supports custom ISO-8601 pattern configuration via {@link ControllerToApiProperties#getDateTime()}
 * and dynamic header timezone resolution via {@code X-Timezone} or {@code Time-Zone}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@AutoConfigurationBean
@RequiredArgsConstructor
public class JacksonConfig {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes the primary application {@link ObjectMapper} with complete ISO-8601 formatting.
   *
   * @return {@link ObjectMapper} configured with JavaTimeModule and ISO-8601 formatters
   */
  @AutoBean(primary = true)
  public ObjectMapper objectMapper() {
    final ObjectMapper mapper = new ObjectMapper();
    final JavaTimeModule timeModule = new JavaTimeModule();

    final DateTimeFormatter localDateTimeFormatter = DateTimeFormatter.ofPattern(resolveDateTimePattern());
    final DateTimeFormatter localDateFormatter = DateTimeFormatter.ofPattern(resolveDatePattern());
    final DateTimeFormatter localTimeFormatter = DateTimeFormatter.ofPattern(resolveLocalTimePattern());
    final DateTimeFormatter offsetDateTimeFormatter = DateTimeFormatter.ofPattern(resolveOffsetDateTimePattern());
    final DateTimeFormatter offsetTimeFormatter = DateTimeFormatter.ofPattern(resolveOffsetTimePattern());
    final DateTimeFormatter yearMonthFormatter = DateTimeFormatter.ofPattern(resolveYearMonthPattern());
    final DateTimeFormatter monthDayFormatter = DateTimeFormatter.ofPattern(resolveMonthDayPattern());
    final DateTimeFormatter yearFormatter = DateTimeFormatter.ofPattern(resolveYearPattern());

    // 1. Modern java.time JSR-310 types:
    timeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(localDateTimeFormatter));
    timeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(localDateTimeFormatter));

    timeModule.addSerializer(LocalDate.class, new LocalDateSerializer(localDateFormatter));
    timeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(localDateFormatter));

    timeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(localTimeFormatter));
    timeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(localTimeFormatter));

    timeModule.addSerializer(Instant.class, new TimeZoneAwareInstantSerializer(offsetDateTimeFormatter));

    timeModule.addSerializer(ZonedDateTime.class, new TimeZoneAwareZonedDateTimeSerializer(offsetDateTimeFormatter));

    timeModule.addSerializer(OffsetDateTime.class, new TimeZoneAwareOffsetDateTimeSerializer(offsetDateTimeFormatter));
    timeModule.addDeserializer(OffsetDateTime.class, new IsoOffsetDateTimeDeserializer());

    timeModule.addSerializer(OffsetTime.class, new IsoOffsetTimeSerializer(offsetTimeFormatter));
    timeModule.addDeserializer(OffsetTime.class, OffsetTimeDeserializer.INSTANCE);

    timeModule.addSerializer(YearMonth.class, new YearMonthSerializer(yearMonthFormatter));
    timeModule.addDeserializer(YearMonth.class, new YearMonthDeserializer(yearMonthFormatter));

    timeModule.addSerializer(MonthDay.class, new MonthDaySerializer(monthDayFormatter));
    timeModule.addDeserializer(MonthDay.class, MonthDayDeserializer.INSTANCE);

    timeModule.addSerializer(Year.class, new YearSerializer(yearFormatter));
    timeModule.addDeserializer(Year.class, new YearDeserializer(yearFormatter));

    // 2. Legacy java.util and java.sql types:
    timeModule.addSerializer(Date.class, new TimeZoneAwareLegacyDateSerializer(offsetDateTimeFormatter));
    timeModule.addSerializer(Timestamp.class, new TimeZoneAwareLegacyDateSerializer(offsetDateTimeFormatter));
    timeModule.addSerializer(Calendar.class, new TimeZoneAwareCalendarSerializer(offsetDateTimeFormatter));

    mapper.registerModule(timeModule);
    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
    mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    return mapper;
  }

  public String resolveDateTimePattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_DATETIME_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_DATETIME_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getLocalDateTimePattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_DATETIME_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_DATETIME_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveDatePattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_DATE_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_DATE_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getLocalDatePattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_DATE_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_DATE_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveLocalTimePattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_TIME_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_TIME_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getLocalTimePattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_TIME_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_TIME_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveOffsetDateTimePattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getOffsetDateTimePattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveOffsetTimePattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_OFFSET_TIME_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_OFFSET_TIME_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getOffsetTimePattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_OFFSET_TIME_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_OFFSET_TIME_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveYearMonthPattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_YEAR_MONTH_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_YEAR_MONTH_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getYearMonthPattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_YEAR_MONTH_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_YEAR_MONTH_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveMonthDayPattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_MONTH_DAY_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_MONTH_DAY_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getMonthDayPattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_MONTH_DAY_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_MONTH_DAY_PATTERN;
    }
    return pattern.trim();
  }

  public String resolveYearPattern() {
    if (Objects.isNull(frameworkProperties)) {
      return DateTimeConstant.ISO_YEAR_PATTERN;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return DateTimeConstant.ISO_YEAR_PATTERN;
    }
    final String pattern = frameworkProperties.getDateTime().getYearPattern();
    if (Objects.isNull(pattern)) {
      return DateTimeConstant.ISO_YEAR_PATTERN;
    }
    if (pattern.isBlank()) {
      return DateTimeConstant.ISO_YEAR_PATTERN;
    }
    return pattern.trim();
  }
}
