package io.github.natswarchuan.common.util;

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
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DateTimeConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.config.jackson.IsoOffsetDateTimeDeserializer;
import io.github.natswarchuan.config.jackson.IsoOffsetTimeSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareCalendarSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareInstantSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareLegacyDateSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareOffsetDateTimeSerializer;
import io.github.natswarchuan.config.jackson.TimeZoneAwareZonedDateTimeSerializer;
import io.github.natswarchuan.config.properties.DateTimeFormatProperties;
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
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import java.util.TimeZone;

/**
 * Pure Java factory constructing and configuring ISO-8601 UTC {@link ObjectMapper} instances
 * across all modern JSR-310 and legacy temporal types.
 *
 * <p>Centralizes {@link JavaTimeModule} codec registration so {@code JacksonConfig} and non-DI
 * fallback adapters share identical temporal serialization without allocating unconfigured mappers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ObjectMapperFactoryUtil {

  private ObjectMapperFactoryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Returns the supplied mapper when present, or the lazily cached ISO-8601 fallback mapper.
   *
   * @param existingMapper optional Spring-managed ObjectMapper
   * @return non-null configured ObjectMapper instance
   */
  public static ObjectMapper resolveOrDefault(final ObjectMapper existingMapper) {
    if (hasRegisteredModules(existingMapper)) {
      return existingMapper;
    }
    final ObjectMapper cached = ReflectionCacheConstant.FALLBACK_OBJECT_MAPPER.get();
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final ObjectMapper created = createDefaultMapper();
    ReflectionCacheConstant.FALLBACK_OBJECT_MAPPER.compareAndSet(null, created);
    return ReflectionCacheConstant.FALLBACK_OBJECT_MAPPER.get();
  }

  /**
   * Verifies that the supplied {@link ObjectMapper} is non-null and carries registered codecs
   * (such as {@link JavaTimeModule}).
   *
   * @param mapper candidate ObjectMapper instance
   * @return {@code true} when non-null with at least one registered module
   */
  public static boolean hasRegisteredModules(final ObjectMapper mapper) {
    if (Objects.isNull(mapper)) {
      return false;
    }
    return !mapper.getRegisteredModuleIds().isEmpty();
  }

  /**
   * Creates a new {@link ObjectMapper} pre-configured with default ISO-8601 UTC codecs.
   *
   * @return configured ObjectMapper instance
   */
  public static ObjectMapper createDefaultMapper() {
    return configureObjectMapper(new ObjectMapper(), new DateTimeFormatProperties());
  }

  /**
   * Applies enterprise ISO-8601 UTC codecs and serialization flags to an {@link ObjectMapper}.
   *
   * @param mapper target ObjectMapper to configure
   * @param properties enterprise date-time format properties
   * @return configured ObjectMapper instance
   */
  public static ObjectMapper configureObjectMapper(
      final ObjectMapper mapper, final DateTimeFormatProperties properties) {
    final ObjectMapper targetMapper = Objects.requireNonNullElseGet(mapper, ObjectMapper::new);
    final DateTimeFormatProperties effectiveProps =
        Objects.requireNonNullElseGet(properties, DateTimeFormatProperties::new);

    targetMapper.registerModule(buildJavaTimeModule(effectiveProps));
    targetMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    targetMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
    targetMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    targetMapper.setTimeZone(resolveTimeZone(effectiveProps.getDefaultTimezone()));
    return targetMapper;
  }

  /**
   * Builds a {@link JavaTimeModule} populated with all ISO-8601 serializers and deserializers.
   *
   * @param properties configured date-time format patterns
   * @return populated JavaTimeModule
   */
  public static JavaTimeModule buildJavaTimeModule(final DateTimeFormatProperties properties) {
    final JavaTimeModule module = new JavaTimeModule();
    registerLocalTemporalCodecs(module, properties);
    registerPartialCalendarCodecs(module, properties);
    registerTimeZoneAwareSerializers(module, properties);
    return module;
  }

  /**
   * Registers LocalDateTime, LocalDate, LocalTime, and OffsetTime codecs on the module.
   *
   * @param module target JavaTimeModule
   * @param properties configured format patterns
   */
  public static void registerLocalTemporalCodecs(
      final JavaTimeModule module, final DateTimeFormatProperties properties) {
    final DateTimeFormatter dateTimeFmt =
        resolveFormatter(properties.getLocalDateTimePattern(), DateTimeConstant.ISO_DATETIME_PATTERN);
    final DateTimeFormatter dateFmt =
        resolveFormatter(properties.getLocalDatePattern(), DateTimeConstant.ISO_DATE_PATTERN);
    final DateTimeFormatter timeFmt =
        resolveFormatter(properties.getLocalTimePattern(), DateTimeConstant.ISO_TIME_PATTERN);

    module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dateTimeFmt));
    module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(dateTimeFmt));
    module.addSerializer(LocalDate.class, new LocalDateSerializer(dateFmt));
    module.addDeserializer(LocalDate.class, new LocalDateDeserializer(dateFmt));
    module.addSerializer(LocalTime.class, new LocalTimeSerializer(timeFmt));
    module.addDeserializer(LocalTime.class, new LocalTimeDeserializer(timeFmt));
  }

  /**
   * Registers YearMonth, MonthDay, Year, and OffsetTime serializers/deserializers on the module.
   *
   * @param module target JavaTimeModule
   * @param properties configured format patterns
   */
  public static void registerPartialCalendarCodecs(
      final JavaTimeModule module, final DateTimeFormatProperties properties) {
    final DateTimeFormatter yearMonthFmt =
        resolveFormatter(properties.getYearMonthPattern(), DateTimeConstant.ISO_YEAR_MONTH_PATTERN);
    final DateTimeFormatter monthDayFmt =
        resolveFormatter(properties.getMonthDayPattern(), DateTimeConstant.ISO_MONTH_DAY_PATTERN);
    final DateTimeFormatter yearFmt =
        resolveFormatter(properties.getYearPattern(), DateTimeConstant.ISO_YEAR_PATTERN);

    module.addSerializer(YearMonth.class, new YearMonthSerializer(yearMonthFmt));
    module.addDeserializer(YearMonth.class, new YearMonthDeserializer(yearMonthFmt));
    module.addSerializer(MonthDay.class, new MonthDaySerializer(monthDayFmt));
    module.addDeserializer(MonthDay.class, MonthDayDeserializer.INSTANCE);
    module.addSerializer(Year.class, new YearSerializer(yearFmt));
    module.addDeserializer(Year.class, new YearDeserializer(yearFmt));
  }

  /**
   * Registers timezone-aware offset, instant, zoned, and legacy Date/Calendar codecs on the module.
   *
   * @param module target JavaTimeModule
   * @param properties configured format patterns
   */
  public static void registerTimeZoneAwareSerializers(
      final JavaTimeModule module, final DateTimeFormatProperties properties) {
    final DateTimeFormatter offsetDateTimeFmt =
        resolveFormatter(
            properties.getOffsetDateTimePattern(), DateTimeConstant.ISO_OFFSET_DATETIME_PATTERN);
    final DateTimeFormatter offsetTimeFmt =
        resolveFormatter(
            properties.getOffsetTimePattern(), DateTimeConstant.ISO_OFFSET_TIME_PATTERN);

    module.addSerializer(Instant.class, new TimeZoneAwareInstantSerializer(offsetDateTimeFmt));
    module.addSerializer(
        OffsetDateTime.class, new TimeZoneAwareOffsetDateTimeSerializer(offsetDateTimeFmt));
    module.addDeserializer(OffsetDateTime.class, new IsoOffsetDateTimeDeserializer());
    module.addSerializer(
        ZonedDateTime.class, new TimeZoneAwareZonedDateTimeSerializer(offsetDateTimeFmt));
    module.addSerializer(Date.class, new TimeZoneAwareLegacyDateSerializer(offsetDateTimeFmt));
    module.addSerializer(
        Timestamp.class, new TimeZoneAwareLegacyDateSerializer(offsetDateTimeFmt));
    module.addSerializer(Calendar.class, new TimeZoneAwareCalendarSerializer(offsetDateTimeFmt));
    module.addSerializer(OffsetTime.class, new IsoOffsetTimeSerializer(offsetTimeFmt));
    module.addDeserializer(OffsetTime.class, OffsetTimeDeserializer.INSTANCE);
  }

  /**
   * Builds a {@link DateTimeFormatter} from a configured pattern or default fallback pattern.
   *
   * @param pattern configured pattern string
   * @param fallbackPattern default ISO-8601 fallback pattern
   * @return resolved DateTimeFormatter
   */
  public static DateTimeFormatter resolveFormatter(
      final String pattern, final String fallbackPattern) {
    if (Objects.isNull(pattern)) {
      return DateTimeFormatter.ofPattern(fallbackPattern);
    }
    if (pattern.isBlank()) {
      return DateTimeFormatter.ofPattern(fallbackPattern);
    }
    return DateTimeFormatter.ofPattern(pattern.trim());
  }

  /**
   * Resolves a {@link TimeZone} from configured zone identifier, falling back safely to UTC.
   *
   * @param zoneId configured timezone string
   * @return resolved TimeZone
   */
  public static TimeZone resolveTimeZone(final String zoneId) {
    if (Objects.isNull(zoneId)) {
      return TimeZone.getTimeZone(ZoneOffset.UTC);
    }
    if (zoneId.isBlank()) {
      return TimeZone.getTimeZone(ZoneOffset.UTC);
    }
    return TimeZone.getTimeZone(zoneId.trim());
  }
}
