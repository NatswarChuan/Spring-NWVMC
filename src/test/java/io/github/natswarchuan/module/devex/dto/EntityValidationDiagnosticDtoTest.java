package io.github.natswarchuan.module.devex.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link EntityValidationDiagnosticDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class EntityValidationDiagnosticDtoTest {

  @Test
  @DisplayName("Should verify Builder, Getters, and Setters for EntityValidationDiagnosticDto")
  void shouldVerifyBuilderAndGetters() {
    final EntityValidationDiagnosticDto dto = EntityValidationDiagnosticDto.builder()
        .entityName("Product")
        .hasIdAnnotation(true)
        .hasDefaultConstructor(true)
        .primaryKeyFieldName("id")
        .fullyCompliant(true)
        .recommendedFix("All checks passed")
        .build();

    assertThat(dto.getEntityName()).isEqualTo("Product");
    assertThat(dto.isHasIdAnnotation()).isTrue();
    assertThat(dto.isHasDefaultConstructor()).isTrue();
    assertThat(dto.getPrimaryKeyFieldName()).isEqualTo("id");
    assertThat(dto.isFullyCompliant()).isTrue();
    assertThat(dto.getRecommendedFix()).isEqualTo("All checks passed");

    final EntityValidationDiagnosticDto copy = dto.toBuilder()
        .fullyCompliant(false)
        .build();
    assertThat(copy.isFullyCompliant()).isFalse();

    final EntityValidationDiagnosticDto empty = new EntityValidationDiagnosticDto();
    empty.setEntityName("Order");
    assertThat(empty.getEntityName()).isEqualTo("Order");
  }
}

