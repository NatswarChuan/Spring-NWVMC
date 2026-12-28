package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.constant.StorageSignatureConstant;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java HTTP client transport utility reusing a shared redirect-free {@code HttpClient} for S3
 * presigned URL operations with explicit timeouts, bounded download caps, and query redaction.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-14
 */
@Slf4j
public final class StorageHttpClientUtil {

  private StorageHttpClientUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Executes a bounded HTTP GET against a presigned URL failing fast on 404 or non-2xx. */
  public static byte[] executePresignedGet(
      final String presignedGetUrl, final String fileIdentifier) {
    return executePresignedGet(
        presignedGetUrl, fileIdentifier, StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES);
  }

  /** Executes a bounded HTTP GET against a presigned URL capped at {@code maxBytes}. */
  public static byte[] executePresignedGet(
      final String presignedGetUrl, final String fileIdentifier, final long maxBytes) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedGetUrl))
              .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
              .GET()
              .build();
      final HttpResponse<InputStream> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.ofInputStream());
      final int status = response.statusCode();
      if (status == StandardHttpStatus.NOT_FOUND.value()) {
        closeQuietly(response.body());
        throw new StorageFileNotFoundException(fileIdentifier);
      }
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        closeQuietly(response.body());
        log.error(
            StorageConstant.LOG_S3_HTTP_CALL_FAILED,
            CommonConstant.HTTP_METHOD_GET,
            status,
            fileIdentifier);
        throw new StorageException(
            CommonConstant.STR_DOWNLOAD,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      return LocalDiskFileUtil.readBoundedStreamBytes(response.body(), maxBytes, fileIdentifier);
    } catch (final StorageFileNotFoundException notFoundEx) {
      throw notFoundEx;
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      return throwRedactedError(CommonConstant.STR_DOWNLOAD, fileIdentifier, ex);
    }
  }

  /** Executes a strict HTTP PUT upload against a presigned URL with timeout and redaction. */
  public static void executePresignedPut(
      final String presignedPutUrl, final String contentType, final byte[] fileBytes) {
    final String safeTarget = stripUrlQueryForLog(presignedPutUrl);
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedPutUrl))
              .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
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
            safeTarget);
        throw new StorageException(
            CommonConstant.STR_UPLOAD,
            CommonConstant.STR_REQUEST_DTO,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      throwRedactedError(CommonConstant.STR_UPLOAD, safeTarget, ex);
    }
  }

  /** Executes a direct HTTP DELETE request against a presigned S3 URL. */
  public static boolean executePresignedDelete(
      final String presignedDeleteUrl, final String fileIdentifier) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedDeleteUrl))
              .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
              .DELETE()
              .build();
      final HttpResponse<Void> response =
          StorageSignatureConstant.SHARED_HTTP_CLIENT.send(
              request, HttpResponse.BodyHandlers.discarding());
      final int status = response.statusCode();
      if (status == StandardHttpStatus.NOT_FOUND.value()) {
        return false;
      }
      if (status >= ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START) {
        log.error(
            StorageConstant.LOG_S3_HTTP_CALL_FAILED,
            CommonConstant.HTTP_METHOD_DELETE,
            status,
            fileIdentifier);
        throw new StorageException(
            CommonConstant.STR_DELETE_2,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      return true;
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      throwRedactedError(CommonConstant.STR_DELETE_2, fileIdentifier, ex);
      return false;
    }
  }

  /** Executes an HTTP HEAD probe against a presigned S3 URL and resolves existence/metadata. */
  public static Optional<FileMetadataDto> executePresignedHead(
      final String presignedHeadUrl, final String fileIdentifier, final String storagePath) {
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(presignedHeadUrl))
              .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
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
        log.error(
            StorageConstant.LOG_S3_HTTP_CALL_FAILED,
            StorageConstant.HTTP_METHOD_HEAD,
            status,
            fileIdentifier);
        throw new StorageException(
            CommonConstant.METHOD_GET_METADATA,
            fileIdentifier,
            StorageConstant.ERR_S3_HTTP_STATUS + status);
      }
      return Optional.of(buildHeadMetadataDto(response, fileIdentifier, storagePath));
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final Exception ex) {
      throwRedactedError(CommonConstant.METHOD_GET_METADATA, fileIdentifier, ex);
      return Optional.empty();
    }
  }

  /** Builds a {@link FileMetadataDto} from HTTP HEAD response headers. */
  public static FileMetadataDto buildHeadMetadataDto(
      final HttpResponse<Void> response, final String fileIdentifier, final String storagePath) {
    final long size =
        response
            .headers()
            .firstValueAsLong(StorageConstant.HEADER_CONTENT_LENGTH)
            .orElse(CommonConstant.ZERO_LONG);
    final String contentType =
        response
            .headers()
            .firstValue(StorageConstant.HEADER_CONTENT_TYPE)
            .orElse(StorageConstant.DEFAULT_CONTENT_TYPE);
    return FileMetadataDto.builder()
        .fileId(fileIdentifier)
        .fileName(fileIdentifier)
        .provider(StorageConstant.PROVIDER_S3)
        .storagePath(storagePath)
        .contentType(contentType)
        .sizeBytes(size)
        .lastModified(LocalDateTime.now())
        .build();
  }

  /** Strips query strings (including {@code X-Amz-Signature}) from URLs and exception messages. */
  public static String stripUrlQueryForLog(final String rawUrl) {
    if (Objects.isNull(rawUrl)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int queryIndex = rawUrl.indexOf(StorageConstant.QUERY_STRING_DELIMITER);
    if (queryIndex >= CommonConstant.ZERO) {
      return rawUrl.substring(CommonConstant.ZERO, queryIndex);
    }
    return rawUrl;
  }

  /** Redacts all query string tokens (credentials, security tokens, signatures) from messages. */
  public static String redactSignedQueryTokens(final String rawMessage) {
    if (Objects.isNull(rawMessage)) {
      return CommonConstant.EMPTY_STRING;
    }
    return StorageConstant.PATTERN_URL_QUERY_SEGMENT
        .matcher(rawMessage)
        .replaceAll(StorageConstant.REDACTED_QUERY_MARKER);
  }

  /** Handles transport errors consistently with interrupt preservation and query redaction. */
  public static byte[] throwRedactedError(
      final String operation, final String target, final Exception ex) {
    if (ex instanceof InterruptedException) {
      Thread.currentThread().interrupt();
    }
    final String safeMsg = redactSignedQueryTokens(ex.getMessage());
    log.error(StorageConstant.LOG_S3_HTTP_CALL_FAILED, operation, CommonConstant.ZERO, target);
    throw new StorageException(operation, target, safeMsg);
  }

  /** Closes an HTTP response body stream quietly without masking the primary error. */
  public static void closeQuietly(final InputStream stream) {
    if (Objects.isNull(stream)) {
      return;
    }
    try {
      stream.close();
    } catch (final Exception ignored) {
      log.trace(
          StorageConstant.LOG_S3_HTTP_CALL_FAILED,
          CommonConstant.STR_DOWNLOAD,
          CommonConstant.ZERO,
          redactSignedQueryTokens(ignored.getMessage()));
    }
  }
}
