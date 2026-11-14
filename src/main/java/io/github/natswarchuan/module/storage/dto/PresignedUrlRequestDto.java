package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object requesting generation of a presigned upload or download URL.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Presigned URL generation request parameters")
public class PresignedUrlRequestDto {

  @Schema(description = "File identifier or target storage key", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileIdentifier;

  @Schema(description = "HTTP method (GET for download, PUT for direct upload)", example = "GET")
  private String httpMethod;

  @Schema(description = "Expiration duration in seconds (default: 900)", example = "900")
  private long expirationSeconds;

  @Schema(description = "MIME content type expected for uploads", example = "application/pdf")
  private String contentType;
}

