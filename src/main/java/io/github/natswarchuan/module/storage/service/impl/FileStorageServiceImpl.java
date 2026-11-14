package io.github.natswarchuan.module.storage.service.impl;

import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.helper.StorageProviderResolverHelper;
import io.github.natswarchuan.module.storage.helper.StorageValidationHelper;
import io.github.natswarchuan.module.storage.provider.FileStorageProvider;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.transaction.Transactional;

/**
 * Enterprise implementation of {@link FileStorageService} coordinating multi-provider persistence.
 *
 * <p>Enforces the Interface-Only Service Methods principle: 100% of declared methods are {@code @Override}
 * from the service interface, delegating validation and provider resolution to dedicated helpers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoService
@Transactional
@RequiredArgsConstructor
public class FileStorageServiceImpl implements FileStorageService {

  private final StorageValidationHelper validationHelper;
  private final StorageProviderResolverHelper providerResolverHelper;

  @Override
  @Transactional(rollbackOn = Exception.class)
  public FileUploadResultDto uploadFile(final FileUploadRequestDto requestDto) {
    log.info(StorageConstant.LOG_STARTING_FILE_UPLOAD, requestDto.getOriginalFileName(), requestDto.getSizeBytes());
    validationHelper.validateUploadRequest(requestDto);
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    final FileUploadResultDto result = provider.upload(requestDto);
    log.info(StorageConstant.LOG_FINISHED_FILE_UPLOAD, result.getFileId(), result.getStoragePath());
    return result;
  }

  @Override
  public FileDownloadDto downloadFile(final String fileIdentifier) {
    log.info(StorageConstant.LOG_STARTING_FILE_DOWNLOAD, fileIdentifier);
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    final FileDownloadDto downloadDto = provider.download(fileIdentifier);
    log.info(StorageConstant.LOG_FINISHED_FILE_DOWNLOAD, fileIdentifier);
    return downloadDto;
  }

  @Override
  @Transactional(rollbackOn = Exception.class)
  public FileDeleteResultDto deleteFile(final String fileIdentifier) {
    log.info(StorageConstant.LOG_STARTING_FILE_DELETE, fileIdentifier);
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    final FileDeleteResultDto deleteResult = provider.delete(fileIdentifier);
    log.info(StorageConstant.LOG_FINISHED_FILE_DELETE, deleteResult.isDeleted(), fileIdentifier);
    return deleteResult;
  }

  @Override
  public boolean fileExists(final String fileIdentifier) {
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    return provider.exists(fileIdentifier);
  }

  @Override
  public FileMetadataDto getFileMetadata(final String fileIdentifier) {
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    return provider.getMetadata(fileIdentifier);
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    log.info(StorageConstant.LOG_GENERATING_PRESIGNED_URL, requestDto.getFileIdentifier(), requestDto.getHttpMethod());
    final FileStorageProvider provider = providerResolverHelper.resolveActiveProvider();
    return provider.generatePresignedUrl(requestDto);
  }
}

