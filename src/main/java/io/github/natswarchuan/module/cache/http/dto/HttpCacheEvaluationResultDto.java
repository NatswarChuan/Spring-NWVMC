package io.github.natswarchuan.module.cache.http.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Encapsulates the evaluation result of HTTP caching and conditional request headers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "HTTP Cache and ETag conditional validation outcome")
public class HttpCacheEvaluationResultDto {

  @Schema(description = "Whether the response matches the client If-None-Match condition (HTTP 304)", example = "true")
  private boolean notModified;

  @Schema(description = "Computed entity tag (ETag)", example = "W/\"a1b2c3d4e5\"")
  private String eTag;

  @Schema(description = "Formatted Cache-Control header directive", example = "public, max-age=60, must-revalidate")
  private String cacheControl;
}

