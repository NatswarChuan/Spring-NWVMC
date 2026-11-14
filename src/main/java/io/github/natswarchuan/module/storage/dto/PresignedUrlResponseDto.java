package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the generated presigned access URL and its validity window.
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
@Schema(description = "Presigned URL access response container")
public class PresignedUrlResponseDto {

  @Schema(description = "Generated temporary presigned access URL", example = "https://bucket.s3.amazonaws.com/report.pdf?X-Amz-Signature=...")
  private String presignedUrl;

  @Schema(description = "Target file identifier or object key", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileIdentifier;

  @Schema(description = "Permitted HTTP method", example = "GET")
  private String httpMethod;

  @Schema(description = "Exact timestamp when the presigned URL expires")
  private LocalDateTime expiresAt;

  @Schema(description = "Validity duration in seconds", example = "900")
  private long expirationSeconds;
}

