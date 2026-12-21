package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.constant.StorageSignatureConstant;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java HTTP client transport utility reusing a shared thread-safe {@code HttpClient} for S3
 * presigned URL PUT, GET, DELETE, and HEAD operations with strict non-2xx fail-fast enforcement.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-14
 */
@Slf4j
public final class StorageHttpClientUtil {

  private StorageHttpClientUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes a direct HTTP GET request against a presigned URL and fails fast on 404 or non-2xx.
   *
   * @param presignedGetUrl fully signed S3 GET URL
   * @param fileIdentifier logical file identifier for error diagnostics
   * @return raw object bytes
   * @throws StorageFileNotFoundException when remote storage returns 404
   * @throws StorageException when HTTP status &gt;= 300 or transport fails
   */
  public static byte[] executePresignedGet(
      final String presignedGetUrl, final String fileIdentifier) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder().uri(URI.create(presignedGetUrl)).GET().build();
      final HttpResponse<byte[]> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.ofByteArray());
      final int status = response.statusCode();
      if (status == StandardHttpStatus.NOT_FOUND.value()) {
        throw new StorageFileNotFoundException(fileIdentifier);
      }
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, CommonConstant.HTTP_METHOD_GET, status, fileIdentifier);
        throw new StorageException(
            CommonConstant.STR_DOWNLOAD,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      return response.body();
    } catch (final StorageFileNotFoundException notFoundEx) {
      throw notFoundEx;
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, CommonConstant.HTTP_METHOD_GET, CommonConstant.ZERO, fileIdentifier, ex);
      throw new StorageException(CommonConstant.STR_DOWNLOAD, fileIdentifier, ex.getMessage());
    }
  }

  /**
   * Executes a strict HTTP PUT upload against a presigned URL, failing fast on HTTP &gt;= 300 or
   * transport errors.
   *
   * @param presignedPutUrl fully signed S3 PUT URL
   * @param contentType payload MIME type
   * @param fileBytes raw payload bytes
   * @throws StorageException when remote storage rejects the upload or network fails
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
      final HttpResponse<Void> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.discarding());
      final int status = response.statusCode();
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        log.error(
            StorageConstant.LOG_S3_HTTP_CALL_FAILED,
            CommonConstant.HTTP_METHOD_PUT,
            status,
            stripUrlQueryForLog(presignedPutUrl));
        throw new StorageException(
            CommonConstant.STR_UPLOAD,
            CommonConstant.STR_REQUEST_DTO,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(
          StorageConstant.LOG_S3_HTTP_CALL_FAILED,
          CommonConstant.HTTP_METHOD_PUT,
          CommonConstant.ZERO,
          stripUrlQueryForLog(presignedPutUrl),
          ex);
      throw new StorageException(CommonConstant.STR_UPLOAD, CommonConstant.STR_REQUEST_DTO, ex.getMessage());
    }
  }

  /**
   * Executes a direct HTTP DELETE request against a presigned S3 URL.
   *
   * @param presignedDeleteUrl fully signed S3 DELETE URL
   * @param fileIdentifier object identifier
   * @return {@code true} if deleted (2xx), {@code false} when object was absent (404)
   * @throws StorageException when status &gt;= 300 (other than 404) or transport fails
   */
  public static boolean executePresignedDelete(
      final String presignedDeleteUrl, final String fileIdentifier) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder().uri(URI.create(presignedDeleteUrl)).DELETE().build();
      final HttpResponse<Void> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.discarding());
      final int status = response.statusCode();
      if (status == StandardHttpStatus.NOT_FOUND.value()) {
        return false;
      }
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, CommonConstant.HTTP_METHOD_DELETE, status, fileIdentifier);
        throw new StorageException(
            CommonConstant.STR_DELETE_2,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      return true;
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, CommonConstant.HTTP_METHOD_DELETE, CommonConstant.ZERO, fileIdentifier, ex);
      throw new StorageException(CommonConstant.STR_DELETE_2, fileIdentifier, ex.getMessage());
    }
  }

  /**
   * Executes an HTTP HEAD probe against a presigned S3 URL and resolves existence/metadata.
   *
   * @param presignedHeadUrl fully signed S3 HEAD URL
   * @param fileIdentifier object identifier
   * @param storagePath logical bucket/key path
   * @return populated {@link Optional} containing {@link FileMetadataDto}, or empty when 404
   * @throws StorageException on unexpected non-2xx/404 status or transport errors
   */
  public static Optional<FileMetadataDto> executePresignedHead(
      final String presignedHeadUrl, final String fileIdentifier, final String storagePath) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedHeadUrl))
              .method(StorageConstant.HTTP_METHOD_HEAD, HttpRequest.BodyPublishers.noBody())
              .build();
      final HttpResponse<Void> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.discarding());
      final int status = response.statusCode();
      if (status == StandardHttpStatus.NOT_FOUND.value()) {
        return Optional.empty();
      }
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, StorageConstant.HTTP_METHOD_HEAD, status, fileIdentifier);
        throw new StorageException(
            CommonConstant.METHOD_GET_METADATA,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      final long size = response.headers().firstValueAsLong(StorageConstant.HEADER_CONTENT_LENGTH)
          .orElse(CommonConstant.ZERO_LONG);
      final String contentType = response.headers().firstValue(StorageConstant.HEADER_CONTENT_TYPE)
          .orElse(StorageConstant.DEFAULT_CONTENT_TYPE);
      return Optional.of(
          FileMetadataDto.builder()
              .fileId(fileIdentifier)
              .fileName(fileIdentifier)
              .provider(StorageConstant.PROVIDER_S3)
              .storagePath(storagePath)
              .contentType(contentType)
              .sizeBytes(size)
              .lastModified(LocalDateTime.now())
              .build());
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, StorageConstant.HTTP_METHOD_HEAD, CommonConstant.ZERO, fileIdentifier, ex);
      throw new StorageException(CommonConstant.METHOD_GET_METADATA, fileIdentifier, ex.getMessage());
    }
  }

  /**
   * Strips query parameters (such as {@code X-Amz-Signature} and {@code X-Amz-Credential}) from
   * presigned URLs before writing diagnostic error logs.
   *
   * @param rawUrl signed or unsigned target URL
   * @return scheme, authority, and path without query or fragment segments
   */
  public static String stripUrlQueryForLog(final String rawUrl) {
    if (java.util.Objects.isNull(rawUrl)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int queryIndex = rawUrl.indexOf(StorageConstant.QUERY_STRING_DELIMITER);
    if (queryIndex >= CommonConstant.ZERO) {
      return rawUrl.substring(CommonConstant.ZERO, queryIndex);
    }
    return rawUrl;
  }
}

