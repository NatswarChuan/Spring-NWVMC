package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.AwsS3StorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlSigningRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless utility constructing AWS S3 object keys, hosts, resource URIs, payload containers,
 * and SigV4 signing descriptors.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class AwsS3RequestBuilderUtil {

  private AwsS3RequestBuilderUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the target S3 endpoint hostname.
   *
   * @param s3Props S3 storage properties
   * @return resolved S3 host name
   */
  /**
   * Resolves URL protocol scheme ({@code http://} or {@code https://}) preserving plain HTTP
   * configured on custom S3 endpoints (e.g., LocalStack or MinIO).
   *
   * @param s3Props S3 storage properties
   * @return scheme prefix ending with {@code ://}
   */
  public static String resolveSchemePrefix(final AwsS3StorageProperties s3Props) {
    final String rawEndpoint = s3Props.getEndpoint();
    if (Objects.isNull(rawEndpoint)) {
      return StorageConstant.PROTOCOL_HTTPS;
    }
    if (rawEndpoint.trim().toLowerCase(Locale.ROOT).startsWith(StorageConstant.PROTOCOL_HTTP)) {
      return StorageConstant.PROTOCOL_HTTP;
    }
    return StorageConstant.PROTOCOL_HTTPS;
  }

  /**
   * Validates that required S3 credentials and bucket properties are populated, failing fast on
   * missing configuration.
   *
   * @param s3Props S3 storage properties
   * @throws StorageConfigurationException when access key, secret key, or bucket name is absent
   */
  public static void assertActiveCredentials(final AwsS3StorageProperties s3Props) {
    if (Objects.isNull(s3Props)) {
      throw new StorageConfigurationException(
          StorageConstant.PROVIDER_S3, CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    if (!hasActiveCredentials(s3Props)) {
      throw new StorageConfigurationException(
          StorageConstant.PROVIDER_S3, StorageConstant.ERR_STORAGE_CONFIG_INVALID);
    }
  }

  public static String resolveHost(final AwsS3StorageProperties s3Props) {
    final String rawEndpoint = s3Props.getEndpoint();
    if (Objects.isNull(rawEndpoint)) {
      return buildDefaultAwsHost(s3Props);
    }
    final String endpoint = rawEndpoint.trim();
    if (endpoint.isEmpty()) {
      return buildDefaultAwsHost(s3Props);
    }
    String withoutScheme =
        endpoint.replaceFirst(
            StorageConstant.REGEX_HTTP_OR_HTTPS_PREFIX, CommonConstant.EMPTY_STRING);
    if (withoutScheme.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      withoutScheme =
          withoutScheme.substring(CommonConstant.ZERO, withoutScheme.length() - CommonConstant.ONE);
    }
    return withoutScheme;
  }

  /**
   * Constructs the standard regional AWS S3 endpoint host matching path-style vs virtual-hosted
   * configuration.
   *
   * @param s3Props S3 storage properties
   * @return default regional S3 host without duplicate bucket segment
   */
  public static String buildDefaultAwsHost(final AwsS3StorageProperties s3Props) {
    if (s3Props.isPathStyleAccess()) {
      return StorageConstant.AWS_S3_HOST_PREFIX
          + s3Props.getRegion()
          + CommonConstant.STR_AMAZONAWS_COM;
    }
    return s3Props.getBucketName()
        + CommonConstant.STR_S3
        + s3Props.getRegion()
        + CommonConstant.STR_AMAZONAWS_COM;
  }

  /**
   * Checks whether non-blank S3 bucket name, AWS access key, and secret key are configured.
   *
   * @param s3Props S3 storage properties
   * @return {@code true} if bucket and credentials are non-blank
   */
  public static boolean hasActiveCredentials(final AwsS3StorageProperties s3Props) {
    if (!hasNonBlankText(s3Props.getBucketName())) {
      return false;
    }
    if (!hasNonBlankText(s3Props.getAccessKey())) {
      return false;
    }
    return hasNonBlankText(s3Props.getSecretKey());
  }

  /**
   * Builds canonical S3 URI resource path from bucket name and object key.
   *
   * @param bucketName bucket name
   * @param objectKey object key
   * @return URI resource path
   */
  /**
   * Builds canonical S3 URI resource path honoring custom endpoint or {@code pathStyleAccess}.
   *
   * @param s3Props S3 storage properties
   * @param objectKey object key
   * @return URI resource path
   */
  public static String buildResourcePath(
      final AwsS3StorageProperties s3Props, final String objectKey) {
    final String rawEndpoint = s3Props.getEndpoint();
    final boolean hasEndpoint = hasNonBlankText(rawEndpoint);
    if (hasEndpoint) {
      return buildResourcePath(s3Props.getBucketName(), objectKey);
    }
    if (s3Props.isPathStyleAccess()) {
      return buildResourcePath(s3Props.getBucketName(), objectKey);
    }
    return CommonConstant.SLASH_SEPARATOR + objectKey;
  }

  /**
   * Checks whether candidate string is non-null and contains non-whitespace characters.
   *
   * @param value candidate string
   * @return {@code true} if non-blank
   */
  public static boolean hasNonBlankText(final String value) {
    if (Objects.isNull(value)) {
      return false;
    }
    return !value.trim().isEmpty();
  }

  public static String buildResourcePath(final String bucketName, final String objectKey) {
    return CommonConstant.SLASH_SEPARATOR + bucketName + CommonConstant.SLASH_SEPARATOR + objectKey;
  }

  /**
   * Builds hierarchical S3 object key combining folder prefix, UUIDv7 file ID, and file name.
   *
   * @param folder optional folder path
   * @param fileId UUIDv7 identifier
   * @param name sanitized file name
   * @return resolved object key
   */
  public static String buildObjectKey(
      final String folder, final String fileId, final String name) {
    final String cleanName = fileId + CommonConstant.UNDERSCORE_SEPARATOR + name;
    if (Objects.isNull(folder)) {
      return cleanName;
    }
    final String trimmed = folder.trim();
    if (trimmed.isEmpty()) {
      return cleanName;
    }
    return trimmed + CommonConstant.SLASH_SEPARATOR + cleanName;
  }

  /**
   * Resolves raw binary content from an upload request descriptor.
   *
   * @param requestDto upload request descriptor
   * @return raw file byte array
   */
  public static byte[] resolveFileBytes(final FileUploadRequestDto requestDto) {
    if (Objects.nonNull(requestDto.getContentBytes())) {
      return requestDto.getContentBytes();
    }
    if (Objects.isNull(requestDto.getContentStream())) {
      return new byte[CommonConstant.ZERO];
    }
    try (final InputStream stream = requestDto.getContentStream()) {
      return stream.readAllBytes();
    } catch (final Exception ex) {
      throw new StorageException(
          CommonConstant.STR_RESOLVE_FILE_BYTES,
          requestDto.getOriginalFileName(),
          ex.getMessage());
    }
  }

  /**
   * Resolves effective presigned URL TTL seconds from request override or configured default.
   *
   * @param s3Props S3 properties
   * @param requestDto presigned URL request
   * @return TTL seconds
   */
  public static long resolveEffectiveTtlSeconds(
      final AwsS3StorageProperties s3Props, final PresignedUrlRequestDto requestDto) {
    if (requestDto.getExpirationSeconds() > CommonConstant.ZERO_LONG) {
      return requestDto.getExpirationSeconds();
    }
    return s3Props.getPresignedUrlTtlSeconds();
  }

  /**
   * Resolves effective HTTP method for presigned S3 requests.
   *
   * @param requestDto presigned URL request
   * @return resolved HTTP method name
   */
  public static String resolveEffectiveHttpMethod(final PresignedUrlRequestDto requestDto) {
    if (Objects.nonNull(requestDto.getHttpMethod())) {
      return requestDto.getHttpMethod();
    }
    return CommonConstant.HTTP_METHOD_GET;
  }

  /**
   * Initializes common AWS SigV4 signing request builder attributes from configuration.
   *
   * @param s3Props S3 storage properties
   * @param host resolved endpoint host
   * @param resourcePath canonical resource path
   * @return pre-populated {@link PresignedUrlSigningRequestDto.PresignedUrlSigningRequestDtoBuilder}
   */
  public static PresignedUrlSigningRequestDto.PresignedUrlSigningRequestDtoBuilder
      buildSigningRequest(
          final AwsS3StorageProperties s3Props, final String host, final String resourcePath) {
    return PresignedUrlSigningRequestDto.builder()
        .host(host)
        .scheme(resolveSchemePrefix(s3Props))
        .resourcePath(resourcePath)
        .accessKey(s3Props.getAccessKey())
        .secretKey(s3Props.getSecretKey())
        .region(s3Props.getRegion());
  }

  /**
   * Constructs a lightweight upload payload DTO holding bytes and MIME content type.
   *
   * @param fileBytes binary content
   * @param contentType resolved MIME type
   * @return payload transfer container
   */
  public static FileDownloadDto buildUploadPayload(
      final byte[] fileBytes, final String contentType) {
    return FileDownloadDto.builder().contentBytes(fileBytes).contentType(contentType).build();
  }

  /**
   * Constructs a download DTO populated with retrieved S3 object bytes and computed SHA-256 ETag.
   *
   * @param fileIdentifier object identifier
   * @param body downloaded object payload bytes
   * @param etag calculated checksum ETag
   * @return populated {@link FileDownloadDto}
   */
  public static FileDownloadDto buildPresignedDownloadDto(
      final String fileIdentifier, final byte[] body, final String etag) {
    return FileDownloadDto.builder()
        .fileId(fileIdentifier)
        .fileName(fileIdentifier)
        .contentType(StorageConstant.DEFAULT_CONTENT_TYPE)
        .contentLength(body.length)
        .etag(etag)
        .lastModified(LocalDateTime.now())
        .contentBytes(body)
        .contentStream(new ByteArrayInputStream(body))
        .build();
  }
}

