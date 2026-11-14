package io.github.natswarchuan.module.schema.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object representing the schema specification of an individual entity property.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class PropertySchemaDto {

  /** JSON Schema data type (e.g. "string", "number", "boolean", "integer"). */
  private String type;

  /** Semantic data format (e.g. "uuid", "date-time"). */
  private String format;

  /** Human-readable property description. */
  private String description;

  /** Realistic example value for documentation. */
  private String example;
}

