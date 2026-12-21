package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.AwsS3StorageProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlSigningRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.StorageAwsSigV4Helper;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import io.github.natswarchuan.module.storage.util.AwsS3RequestBuilderUtil;
import io.github.natswarchuan.module.storage.util.StorageHttpClientUtil;
import io.github.natswarchuan.module.storage.util.StorageTenantAclUtil;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise AWS S3 and S3-compatible (MinIO, Ceph, Wasabi) object storage provider.
 *
 * <p>Implemented in 100% pure Java leveraging standard {@link java.net.http.HttpClient} and AWS
 * Signature Version 4 (SigV4) query authentication without external proprietary SDKs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class AwsS3StorageProvider implements FileStorageProvider {

  private final FileStorageProperties properties;
  private final StorageAwsSigV4Helper sigV4Helper;
  private final StorageChecksumHelper checksumHelper;
  private final StoragePathSanitizerHelper pathSanitizerHelper;
  private final StorageMimeTypeHelper mimeTypeHelper;

  @Override
  public String getProviderType() {
    return StorageConstant.PROVIDER_S3;
  }

  @Override
  public FileUploadResultDto upload(final FileUploadRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_UPLOAD_REQUEST_DESCRIPTOR_MUST_NOT_B);
    }
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    pathSanitizerHelper.validateSafePath(requestDto.getFolderPath());
    final String fileId = UuidUtil.generateUuidV7String();
    final String sanitizedName =
        pathSanitizerHelper.sanitizeFileName(requestDto.getOriginalFileName());
    final String scopedFolder =
        StorageTenantAclUtil.applyTenantFolderPrefix(properties, requestDto.getFolderPath());
    final String objectKey =
        AwsS3RequestBuilderUtil.buildObjectKey(scopedFolder, fileId, sanitizedName);
    final byte[] fileBytes = AwsS3RequestBuilderUtil.resolveFileBytes(requestDto);
    final String sha256 = checksumHelper.calculateSha256(fileBytes);
    final String contentType =
        mimeTypeHelper.resolveContentType(sanitizedName, requestDto.getContentType());
    log.debug(StorageConstant.LOG_STARTING_FILE_UPLOAD, sanitizedName, fileBytes.length);

    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath = AwsS3RequestBuilderUtil.buildResourcePath(s3Props, objectKey);
    final PresignedUrlSigningRequestDto signingReq =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(CommonConstant.HTTP_METHOD_PUT)
            .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
            .build();
    performDirectHttpUpload(
        signingReq, AwsS3RequestBuilderUtil.buildUploadPayload(fileBytes, contentType));

    final String storagePath =
        s3Props.getBucketName() + CommonConstant.SLASH_SEPARATOR + objectKey;
    log.debug(StorageConstant.LOG_FINISHED_FILE_UPLOAD, fileId, storagePath);
    return FileUploadResultDto.builder()
        .fileId(objectKey)
        .storedFileName(sanitizedName)
        .originalFileName(requestDto.getOriginalFileName())
        .downloadUrl(buildPublicOrPresignedUrl(host, resourcePath, s3Props))
        .storagePath(storagePath)
        .provider(StorageConstant.PROVIDER_S3)
        .contentType(contentType)
        .sizeBytes(fileBytes.length)
        .checksumSha256(sha256)
        .metadata(requestDto.getMetadata())
        .uploadedAt(LocalDateTime.now())
        .build();
  }

  /**
   * Writes nothing locally; uploads via real SigV4 HTTP PUT inside {@link #upload}.
   */
  @Override
  public FileDownloadDto download(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageException(
          CommonConstant.STR_DOWNLOAD,
          CommonConstant.STR_FILE_IDENTIFIER,
          CommonConstant.STR_FILE_IDENTIFIER_MUST_NOT_BE_NULL);
    }
    log.debug(StorageConstant.LOG_STARTING_FILE_DOWNLOAD, fileIdentifier);
    pathSanitizerHelper.validateSafePath(fileIdentifier);
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, fileIdentifier);
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath = AwsS3RequestBuilderUtil.buildResourcePath(s3Props, fileIdentifier);
    final PresignedUrlSigningRequestDto signingRequest =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(CommonConstant.HTTP_METHOD_GET)
            .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
            .build();
    final String presignedGetUrl = sigV4Helper.buildPresignedUrl(signingRequest);
    final byte[] body = StorageHttpClientUtil.executePresignedGet(presignedGetUrl, fileIdentifier);
    final String etag = checksumHelper.calculateSha256(body);
    log.debug(StorageConstant.LOG_FINISHED_FILE_DOWNLOAD, fileIdentifier);
    return AwsS3RequestBuilderUtil.buildPresignedDownloadDto(fileIdentifier, body, etag);
  }

  @Override
  public FileDeleteResultDto delete(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageException(
          CommonConstant.STR_DELETE_2,
          CommonConstant.STR_FILE_IDENTIFIER,
          CommonConstant.STR_FILE_IDENTIFIER_MUST_NOT_BE_NULL);
    }
    log.debug(StorageConstant.LOG_STARTING_FILE_DELETE, fileIdentifier);
    pathSanitizerHelper.validateSafePath(fileIdentifier);
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, fileIdentifier);
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath = AwsS3RequestBuilderUtil.buildResourcePath(s3Props, fileIdentifier);
    final PresignedUrlSigningRequestDto signingRequest =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(CommonConstant.HTTP_METHOD_DELETE)
            .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
            .build();
    final boolean deleted =
        StorageHttpClientUtil.executePresignedDelete(
            sigV4Helper.buildPresignedUrl(signingRequest), fileIdentifier);
    log.debug(StorageConstant.LOG_FINISHED_FILE_DELETE, deleted, fileIdentifier);
    return FileDeleteResultDto.builder()
        .fileIdentifier(fileIdentifier)
        .deleted(deleted)
        .provider(StorageConstant.PROVIDER_S3)
        .build();
  }

  @Override
  public boolean exists(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return false;
    }
    pathSanitizerHelper.validateSafePath(fileIdentifier);
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, fileIdentifier);
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath = AwsS3RequestBuilderUtil.buildResourcePath(s3Props, fileIdentifier);
    final PresignedUrlSigningRequestDto signingRequest =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(StorageConstant.HTTP_METHOD_HEAD)
            .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
            .build();
    return StorageHttpClientUtil.executePresignedHead(
            sigV4Helper.buildPresignedUrl(signingRequest),
            fileIdentifier,
            s3Props.getBucketName() + CommonConstant.SLASH_SEPARATOR + fileIdentifier)
        .isPresent();
  }

  @Override
  public FileMetadataDto getMetadata(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageFileNotFoundException(CommonConstant.STR_NULL);
    }
    pathSanitizerHelper.validateSafePath(fileIdentifier);
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, fileIdentifier);
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath = AwsS3RequestBuilderUtil.buildResourcePath(s3Props, fileIdentifier);
    final PresignedUrlSigningRequestDto signingRequest =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(StorageConstant.HTTP_METHOD_HEAD)
            .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
            .build();
    return StorageHttpClientUtil.executePresignedHead(
            sigV4Helper.buildPresignedUrl(signingRequest),
            fileIdentifier,
            s3Props.getBucketName() + CommonConstant.SLASH_SEPARATOR + fileIdentifier)
        .orElseThrow(() -> new StorageFileNotFoundException(fileIdentifier));
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_GENERATE_PRESIGNED_URL,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    pathSanitizerHelper.validateSafePath(requestDto.getFileIdentifier());
    StorageTenantAclUtil.assertObjectKeyInTenantNamespace(properties, requestDto.getFileIdentifier());
    final AwsS3StorageProperties s3Props = properties.getS3();
    AwsS3RequestBuilderUtil.assertActiveCredentials(s3Props);
    final String host = AwsS3RequestBuilderUtil.resolveHost(s3Props);
    final String resourcePath =
        AwsS3RequestBuilderUtil.buildResourcePath(s3Props, requestDto.getFileIdentifier());
    final long ttl = AwsS3RequestBuilderUtil.resolveEffectiveTtlSeconds(s3Props, requestDto);
    final String method = AwsS3RequestBuilderUtil.resolveEffectiveHttpMethod(requestDto);
    log.debug(StorageConstant.LOG_GENERATING_PRESIGNED_URL, requestDto.getFileIdentifier(), method);
    final PresignedUrlSigningRequestDto signingRequest =
        AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
            .httpMethod(method)
            .expirationSeconds(ttl)
            .build();
    final String presignedUrl = sigV4Helper.buildPresignedUrl(signingRequest);

    return PresignedUrlResponseDto.builder()
        .presignedUrl(presignedUrl)
        .fileIdentifier(requestDto.getFileIdentifier())
        .httpMethod(method)
        .expiresAt(LocalDateTime.now().plusSeconds(ttl))
        .expirationSeconds(ttl)
        .build();
  }

  /**
   * Performs direct HTTP PUT upload via shared thread-safe {@link java.net.http.HttpClient}.
   *
   * @param signingRequest SigV4 upload signing descriptor
   * @param payload upload payload DTO encapsulating content type and bytes
   */
  public void performDirectHttpUpload(
      final PresignedUrlSigningRequestDto signingRequest, final FileDownloadDto payload) {
    final String presignedPutUrl = sigV4Helper.buildPresignedUrl(signingRequest);
    StorageHttpClientUtil.executePresignedPut(
        presignedPutUrl, payload.getContentType(), payload.getContentBytes());
  }

  /**
   * Builds the public or presigned download URL for an uploaded object.
   *
   * @param host S3 host
   * @param resourcePath URI path
   * @param s3Props S3 properties
   * @return URL string
   */
  public String buildPublicOrPresignedUrl(
      final String host, final String resourcePath, final AwsS3StorageProperties s3Props) {
    if (AwsS3RequestBuilderUtil.hasActiveCredentials(s3Props)) {
      final PresignedUrlSigningRequestDto signingRequest =
          AwsS3RequestBuilderUtil.buildSigningRequest(s3Props, host, resourcePath)
              .httpMethod(CommonConstant.HTTP_METHOD_GET)
              .expirationSeconds(s3Props.getPresignedUrlTtlSeconds())
              .build();
      return sigV4Helper.buildPresignedUrl(signingRequest);
    }
    return CommonConstant.STR_HTTPS + host + resourcePath;
  }
}
