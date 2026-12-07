package io.github.natswarchuan.module.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable parameter object carrying AWS SigV4 presigned URL generation attributes.
 *
 * <p>Keeps signing helper method signatures within SonarQube parameter limits.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresignedUrlSigningRequestDto {

  /** S3 target host domain or endpoint authority. */
  private String host;

  /** Bucket and object key URI path. */
  private String resourcePath;

  /** AWS access key identifier. */
  private String accessKey;

  /** AWS secret access key. */
  private String secretKey;

  /** Target AWS region identifier. */
  private String region;

  /** HTTP method verb (GET or PUT). */
  private String httpMethod;

  /** Presigned URL expiration TTL duration in seconds. */
  private long expirationSeconds;

  /** Optional explicit scheme prefix ({@code http://} or {@code https://}). */
  private String scheme;
}

