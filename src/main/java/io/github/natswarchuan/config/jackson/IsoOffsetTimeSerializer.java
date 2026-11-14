package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import java.time.OffsetTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Enterprise ISO-8601 Serializer for {@link OffsetTime}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class IsoOffsetTimeSerializer extends JsonSerializer<OffsetTime> {

  private final DateTimeFormatter formatter;

  /**
   * Initializes serializer with configured formatter.
   *
   * @param formatter configured ISO-8601 formatter
   */
  public IsoOffsetTimeSerializer(final DateTimeFormatter formatter) {
    this.formatter = formatter;
  }

  /** {@inheritDoc} */
  @Override
  public void serialize(
      final OffsetTime value,
      final JsonGenerator gen,
      final SerializerProvider serializers) throws IOException {
    if (Objects.isNull(value)) {
      gen.writeNull();
      return;
    }
    gen.writeString(formatter.format(value));
  }
}

