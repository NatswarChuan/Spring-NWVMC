package io.github.natswarchuan.module.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable credential scope descriptor for AWS SigV4 signing key derivation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SigV4SigningScopeDto {

  /** Short UTC date stamp ({@code yyyyMMdd}). */
  private String dateStamp;

  /** AWS region identifier (e.g. {@code us-east-1}). */
  private String regionName;

  /** AWS target service name (e.g. {@code s3}). */
  private String serviceName;
}

