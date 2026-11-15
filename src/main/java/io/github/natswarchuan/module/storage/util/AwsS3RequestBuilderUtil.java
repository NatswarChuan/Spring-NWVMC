package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.AwsS3StorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlSigningRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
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
  public static String resolveHost(final AwsS3StorageProperties s3Props) {
    final String rawEndpoint = s3Props.getEndpoint();
    if (Objects.isNull(rawEndpoint)) {
      return buildDefaultAwsHost(s3Props);
    }
    final String endpoint = rawEndpoint.trim();
    if (endpoint.isEmpty()) {
      return buildDefaultAwsHost(s3Props);
    }
    return endpoint
        .replace(CommonConstant.STR_HTTP_2, CommonConstant.EMPTY_STRING)
        .replace(CommonConstant.STR_HTTPS, CommonConstant.EMPTY_STRING);
  }

  /**
   * Constructs the standard regional AWS S3 endpoint host.
   *
   * @param s3Props S3 storage properties
   * @return default regional S3 host
   */
  public static String buildDefaultAwsHost(final AwsS3StorageProperties s3Props) {
    return s3Props.getBucketName()
        + CommonConstant.STR_S3
        + s3Props.getRegion()
        + CommonConstant.STR_AMAZONAWS_COM;
  }

  /**
   * Checks whether non-blank AWS access and secret keys are configured.
   *
   * @param s3Props S3 storage properties
   * @return {@code true} if active credentials exist
   */
  public static boolean hasActiveCredentials(final AwsS3StorageProperties s3Props) {
    if (Objects.isNull(s3Props.getAccessKey())) {
      return false;
    }
    if (Objects.isNull(s3Props.getSecretKey())) {
      return false;
    }
    if (s3Props.getAccessKey().trim().isEmpty()) {
      return false;
    }
    return !s3Props.getSecretKey().trim().isEmpty();
  }

  /**
   * Builds canonical S3 URI resource path from bucket name and object key.
   *
   * @param bucketName bucket name
   * @param objectKey object key
   * @return URI resource path
   */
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
    final InputStream stream = requestDto.getContentStream();
    if (Objects.isNull(stream)) {
      return new byte[CommonConstant.ZERO];
    }
    try {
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
   * Constructs a fallback download descriptor when S3 credentials are absent.
   *
   * @param fileIdentifier object identifier
   * @return empty fallback {@link FileDownloadDto}
   */
  public static FileDownloadDto buildMockDownloadDto(final String fileIdentifier) {
    final byte[] dummy = new byte[CommonConstant.ZERO];
    return FileDownloadDto.builder()
        .fileId(fileIdentifier)
        .fileName(fileIdentifier)
        .contentType(StorageConstant.DEFAULT_CONTENT_TYPE)
        .contentLength(CommonConstant.ZERO_LONG)
        .etag(fileIdentifier)
        .lastModified(LocalDateTime.now())
        .contentBytes(dummy)
        .contentStream(new ByteArrayInputStream(dummy))
        .build();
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

