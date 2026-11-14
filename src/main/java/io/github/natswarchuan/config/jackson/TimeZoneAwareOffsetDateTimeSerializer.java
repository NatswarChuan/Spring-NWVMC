package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Enterprise ISO-8601 Serializer for {@link java.time.OffsetDateTime}.
 *
 * <p>Converts offset to the active request timezone offset from {@link TimeZoneContextHolder}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class TimeZoneAwareOffsetDateTimeSerializer extends JsonSerializer<OffsetDateTime> {

  private final DateTimeFormatter formatter;

  /**
   * Initializes serializer with configured formatter.
   *
   * @param formatter configured ISO-8601 formatter
   */
  public TimeZoneAwareOffsetDateTimeSerializer(final DateTimeFormatter formatter) {
    this.formatter = formatter;
  }

  /** {@inheritDoc} */
  @Override
  public void serialize(
      final OffsetDateTime value,
      final JsonGenerator gen,
      final SerializerProvider serializers) throws IOException {
    if (Objects.isNull(value)) {
      gen.writeNull();
      return;
    }
    final ZoneId activeZone = TimeZoneContextHolder.getTimeZone();
    final ZoneOffset offset = activeZone.getRules().getOffset(value.toInstant());
    final OffsetDateTime adjusted = value.withOffsetSameInstant(offset);
    gen.writeString(formatter.format(adjusted));
  }
}

