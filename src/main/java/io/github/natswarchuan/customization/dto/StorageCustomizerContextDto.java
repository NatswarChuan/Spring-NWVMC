package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context DTO for File Storage Subsystem Customization SPI.
 *
 * <p>Enables implementors to programmatically configure storage provider selection,
 * bucket overrides, presigned URL policies, and custom storage metadata.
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
@Schema(description = "File Storage Subsystem Customization Context")
public class StorageCustomizerContextDto {

  @Schema(description = "Storage provider type (LOCAL, S3, GCS)", example = "LOCAL")
  private String providerType;

  @Schema(description = "Target bucket name or root directory", example = "my-company-storage")
  private String bucketOrBaseDir;

  @Schema(description = "AWS or Cloud region", example = "us-east-1")
  private String region;

  @Schema(description = "Custom endpoint URL", example = "http://minio.internal:9000")
  private String customEndpoint;

  @Schema(description = "Maximum allowed upload size in bytes", example = "52428800")
  private Long maxFileSizeBytes;

  @Schema(description = "Default presigned URL TTL in seconds", example = "900")
  private Long presignedUrlTtlSeconds;

  @Schema(description = "Global custom metadata tags attached to all stored files")
  private Map<String, String> defaultMetadata;
}

