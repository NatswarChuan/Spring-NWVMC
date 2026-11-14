package io.github.natswarchuan.config.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Enterprise ISO-8601 Deserializer for {@link OffsetDateTime}.
 *
 * <p>Parses standard ISO-8601 offset strings (e.g. {@code 2026-11-07T21:30:00.000+07:00} or {@code 2026-11-07T14:30:00.000Z}).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class IsoOffsetDateTimeDeserializer extends JsonDeserializer<OffsetDateTime> {

  /** {@inheritDoc} */
  @Override
  public OffsetDateTime deserialize(
      final JsonParser p,
      final DeserializationContext ctxt) throws IOException {
    final String text = p.getText();
    if (Objects.isNull(text)) {
      return null;
    }
    final String trimmed = text.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return OffsetDateTime.parse(trimmed, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  }
}

