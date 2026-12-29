package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.module.storage.constant.StorageConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for Google Cloud Storage (GCS).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
@Setter
public class GoogleCloudStorageProperties {

  /** Target Google Cloud Storage bucket name. */
  private String bucketName = StorageConstant.DEFAULT_BUCKET_NAME;

  /** Google Cloud Project ID. */
  private String projectId;

  /** Filesystem path to service account credentials JSON or raw inline JSON payload. */
  private String credentialsPath;

  /** Default time-to-live for generated presigned access URLs in seconds. */
  private long presignedUrlTtlSeconds = StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;

  /** Optional GCS API endpoint base URL (defaults to {@code https://storage.googleapis.com}). */
  private String endpointBaseUrl =
      io.github.natswarchuan.module.storage.constant.StorageConstant.DEFAULT_GCS_ENDPOINT_URL;

  /** Optional OAuth2 token URI override (defaults to service account JSON {@code token_uri}). */
  private String tokenUriOverride;
}

