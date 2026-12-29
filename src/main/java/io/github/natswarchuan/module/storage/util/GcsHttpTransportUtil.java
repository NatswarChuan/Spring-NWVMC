package io.github.natswarchuan.module.storage.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.GoogleCloudStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/**
 * Pure-Java JDK {@link HttpClient} helper utilities for Google Cloud Storage JSON API v1
 * requests (upload, download, metadata, delete) with zero external Google Cloud SDK bloat.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class GcsHttpTransportUtil {

  private GcsHttpTransportUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a fail-closed {@link HttpClient} with timeout and no redirects. */
  public static HttpClient createClient() {
    return HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();
  }

  /** Creates a pre-configured authorized {@link HttpRequest.Builder} with Bearer token &amp; timeout. */
  public static HttpRequest.Builder authorizedRequest(final URI uri, final String bearerToken) {
    return HttpRequest.newBuilder()
        .uri(uri)
        .timeout(Duration.ofSeconds(StorageConstant.DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS))
        .header(StorageConstant.HEADER_AUTHORIZATION, StorageConstant.BEARER_PREFIX + bearerToken);
  }

  /** Resolves configured GCS API base URL without trailing slash. */
  public static String resolveEndpointBase(final GoogleCloudStorageProperties gcs) {
    if (Objects.isNull(gcs)) {
      return StorageConstant.DEFAULT_GCS_ENDPOINT_URL;
    }
    final String raw = gcs.getEndpointBaseUrl();
    if (Objects.isNull(raw)) {
      return StorageConstant.DEFAULT_GCS_ENDPOINT_URL;
    }
    if (raw.isBlank()) {
      return StorageConstant.DEFAULT_GCS_ENDPOINT_URL;
    }
    return GcsSignedUrlV4Util.stripTrailingSlash(raw.trim());
  }

  /** Builds GCS JSON API v1 upload URI for multipart-free simple media upload. */
  public static URI buildUploadUri(
      final GoogleCloudStorageProperties gcs, final String objectKey) {
    final String base = resolveEndpointBase(gcs);
    final String encodedBucket = GcsSignedUrlV4Util.urlEncode(gcs.getBucketName());
    final String encodedName = GcsSignedUrlV4Util.urlEncode(objectKey);
    return URI.create(
        base
            + StorageConstant.GCS_UPLOAD_PATH_PREFIX
            + encodedBucket
            + StorageConstant.GCS_UPLOAD_QUERY
            + encodedName);
  }

  /** Builds GCS JSON API v1 object URI for GET/DELETE/HEAD operations. */
  public static URI buildObjectUri(
      final GoogleCloudStorageProperties gcs, final String objectKey, final boolean mediaAlt) {
    final String base = resolveEndpointBase(gcs);
    final String encodedBucket = GcsSignedUrlV4Util.urlEncode(gcs.getBucketName());
    final String encodedName = GcsSignedUrlV4Util.urlEncode(objectKey);
    String suffix = CommonConstant.EMPTY_STRING;
    if (mediaAlt) {
      suffix = StorageConstant.GCS_OBJECT_MEDIA_QUERY;
    }
    return URI.create(
        base
            + StorageConstant.GCS_OBJECT_PATH_PREFIX
            + encodedBucket
            + StorageConstant.GCS_OBJECT_SEGMENT
            + encodedName
            + suffix);
  }

  /** Builds an RFC-3986 segment-encoded canonical V4 signed URL path ({@code /bucket/object}). */
  public static String buildCanonicalObjectPath(
      final GoogleCloudStorageProperties gcs, final String objectKey) {
    final String[] segments = objectKey.split(CommonConstant.SLASH_SEPARATOR, CommonConstant.NEGATIVE_ONE);
    final StringBuilder path =
        new StringBuilder()
            .append(CommonConstant.SLASH_SEPARATOR)
            .append(GcsSignedUrlV4Util.urlEncode(gcs.getBucketName()));
    for (final String segment : segments) {
      path.append(CommonConstant.SLASH_SEPARATOR).append(GcsSignedUrlV4Util.urlEncode(segment));
    }
    return path.toString();
  }

  /** Fails on non-2xx GCS HTTP responses. */
  public static void assertSuccess(final int status, final String op, final String key) {
    if (status < StorageConstant.HTTP_STATUS_OK_MIN) {
      throw new StorageException(op, key, String.valueOf(status));
    }
    if (status >= StorageConstant.HTTP_STATUS_REDIRECT_MIN) {
      throw new StorageException(op, key, String.valueOf(status));
    }
  }

  /** Parses GCS JSON API object metadata response into {@link FileMetadataDto}. */
  public static FileMetadataDto parseMetadata(final String key, final String json) {
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      final JsonNode node = mapper.readTree(json);
      return FileMetadataDto.builder()
          .fileId(key)
          .fileName(node.path(StorageConstant.GCS_META_NAME).asText(key))
          .provider(StorageConstant.PROVIDER_GCS)
          .storagePath(key)
          .contentType(
              node.path(StorageConstant.GCS_META_CONTENT_TYPE)
                  .asText(StorageConstant.DEFAULT_CONTENT_TYPE))
          .sizeBytes(node.path(StorageConstant.GCS_META_SIZE).asLong(CommonConstant.ZERO_LONG))
          .build();
    } catch (final Exception ex) {
      throw new StorageException(CommonConstant.METHOD_GET_METADATA, key, ex.getMessage());
    }
  }

  /** Executes a bearer-authenticated HTTP request reading bytes bounded to {@code maxBytes}. */
  public static HttpResponse<byte[]> sendBoundedBytes(
      final HttpRequest request, final long maxBytes, final String key) {
    try (HttpClient client = createClient()) {
      final HttpResponse<java.io.InputStream> streamResp =
          client.send(request, HttpResponse.BodyHandlers.ofInputStream());
      final byte[] payload =
          readResponseStreamBounded(streamResp.statusCode(), streamResp.body(), maxBytes, key);
      return new io.github.natswarchuan.module.storage.dto.BoundedByteHttpResponseDto(
          streamResp, payload);
    } catch (final StorageException storageEx) {
      throw storageEx;
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new StorageException(
          CommonConstant.STR_DOWNLOAD,
          key,
          StorageHttpClientUtil.redactSignedQueryTokens(ex.getMessage()));
    } catch (final Exception ex) {
      throw new StorageException(
          CommonConstant.STR_DOWNLOAD,
          key,
          StorageHttpClientUtil.redactSignedQueryTokens(ex.getMessage()));
    }
  }

  /** Reads stream payload respecting {@code maxBytes} only on 2xx responses. */
  public static byte[] readResponseStreamBounded(
      final int statusCode,
      final java.io.InputStream body,
      final long maxBytes,
      final String key) {
    if (Objects.isNull(body)) {
      return new byte[CommonConstant.ZERO];
    }
    if (statusCode < StorageConstant.HTTP_STATUS_OK_MIN) {
      closeStreamQuietly(body);
      return new byte[CommonConstant.ZERO];
    }
    if (statusCode >= StorageConstant.HTTP_STATUS_REDIRECT_MIN) {
      closeStreamQuietly(body);
      return new byte[CommonConstant.ZERO];
    }
    return LocalDiskFileUtil.readBoundedStreamBytes(body, maxBytes, key);
  }

  /** Closes an HTTP response stream without masking primary errors. */
  public static void closeStreamQuietly(final java.io.InputStream stream) {
    try {
      stream.close();
    } catch (final Exception ignored) {
      // Ignored on non-2xx cleanup
    }
  }

  /** Executes a bearer-authenticated HTTP request returning raw byte response. */
  public static HttpResponse<byte[]> sendBytes(
      final HttpRequest request, final String op, final String key) {
    return sendBoundedBytes(request, StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES, key);
  }

  /** Executes a bearer-authenticated HTTP request returning UTF-8 text response. */
  public static HttpResponse<String> sendText(
      final HttpRequest request, final String op, final String key) {
    try (HttpClient client = createClient()) {
      return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new StorageException(op, key, StorageHttpClientUtil.redactSignedQueryTokens(ex.getMessage()));
    } catch (final Exception ex) {
      throw new StorageException(op, key, StorageHttpClientUtil.redactSignedQueryTokens(ex.getMessage()));
    }
  }
}
