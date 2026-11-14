package io.github.natswarchuan.module.schema.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying SchemaConstant properties and constructor restrictions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class SchemaConstantTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldThrowWhenInstantiated() throws NoSuchMethodException {
    final Constructor<SchemaConstant> constructor = SchemaConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should verify constant values")
  void shouldVerifyConstantValues() {
    assertThat(SchemaConstant.PATH_SCHEMA_TYPESCRIPT).isEqualTo("/schema/typescript");
    assertThat(SchemaConstant.PATH_SCHEMA_JSON).isEqualTo("/schema/json");
    assertThat(SchemaConstant.TS_INTERFACE_PREFIX).isEqualTo("export interface ");
    assertThat(SchemaConstant.JSON_SCHEMA_DRAFT_07).isEqualTo("http://json-schema.org/draft-07/schema#");
    assertThat(SchemaConstant.JSON_TYPE_OBJECT).isEqualTo("object");
  }
}

