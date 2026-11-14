package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Enterprise ISO-8601 Serializer and Deserializer for {@link java.time.Instant}.
 *
 * <p>Formats timestamps using the client's thread-local {@link TimeZoneContextHolder} TimeZone,
 * defaulting to UTC.
 *
 * <p>Strict compliance directives:
 * <ul>
 *   <li>100% public methods, zero private functions.</li>
 *   <li>Zero direct null checks, using {@link Objects}.</li>
 *   <li>Flat guard clauses, maximum 1 boolean condition per if.</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class TimeZoneAwareInstantSerializer extends JsonSerializer<Instant> {

  private final DateTimeFormatter formatter;

  /**
   * Initializes serializer with configured DateTimeFormatter.
   *
   * @param formatter configured ISO-8601 formatter
   */
  public TimeZoneAwareInstantSerializer(final DateTimeFormatter formatter) {
    this.formatter = formatter;
  }

  /** {@inheritDoc} */
  @Override
  public void serialize(
      final Instant value,
      final JsonGenerator gen,
      final SerializerProvider serializers) throws IOException {
    if (Objects.isNull(value)) {
      gen.writeNull();
      return;
    }
    final ZoneId activeZone = TimeZoneContextHolder.getTimeZone();
    final String formatted = formatter.format(value.atZone(activeZone));
    gen.writeString(formatted);
  }
}

