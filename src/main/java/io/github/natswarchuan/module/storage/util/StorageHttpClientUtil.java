package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.constant.StorageSignatureConstant;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java HTTP client transport utility reusing a shared thread-safe {@code HttpClient} for S3
 * presigned URL GET/PUT operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Slf4j
public final class StorageHttpClientUtil {

  private StorageHttpClientUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes a direct HTTP GET request against a presigned URL and returns response bytes.
   *
   * @param presignedGetUrl fully signed S3 GET URL
   * @param fileIdentifier logical file identifier for error diagnostics
   * @return raw object bytes
   * @throws StorageException when HTTP transport fails
   */
  public static byte[] executePresignedGet(
      final String presignedGetUrl, final String fileIdentifier) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder().uri(URI.create(presignedGetUrl)).GET().build();
      final HttpResponse<byte[]> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.ofByteArray());
      return response.body();
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new StorageException(CommonConstant.STR_DOWNLOAD, fileIdentifier, ex.getMessage());
    }
  }

  /**
   * Executes a best-effort direct HTTP PUT upload against a presigned URL.
   *
   * @param presignedPutUrl fully signed S3 PUT URL
   * @param contentType payload MIME type
   * @param fileBytes raw payload bytes
   */
  public static void executePresignedPut(
      final String presignedPutUrl, final String contentType, final byte[] fileBytes) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedPutUrl))
              .header(CommonConstant.STR_CONTENT_TYPE, contentType)
              .PUT(HttpRequest.BodyPublishers.ofByteArray(fileBytes))
              .build();
      StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
          request, HttpResponse.BodyHandlers.discarding());
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.warn(CommonConstant.STR_S3_HTTP_DIRECT_UPLOAD_SKIPPED_OR_SIM, ex.getMessage(), ex);
    }
  }
}

