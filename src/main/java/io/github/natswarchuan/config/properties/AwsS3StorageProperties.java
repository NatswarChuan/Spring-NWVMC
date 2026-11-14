package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.module.storage.constant.StorageConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for Amazon Web Services S3 and S3-compatible object storage (MinIO, Ceph).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
public class AwsS3StorageProperties {

  /** Target S3 bucket name. */
  private String bucketName = StorageConstant.DEFAULT_BUCKET_NAME;

  /** AWS geographical region (e.g., us-east-1, ap-southeast-1). */
  private String region = StorageConstant.DEFAULT_AWS_REGION;

  /** AWS Access Key ID. */
  private String accessKey;

  /** AWS Secret Access Key. */
  private String secretKey;

  /** Optional custom S3 endpoint URL (for MinIO, LocalStack, or private clouds). */
  private String endpoint;

  /** Whether to enable path-style access URLs instead of virtual-hosted style (recommended for MinIO). */
  private boolean pathStyleAccess = true;

  /** Default time-to-live for generated presigned access URLs in seconds. */
  private long presignedUrlTtlSeconds = StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;
}

