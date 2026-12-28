package io.github.natswarchuan.module.storage.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating canonical components used to build an AWS SigV4 string-to-sign.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class SigV4StringToSignDto {

  /** HTTP method verb ({@code GET}, {@code PUT}, {@code DELETE}, {@code HEAD}). */
  private final String httpMethod;

  /** Target endpoint hostname. */
  private final String host;

  /** Normalized canonical URI path. */
  private final String canonicalUri;

  /** Signed query parameter prefix string. */
  private final String queryPrefix;

  /** ISO-8601 basic UTC AMZ timestamp. */
  private final String amzDate;

  /** Full AWS SigV4 credential scope string. */
  private final String credentialScope;
}
