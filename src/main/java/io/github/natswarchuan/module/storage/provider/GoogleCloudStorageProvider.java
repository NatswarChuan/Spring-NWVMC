package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.properties.GoogleCloudStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.GcsServiceAccountDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.GcsOAuthTokenHelper;
import io.github.natswarchuan.module.storage.util.GcsCredentialsParserUtil;
import io.github.natswarchuan.module.storage.util.GcsHttpTransportUtil;
import io.github.natswarchuan.module.storage.util.GcsSignedUrlV4Util;
import io.github.natswarchuan.module.storage.util.LocalDiskFileUtil;
import io.github.natswarchuan.module.storage.util.StorageTenantAclUtil;
import java.io.ByteArrayInputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure-Java Google Cloud Storage (GCS) provider implementing JSON API v1 object storage and
 * V4 RSA-SHA256 signed URLs without external Google Cloud SDK dependencies. Fails closed with
 * {@link StorageConfigurationException} whenever credentials or bucket are unconfigured.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public class GoogleCloudStorageProvider implements FileStorageProvider {

  private final FileStorageProperties properties;
  private final GcsOAuthTokenHelper tokenHelper;

  /** Backward-compatible 1-arg constructor creating a dedicated OAuth2 token helper. */
  public GoogleCloudStorageProvider(final FileStorageProperties properties) {
    this(properties, new GcsOAuthTokenHelper());
  }

  /** Primary DI constructor accepting storage properties and OAuth2 token cache helper. */
  public GoogleCloudStorageProvider(
      final FileStorageProperties properties, final GcsOAuthTokenHelper tokenHelper) {
    this.properties = properties;
    this.tokenHelper = Objects.requireNonNullElseGet(tokenHelper, GcsOAuthTokenHelper::new);
  }

  @Override
  public String getProviderType() {
    return StorageConstant.PROVIDER_GCS;
  }

  @Override
  public FileUploadResultDto upload(final FileUploadRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_UPLOAD_REQUEST_DESCRIPTOR_MUST_NOT_B);
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final GoogleCloudStorageProperties gcs = properties.getGcs();
    final String fileId = UuidUtil.generateUuidV7String();
    final String rawKey =
        resolveObjectKey(requestDto.getFolderPath(), fileId, requestDto.getOriginalFileName());
    final String objectKey = StorageTenantAclUtil.applyTenantFolderPrefix(properties, rawKey);
    StorageTenantAclUtil.assertNoTraversalSegments(objectKey);
    final byte[] bytes = LocalDiskFileUtil.resolveFileBytes(requestDto, properties.getMaxFileSize());
    final String contentType = resolveContentType(requestDto.getContentType());
    final HttpRequest req =
        GcsHttpTransportUtil.authorizedRequest(
                GcsHttpTransportUtil.buildUploadUri(gcs, objectKey),
                tokenHelper.getAccessToken(account))
            .header(CommonConstant.STR_CONTENT_TYPE, contentType)
            .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
            .build();
    final HttpResponse<String> resp =
        GcsHttpTransportUtil.sendText(req, CommonConstant.STR_UPLOAD, objectKey);
    GcsHttpTransportUtil.assertSuccess(resp.statusCode(), CommonConstant.STR_UPLOAD, objectKey);
    return FileUploadResultDto.builder()
        .fileId(objectKey)
        .originalFileName(requestDto.getOriginalFileName())
        .storedFileName(objectKey)
        .provider(StorageConstant.PROVIDER_GCS)
        .storagePath(objectKey)
        .downloadUrl(GcsHttpTransportUtil.buildObjectUri(gcs, objectKey, true).toString())
        .contentType(contentType)
        .sizeBytes(bytes.length)
        .build();
  }

  @Override
  public FileDownloadDto download(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageException(
          CommonConstant.STR_DOWNLOAD,
          CommonConstant.STR_FILE_IDENTIFIER,
          CommonConstant.STR_FILE_IDENTIFIER_MUST_NOT_BE_NULL);
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final String key = fileIdentifier;
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, key);
    final HttpRequest req =
        GcsHttpTransportUtil.authorizedRequest(
                GcsHttpTransportUtil.buildObjectUri(properties.getGcs(), key, true),
                tokenHelper.getAccessToken(account))
            .GET()
            .build();
    final HttpResponse<byte[]> resp =
        GcsHttpTransportUtil.sendBoundedBytes(req, properties.getMaxFileSize(), key);
    if (resp.statusCode() == StorageConstant.HTTP_STATUS_NOT_FOUND) {
      throw new StorageFileNotFoundException(key);
    }
    GcsHttpTransportUtil.assertSuccess(resp.statusCode(), CommonConstant.STR_DOWNLOAD, key);
    final byte[] payload = resp.body();
    final String mime =
        resp.headers()
            .firstValue(CommonConstant.STR_CONTENT_TYPE)
            .orElse(StorageConstant.DEFAULT_CONTENT_TYPE);
    return FileDownloadDto.builder()
        .fileId(key)
        .fileName(key)
        .contentType(mime)
        .contentLength(payload.length)
        .contentBytes(payload)
        .contentStream(new ByteArrayInputStream(payload))
        .build();
  }

  @Override
  public FileDeleteResultDto delete(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return FileDeleteResultDto.builder()
          .fileIdentifier(CommonConstant.STR_NULL)
          .deleted(false)
          .provider(StorageConstant.PROVIDER_GCS)
          .build();
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final String key = fileIdentifier;
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, key);
    final HttpRequest req =
        GcsHttpTransportUtil.authorizedRequest(
                GcsHttpTransportUtil.buildObjectUri(properties.getGcs(), key, false),
                tokenHelper.getAccessToken(account))
            .DELETE()
            .build();
    final HttpResponse<String> resp =
        GcsHttpTransportUtil.sendText(req, CommonConstant.STR_DELETE_2, key);
    if (resp.statusCode() == StorageConstant.HTTP_STATUS_NOT_FOUND) {
      return FileDeleteResultDto.builder().fileIdentifier(key).deleted(false).provider(StorageConstant.PROVIDER_GCS).build();
    }
    GcsHttpTransportUtil.assertSuccess(resp.statusCode(), CommonConstant.STR_DELETE_2, key);
    return FileDeleteResultDto.builder().fileIdentifier(key).deleted(true).provider(StorageConstant.PROVIDER_GCS).build();
  }

  @Override
  public boolean exists(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return false;
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final String key = fileIdentifier;
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, key);
    final HttpRequest req =
        GcsHttpTransportUtil.authorizedRequest(
                GcsHttpTransportUtil.buildObjectUri(properties.getGcs(), key, false),
                tokenHelper.getAccessToken(account))
            .GET()
            .build();
    final HttpResponse<String> resp =
        GcsHttpTransportUtil.sendText(req, CommonConstant.METHOD_GET_METADATA, key);
    if (resp.statusCode() == StorageConstant.HTTP_STATUS_NOT_FOUND) {
      return false;
    }
    GcsHttpTransportUtil.assertSuccess(resp.statusCode(), CommonConstant.METHOD_GET_METADATA, key);
    return true;
  }

  @Override
  public FileMetadataDto getMetadata(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageFileNotFoundException(CommonConstant.STR_NULL);
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final String key = fileIdentifier;
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, key);
    final HttpRequest req =
        GcsHttpTransportUtil.authorizedRequest(
                GcsHttpTransportUtil.buildObjectUri(properties.getGcs(), key, false),
                tokenHelper.getAccessToken(account))
            .GET()
            .build();
    final HttpResponse<String> resp =
        GcsHttpTransportUtil.sendText(req, CommonConstant.METHOD_GET_METADATA, key);
    if (resp.statusCode() == StorageConstant.HTTP_STATUS_NOT_FOUND) {
      throw new StorageFileNotFoundException(key);
    }
    GcsHttpTransportUtil.assertSuccess(resp.statusCode(), CommonConstant.METHOD_GET_METADATA, key);
    return GcsHttpTransportUtil.parseMetadata(key, resp.body());
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_GENERATE_PRESIGNED_URL,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    final GcsServiceAccountDto account = resolveAccountOrThrow();
    final String key = requestDto.getFileIdentifier();
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, key);
    final GoogleCloudStorageProperties gcs = properties.getGcs();
    final long requestedTtl = resolveRequestedGcsTtl(requestDto.getExpirationSeconds(), gcs);
    final long ttl = GcsSignedUrlV4Util.clampTtl(requestedTtl);
    final String method = LocalDiskFileUtil.resolveEffectiveHttpMethod(requestDto.getHttpMethod());
    final String url =
        GcsSignedUrlV4Util.generateSignedUrl(
            account,
            GcsHttpTransportUtil.resolveEndpointBase(gcs),
            GcsHttpTransportUtil.buildCanonicalObjectPath(gcs, key),
            method,
            ttl);
    return PresignedUrlResponseDto.builder()
        .presignedUrl(url)
        .fileIdentifier(key)
        .httpMethod(method)
        .expirationSeconds(ttl)
        .expiresAt(LocalDateTime.ofInstant(Instant.now().plusSeconds(ttl), ZoneOffset.UTC))
        .build();
  }

  /** Resolves GCS signed URL TTL falling back to {@code gcs.presignedUrlTtlSeconds}. */
  public long resolveRequestedGcsTtl(
      final long requestedSeconds, final GoogleCloudStorageProperties gcs) {
    if (requestedSeconds > CommonConstant.ZERO_LONG) {
      return requestedSeconds;
    }
    if (Objects.nonNull(gcs)) {
      return gcs.getPresignedUrlTtlSeconds();
    }
    return StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;
  }

  /** Resolves parsed GCP service account credentials or fails closed when unconfigured. */
  public GcsServiceAccountDto resolveAccountOrThrow() {
    if (Objects.isNull(properties)) { throw buildUnconfiguredException(); }
    final GoogleCloudStorageProperties gcs = properties.getGcs();
    if (Objects.isNull(gcs)) { throw buildUnconfiguredException(); }
    if (Objects.isNull(gcs.getBucketName())) { throw buildUnconfiguredException(); }
    if (gcs.getBucketName().isBlank()) { throw buildUnconfiguredException(); }
    if (Objects.isNull(gcs.getCredentialsPath())) { throw buildUnconfiguredException(); }
    if (gcs.getCredentialsPath().isBlank()) { throw buildUnconfiguredException(); }
    return GcsCredentialsParserUtil.parseFromPath(gcs.getCredentialsPath(), gcs.getTokenUriOverride());
  }

  /** Builds a fail-closed {@link StorageConfigurationException}. */
  public StorageConfigurationException buildUnconfiguredException() {
    log.warn(StorageConstant.LOG_GCS_CREDENTIALS_INVALID, resolveConfiguredBucketLabel());
    return new StorageConfigurationException(StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
  }

  /** Resolves configured bucket name safely for diagnostics. */
  public String resolveConfiguredBucketLabel() {
    if (Objects.isNull(properties)) { return StorageConstant.DEFAULT_BUCKET_NAME; }
    if (Objects.isNull(properties.getGcs())) { return StorageConstant.DEFAULT_BUCKET_NAME; }
    return properties.getGcs().getBucketName();
  }

  /** Builds a normalized GCS object key combining optional folder, UUIDv7, and filename. */
  public String resolveObjectKey(final String folder, final String fileId, final String name) {
    final String stored = fileId + CommonConstant.UNDERSCORE_SEPARATOR + Objects.requireNonNullElse(name, fileId);
    if (Objects.isNull(folder)) { return stored; }
    if (folder.isBlank()) { return stored; }
    return folder.trim() + CommonConstant.SLASH_SEPARATOR + stored;
  }

  /** Resolves non-blank MIME content type fallback. */
  public String resolveContentType(final String contentType) {
    if (Objects.isNull(contentType)) { return StorageConstant.DEFAULT_CONTENT_TYPE; }
    if (contentType.isBlank()) { return StorageConstant.DEFAULT_CONTENT_TYPE; }
    return contentType;
  }
}
