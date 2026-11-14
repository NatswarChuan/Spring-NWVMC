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
 * Data transfer object describing persistent file attributes without retrieving binary content.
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
@Schema(description = "Storage file metadata descriptor")
public class FileMetadataDto {

  @Schema(description = "Unique UUIDv7 file identifier", example = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a")
  private String fileId;

  @Schema(description = "Stored file name", example = "document.pdf")
  private String fileName;

  @Schema(description = "Storage provider type", example = "LOCAL")
  private String provider;

  @Schema(description = "Internal storage path or object key", example = "documents/2026/document.pdf")
  private String storagePath;

  @Schema(description = "MIME content type", example = "application/pdf")
  private String contentType;

  @Schema(description = "File size in bytes", example = "2048")
  private long sizeBytes;

  @Schema(description = "ETag or SHA-256 checksum", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
  private String checksumSha256;

  @Schema(description = "Last modified timestamp")
  private LocalDateTime lastModified;

  @Schema(description = "Arbitrary user-defined metadata key-value pairs")
  private Map<String, String> metadata;
}

