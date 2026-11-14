package io.github.natswarchuan.module.schema.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying PropertySchemaDto and EntityJsonSchemaDto builders and immutability.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class SchemaDtoTest {

  @Test
  @DisplayName("Should build PropertySchemaDto properly")
  void shouldBuildPropertySchemaDto() {
    final PropertySchemaDto dto = PropertySchemaDto.builder()
        .type("string")
        .format("uuid")
        .description("Unique record identifier")
        .example("0194e1a0-0000-7000-8000-000000000001")
        .build();

    assertThat(dto.getType()).isEqualTo("string");
    assertThat(dto.getFormat()).isEqualTo("uuid");
    assertThat(dto.getDescription()).isEqualTo("Unique record identifier");
    assertThat(dto.getExample()).isEqualTo("0194e1a0-0000-7000-8000-000000000001");

    final PropertySchemaDto mutated = dto.toBuilder().format("date-time").build();
    assertThat(mutated.getFormat()).isEqualTo("date-time");
  }

  @Test
  @DisplayName("Should build EntityJsonSchemaDto properly")
  void shouldBuildEntityJsonSchemaDto() {
    final PropertySchemaDto prop = PropertySchemaDto.builder()
        .type("string")
        .build();

    final EntityJsonSchemaDto schema = EntityJsonSchemaDto.builder()
        .schema("http://json-schema.org/draft-07/schema#")
        .title("Student")
        .type("object")
        .properties(Map.of("fullName", prop))
        .required(List.of("fullName"))
        .build();

    assertThat(schema.getSchema()).isEqualTo("http://json-schema.org/draft-07/schema#");
    assertThat(schema.getTitle()).isEqualTo("Student");
    assertThat(schema.getType()).isEqualTo("object");
    assertThat(schema.getProperties()).containsKey("fullName");
    assertThat(schema.getRequired()).containsExactly("fullName");

    final EntityJsonSchemaDto mutated = schema.toBuilder().title("Teacher").build();
    assertThat(mutated.getTitle()).isEqualTo("Teacher");
  }
}

