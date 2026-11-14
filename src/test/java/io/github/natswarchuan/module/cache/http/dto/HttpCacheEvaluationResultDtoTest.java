package io.github.natswarchuan.module.cache.http.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link HttpCacheEvaluationResultDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class HttpCacheEvaluationResultDtoTest {

  @Test
  @DisplayName("Should verify Builder, Getters, and Setters for HttpCacheEvaluationResultDto")
  void shouldVerifyBuilderAndGetters() {
    final HttpCacheEvaluationResultDto dto = HttpCacheEvaluationResultDto.builder()
        .notModified(true)
        .eTag("W/\"12345\"")
        .cacheControl("public, max-age=60")
        .build();

    assertThat(dto.isNotModified()).isTrue();
    assertThat(dto.getETag()).isEqualTo("W/\"12345\"");
    assertThat(dto.getCacheControl()).isEqualTo("public, max-age=60");

    final HttpCacheEvaluationResultDto copy = dto.toBuilder()
        .notModified(false)
        .build();
    assertThat(copy.isNotModified()).isFalse();

    final HttpCacheEvaluationResultDto empty = new HttpCacheEvaluationResultDto();
    empty.setETag("W/\"abc\"");
    assertThat(empty.getETag()).isEqualTo("W/\"abc\"");
  }
}

