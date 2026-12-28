package io.github.natswarchuan.module.storage.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Thread-safe pre-compiled formatters and shared HTTP client constants for AWS SigV4 storage.
 *
 * <p>Eliminates per-request {@link DateTimeFormatter} compilation and {@link HttpClient} thread-pool
 * allocation leaks under high load.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class StorageSignatureConstant {

  private StorageSignatureConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Connect timeout in seconds for direct S3 HTTP requests. */
  public static final long S3_CONNECT_TIMEOUT_SECONDS = 10L;

  /** Pre-compiled UTC date stamp formatter ({@code yyyyMMdd}). */
  public static final DateTimeFormatter DATE_STAMP_FORMATTER =
      DateTimeFormatter.ofPattern(CommonConstant.STR_YYYY_MMDD).withZone(ZoneOffset.UTC);

  /** Pre-compiled UTC ISO-8601 basic AMZ timestamp formatter ({@code yyyyMMdd'T'HHmmss'Z'}). */
  public static final DateTimeFormatter AMZ_DATE_FORMATTER =
      DateTimeFormatter.ofPattern(CommonConstant.STR_YYYY_MMDD_T_HHMMSS_Z).withZone(ZoneOffset.UTC);

  /** Shared thread-safe HTTP/1.1 client reused across all S3 presigned HTTP operations. */
  public static final HttpClient SHARED_HTTP_CLIENT =
      HttpClient.newBuilder()
          .followRedirects(HttpClient.Redirect.NEVER)
          .connectTimeout(Duration.ofSeconds(S3_CONNECT_TIMEOUT_SECONDS))
          .build();
}

