package io.github.natswarchuan.module.storage.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object representing the persistent outcome of a file upload operation.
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
@Schema(description = "Persistent file upload outcome descriptor")
public class FileUploadResultDto {

  @Schema(description = "Unique UUIDv7 file identifier", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileId;

  @Schema(description = "Sanitized stored file name", example = "report-0192f0a1.pdf")
  private String storedFileName;

  @Schema(description = "Original uploaded file name", example = "report.pdf")
  private String originalFileName;

  @Schema(description = "Direct download or public URL", example = "/api/v1/storage/download/0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String downloadUrl;

  @Schema(description = "Storage path within provider or bucket", example = "documents/2026/report-0192f0a1.pdf")
  private String storagePath;

  @Schema(description = "Storage provider type", example = "LOCAL")
  private String provider;

  @Schema(description = "MIME content type", example = "application/pdf")
  private String contentType;

  @Schema(description = "Persisted size in bytes", example = "1048576")
  private long sizeBytes;

  @Schema(description = "SHA-256 checksum or provider ETag", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
  private String checksumSha256;

  @Schema(description = "Custom metadata key-value tags")
  private Map<String, String> metadata;

  @Schema(description = "Timestamp when the file was stored")
  private LocalDateTime uploadedAt;
}

