package io.github.natswarchuan.module.schema.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object representing the Draft-07 JSON Schema of an entity.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class EntityJsonSchemaDto {

  /** Draft-07 JSON Schema specification URL. */
  @JsonProperty("$schema")
  private String schema;

  /** Title of the schema (typically the Entity class simple name). */
  private String title;

  /** JSON Schema root data type (always "object"). */
  private String type;

  /** Map of property names to property schema descriptors. */
  private Map<String, PropertySchemaDto> properties;

  /** List of property names that are mandatory/required. */
  private List<String> required;
}

