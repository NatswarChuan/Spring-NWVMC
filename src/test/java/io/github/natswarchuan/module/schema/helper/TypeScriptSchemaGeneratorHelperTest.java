package io.github.natswarchuan.module.schema.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.schema.dto.EntityJsonSchemaDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying TypeScriptSchemaGeneratorHelper functionality.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class TypeScriptSchemaGeneratorHelperTest {

  private TypeScriptSchemaGeneratorHelper generatorHelper;

  @BeforeEach
  void setUp() {
    generatorHelper = new TypeScriptSchemaGeneratorHelper();
  }

  @Test
  @DisplayName("Should generate TypeScript interface definition properly")
  void shouldGenerateTypeScriptDefinition() {
    final String ts = generatorHelper.generateTypeScriptDefinition(SampleStudentEntity.class);

    assertThat(ts).isNotNull();
    assertThat(ts).contains("export interface SampleStudentEntity {");
    assertThat(ts).contains("id?: string;");
    assertThat(ts).contains("studentName?: string;");
    assertThat(ts).contains("grade?: number;");
    assertThat(ts).contains("tuitionFee?: number;");
    assertThat(ts).contains("active?: boolean;");
    assertThat(ts).contains("enrollmentDate?: string;");
    assertThat(ts).contains("lastLoginAt?: string;");
    assertThat(ts).contains("tags?: Array<any>;");
    assertThat(ts).endsWith("}\n");
  }

  @Test
  @DisplayName("Should return empty string for null entity class")
  void shouldReturnEmptyForNull() {
    final String ts = generatorHelper.generateTypeScriptDefinition(null);
    assertThat(ts).isEmpty();
  }

  @Test
  @DisplayName("Should generate valid JSON Schema draft-07 properly")
  void shouldGenerateJsonSchema() {
    final EntityJsonSchemaDto schema = generatorHelper.generateJsonSchema(SampleStudentEntity.class);

    assertThat(schema).isNotNull();
    assertThat(schema.getSchema()).isEqualTo("http://json-schema.org/draft-07/schema#");
    assertThat(schema.getTitle()).isEqualTo("SampleStudentEntity");
    assertThat(schema.getType()).isEqualTo("object");
    assertThat(schema.getProperties()).containsKey("id");
    assertThat(schema.getProperties()).containsKey("studentName");
    assertThat(schema.getProperties()).containsKey("grade");
    assertThat(schema.getProperties()).containsKey("active");

    assertThat(schema.getRequired()).contains("id", "studentName", "grade");
    assertThat(schema.getProperties().get("id").getFormat()).isEqualTo("uuid");
    assertThat(schema.getProperties().get("enrollmentDate").getFormat()).isEqualTo("date-time");
  }

  @Test
  @DisplayName("Should handle primitive numeric types mapping")
  void shouldHandlePrimitiveNumericTypes() {
    assertThat(generatorHelper.isNumericType(int.class)).isTrue();
    assertThat(generatorHelper.isNumericType(long.class)).isTrue();
    assertThat(generatorHelper.isNumericType(double.class)).isTrue();
    assertThat(generatorHelper.isNumericType(String.class)).isFalse();

    assertThat(generatorHelper.isBooleanType(boolean.class)).isTrue();
    assertThat(generatorHelper.isBooleanType(Boolean.class)).isTrue();
    assertThat(generatorHelper.isBooleanType(String.class)).isFalse();
  }
}

