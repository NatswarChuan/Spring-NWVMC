package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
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
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Fail-closed Google Cloud Storage (GCS) provider guard preventing simulated fake URLs or
 * silent no-op operations when native GCS OAuth2/IAM REST signing is unconfigured.
 *
 * <p>Configure {@link StorageConstant#PROVIDER_S3} with S3-compatible HMAC/interoperability keys,
 * {@link StorageConstant#PROVIDER_LOCAL}, or supply a custom {@link FileStorageProvider} bean.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class GoogleCloudStorageProvider implements FileStorageProvider {

  private final FileStorageProperties properties;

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
    throw buildUnconfiguredException();
  }

  @Override
  public FileDownloadDto download(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageException(
          CommonConstant.STR_DOWNLOAD,
          CommonConstant.STR_FILE_IDENTIFIER,
          CommonConstant.STR_FILE_IDENTIFIER_MUST_NOT_BE_NULL);
    }
    throw buildUnconfiguredException();
  }

  @Override
  public FileDeleteResultDto delete(final String fileIdentifier) {
    throw buildUnconfiguredException();
  }

  @Override
  public boolean exists(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return false;
    }
    throw buildUnconfiguredException();
  }

  @Override
  public FileMetadataDto getMetadata(final String fileIdentifier) {
    throw buildUnconfiguredException();
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_GENERATE_PRESIGNED_URL,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    throw buildUnconfiguredException();
  }

  /**
   * Resolves configured GCS target bucket label and builds fail-closed {@link
   * StorageConfigurationException}.
   *
   * @return fail-closed storage configuration exception
   */
  public StorageConfigurationException buildUnconfiguredException() {
    log.warn(
        StorageConstant.LOG_S3_HTTP_CALL_FAILED,
        StorageConstant.PROVIDER_GCS,
        StorageConstant.ERR_STORAGE_CONFIG_INVALID,
        resolveConfiguredBucketLabel());
    return new StorageConfigurationException(
        StorageConstant.CONFIG_GCS_CREDENTIALS, StorageConstant.ERR_GCS_UNCONFIGURED);
  }

  /**
   * Resolves configured GCS bucket name for diagnostics safely without triggering null dereference.
   *
   * @return configured bucket name or default constant token
   */
  public String resolveConfiguredBucketLabel() {
    if (Objects.isNull(properties)) {
      return StorageConstant.DEFAULT_BUCKET_NAME;
    }
    if (Objects.isNull(properties.getGcs())) {
      return StorageConstant.DEFAULT_BUCKET_NAME;
    }
    return properties.getGcs().getBucketName();
  }
}

