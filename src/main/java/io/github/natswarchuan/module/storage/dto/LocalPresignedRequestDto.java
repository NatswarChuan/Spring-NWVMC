package io.github.natswarchuan.module.storage.dto;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying local presigned URL generation attributes.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class LocalPresignedRequestDto {

  /** Active storage configuration properties. */
  private final FileStorageProperties properties;

  /** Unique identifier of the stored local file. */
  private final String fileIdentifier;

  /** Requested expiration lifetime in seconds. */
  private final long requestedTtlSeconds;

  /** Requested HTTP method verb ({@code GET} or {@code PUT}). */
  private final String requestedMethod;
}
