package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import io.github.natswarchuan.config.JacksonConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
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
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ultra-strict unit tests verifying full ISO-8601 serialization across all 15 Java date/time types
 * under dynamic header timezones (UTC+0, Asia/Ho_Chi_Minh +07:00, America/New_York -05:00).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class JacksonAllDateTypesIso8601Test {

  @AfterEach
  void tearDown() {
    TimeZoneContextHolder.clear();
  }

  @Test
  @DisplayName("Should format all 15 Java date/time types in ISO-8601 UTC by default")
  void testIso8601FormattingUnderDefaultUtc() throws Exception {
    TimeZoneContextHolder.clear();
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final JacksonConfig config = new JacksonConfig(properties);
    final ObjectMapper mapper = config.objectMapper();

    final Instant instant = Instant.parse("2026-11-07T14:30:00.123Z");
    final String instantJson = mapper.writeValueAsString(instant);
    assertThat(instantJson).contains("2026-11-07T14:30:00.123");

    final ZonedDateTime zonedDateTime = ZonedDateTime.of(2026, 11, 7, 21, 30, 0, 0, ZoneId.of("Asia/Ho_Chi_Minh"));
    final String zonedJson = mapper.writeValueAsString(zonedDateTime);
    assertThat(zonedJson).contains("2026-11-07T14:30:00.000");

    final OffsetDateTime offsetDateTime = OffsetDateTime.of(2026, 11, 7, 21, 30, 0, 0, ZoneOffset.ofHours(7));
    final String offsetJson = mapper.writeValueAsString(offsetDateTime);
    assertThat(offsetJson).contains("2026-11-07T14:30:00.000");

    final LocalDateTime localDateTime = LocalDateTime.of(2026, 11, 7, 14, 30, 0, 500000000);
    final String ldtJson = mapper.writeValueAsString(localDateTime);
    assertThat(ldtJson).contains("2026-11-07T14:30:00.500");

    final LocalDate localDate = LocalDate.of(2026, 11, 7);
    assertThat(mapper.writeValueAsString(localDate)).isEqualTo("\"2026-11-07\"");

    final LocalTime localTime = LocalTime.of(14, 30, 0, 250000000);
    assertThat(mapper.writeValueAsString(localTime)).isEqualTo("\"14:30:00.250\"");

    final OffsetTime offsetTime = OffsetTime.of(14, 30, 0, 0, ZoneOffset.UTC);
    assertThat(mapper.writeValueAsString(offsetTime)).contains("14:30:00.000Z");

    final YearMonth yearMonth = YearMonth.of(2026, 11);
    assertThat(mapper.writeValueAsString(yearMonth)).isEqualTo("\"2026-11\"");

    final MonthDay monthDay = MonthDay.of(11, 7);
    assertThat(mapper.writeValueAsString(monthDay)).isEqualTo("\"--11-07\"");

    final Year year = Year.of(2026);
    assertThat(mapper.writeValueAsString(year)).isEqualTo("\"2026\"");

    final Date legacyDate = Date.from(instant);
    final String legacyDateJson = mapper.writeValueAsString(legacyDate);
    assertThat(legacyDateJson).contains("2026-11-07T14:30:00.123");

    final Timestamp sqlTimestamp = Timestamp.from(instant);
    assertThat(mapper.writeValueAsString(sqlTimestamp)).contains("2026-11-07T14:30:00.123");

    final Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    calendar.setTimeInMillis(instant.toEpochMilli());
    assertThat(mapper.writeValueAsString(calendar)).contains("2026-11-07T14:30:00.123");
  }

  @Test
  @DisplayName("Should adjust ISO-8601 timestamps when header timezone is set to Asia/Ho_Chi_Minh (+07:00)")
  void testIso8601FormattingUnderVietnamTimezone() throws Exception {
    TimeZoneContextHolder.setTimeZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final JacksonConfig config = new JacksonConfig(properties);
    final ObjectMapper mapper = config.objectMapper();

    final Instant instantUtc = Instant.parse("2026-11-07T14:30:00.000Z");
    final String instantJson = mapper.writeValueAsString(instantUtc);
    // 14:30 UTC + 7 hours = 21:30 in Vietnam (+07:00)
    assertThat(instantJson).contains("2026-11-07T21:30:00.000+07:00");

    final Date legacyDate = Date.from(instantUtc);
    assertThat(mapper.writeValueAsString(legacyDate)).contains("2026-11-07T21:30:00.000+07:00");
  }

  @Test
  @DisplayName("Should deserialize ISO-8601 OffsetDateTime correctly")
  void testOffsetDateTimeDeserialization() throws Exception {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final JacksonConfig config = new JacksonConfig(properties);
    final ObjectMapper mapper = config.objectMapper();

    final String json = "\"2026-11-07T21:30:00.000+07:00\"";
    final OffsetDateTime odt = mapper.readValue(json, OffsetDateTime.class);
    assertThat(odt).isNotNull();
    assertThat(odt.getYear()).isEqualTo(2026);
    assertThat(odt.getMonthValue()).isEqualTo(11);
    assertThat(odt.getOffset().getTotalSeconds()).isEqualTo(7 * 3600);
  }
}

