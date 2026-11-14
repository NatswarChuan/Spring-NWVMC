package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Objects;

/**
 * Enterprise ISO-8601 Serializer for legacy {@link java.util.Date} and {@link java.sql.Timestamp}.
 *
 * <p>Formats legacy Date instances into standard ISO-8601 with client active timezone offset.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class TimeZoneAwareLegacyDateSerializer extends JsonSerializer<Date> {

  private final DateTimeFormatter formatter;

  /**
   * Initializes serializer with configured formatter.
   *
   * @param formatter configured ISO-8601 formatter
   */
  public TimeZoneAwareLegacyDateSerializer(final DateTimeFormatter formatter) {
    this.formatter = formatter;
  }

  /** {@inheritDoc} */
  @Override
  public void serialize(
      final Date value,
      final JsonGenerator gen,
      final SerializerProvider serializers) throws IOException {
    if (Objects.isNull(value)) {
      gen.writeNull();
      return;
    }
    final ZoneId activeZone = TimeZoneContextHolder.getTimeZone();
    final String formatted = formatter.format(value.toInstant().atZone(activeZone));
    gen.writeString(formatted);
  }
}

