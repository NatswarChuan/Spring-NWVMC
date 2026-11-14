package io.github.natswarchuan.common.dto;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying {@link EntityHealthStatusDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class EntityHealthStatusDtoTest {

  @Test
  @DisplayName("Should populate and verify EntityHealthStatusDto properties")
  void testEntityHealthStatusDto() {
    final Instant now = Instant.now();
    final EntityHealthStatusDto dto = EntityHealthStatusDto.builder()
        .entityName("Student")
        .basePath("/api/v1/students")
        .status("ACTIVE")
        .totalRecords(150L)
        .virtualThreadsEnabled(true)
        .cacheEnabled(true)
        .cloudEventsEnabled(false)
        .activeCustomizersCount(7)
        .timestamp(now)
        .build();

    assertThat(dto.getEntityName()).isEqualTo("Student");
    assertThat(dto.getBasePath()).isEqualTo("/api/v1/students");
    assertThat(dto.getStatus()).isEqualTo("ACTIVE");
    assertThat(dto.getTotalRecords()).isEqualTo(150L);
    assertThat(dto.isVirtualThreadsEnabled()).isTrue();
    assertThat(dto.isCacheEnabled()).isTrue();
    assertThat(dto.isCloudEventsEnabled()).isFalse();
    assertThat(dto.getActiveCustomizersCount()).isEqualTo(7);
    assertThat(dto.getTimestamp()).isEqualTo(now);
    assertThat(dto.toString()).contains("entityName=Student");

    final EntityHealthStatusDto copy = dto.toBuilder().totalRecords(200L).build();
    assertThat(copy.getTotalRecords()).isEqualTo(200L);

    final EntityHealthStatusDto noArg = new EntityHealthStatusDto();
    assertThat(noArg.getEntityName()).isNull();
  }
}

