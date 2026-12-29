package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.LocalPresignedRequestDto;
import io.github.natswarchuan.module.storage.dto.LocalTenantAclCheckDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import io.github.natswarchuan.module.storage.util.LocalDiskFileUtil;
import io.github.natswarchuan.module.storage.util.StorageTenantAclUtil;
import io.github.natswarchuan.module.storage.util.StorageUploadSupportUtil;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise local file system storage provider using Java NIO Path and Files APIs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class LocalDiskStorageProvider implements FileStorageProvider {

  private final FileStorageProperties properties;
  private final StorageChecksumHelper checksumHelper;
  private final StoragePathSanitizerHelper pathSanitizerHelper;
  private final StorageMimeTypeHelper mimeTypeHelper;

  @Override
  public String getProviderType() {
    return StorageConstant.PROVIDER_LOCAL;
  }

  @Override
  public FileUploadResultDto upload(final FileUploadRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_UPLOAD_REQUEST_DESCRIPTOR_MUST_NOT_B);
    }
    final String fileId = UuidUtil.generateUuidV7String();
    final String sanitizedName =
        pathSanitizerHelper.sanitizeFileName(requestDto.getOriginalFileName());
    final String storedFileName = fileId + CommonConstant.UNDERSCORE_SEPARATOR + sanitizedName;
    final String subFolder =
        StorageTenantAclUtil.applyTenantFolderPrefix(
            properties, resolveSubFolder(requestDto.getFolderPath()));

    final Path targetDirectory =
        StorageUploadSupportUtil.resolveConfinedUploadDirectory(
            properties, pathSanitizerHelper, subFolder);
    final Path targetFilePath =
        pathSanitizerHelper.resolveConfinedPath(targetDirectory, storedFileName);
    StorageUploadSupportUtil.assertNonSymlinkUploadTarget(targetFilePath, storedFileName);
    final byte[] fileBytes =
        LocalDiskFileUtil.resolveFileBytes(requestDto, properties.getMaxFileSize());
    log.debug(StorageConstant.LOG_STARTING_FILE_UPLOAD, sanitizedName, fileBytes.length);
    writeFileBytes(targetFilePath, fileBytes);
    final String storageRelativePath =
        LocalDiskFileUtil.resolveStorageRelativePath(subFolder, storedFileName);
    log.debug(StorageConstant.LOG_FINISHED_FILE_UPLOAD, fileId, storageRelativePath);
    return StorageUploadSupportUtil.prepareUploadResultBuilder(
            requestDto, StorageConstant.PROVIDER_LOCAL, storageRelativePath)
        .fileId(fileId)
        .storedFileName(storedFileName)
        .downloadUrl(properties.getLocal().getUrlPrefix() + fileId)
        .contentType(mimeTypeHelper.resolveContentType(sanitizedName, requestDto.getContentType()))
        .sizeBytes(fileBytes.length)
        .checksumSha256(checksumHelper.calculateSha256(fileBytes))
        .build();
  }

  /**
   * Writes raw file bytes to the resolved disk path overwriting existing content.
   *
   * @param targetFilePath destination file path
   * @param fileBytes raw file bytes
   */
  public void writeFileBytes(final Path targetFilePath, final byte[] fileBytes) {
    try {
      Files.write(
          targetFilePath,
          fileBytes,
          StandardOpenOption.CREATE,
          StandardOpenOption.TRUNCATE_EXISTING);
    } catch (final IOException ex) {
      log.error(StorageConstant.LOG_UNEXPECTED_STORAGE_FAILURE, targetFilePath.getFileName(), ex);
      throw new StorageException(
          CommonConstant.STR_UPLOAD,
          String.valueOf(targetFilePath.getFileName()),
          ErrorConstant.MSG_INTERNAL_SERVER);
    }
  }

  @Override
  public FileDownloadDto download(final String fileIdentifier) {
    final Path filePath = resolveValidatedFilePath(fileIdentifier);
    log.debug(StorageConstant.LOG_STARTING_FILE_DOWNLOAD, fileIdentifier);
    try {
      final byte[] bytes =
          LocalDiskFileUtil.readBoundedStreamBytes(
              Files.newInputStream(filePath), properties.getMaxFileSize(), fileIdentifier);
      final String cleanName =
          LocalDiskFileUtil.stripFileIdPrefix(filePath.getFileName().toString());
      final FileTime modifiedTime = Files.getLastModifiedTime(filePath);
      final LocalDateTime lastModified =
          LocalDateTime.ofInstant(modifiedTime.toInstant(), ZoneId.systemDefault());
      log.debug(StorageConstant.LOG_FINISHED_FILE_DOWNLOAD, fileIdentifier);
      return FileDownloadDto.builder()
          .fileId(fileIdentifier)
          .fileName(cleanName)
          .contentType(mimeTypeHelper.resolveContentType(cleanName, null))
          .contentLength(bytes.length)
          .etag(checksumHelper.calculateSha256(bytes))
          .lastModified(lastModified)
          .contentBytes(bytes)
          .contentStream(new ByteArrayInputStream(bytes))
          .build();
    } catch (final IOException ex) {
      throw new StorageException(CommonConstant.STR_DOWNLOAD, fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public FileDeleteResultDto delete(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return LocalDiskFileUtil.buildNotDeletedResult(CommonConstant.STR_NULL);
    }
    pathSanitizerHelper.validateFileIdentifierToken(fileIdentifier);
    log.debug(StorageConstant.LOG_STARTING_FILE_DELETE, fileIdentifier);
    final Path baseDir = LocalDiskFileUtil.resolveBaseDirectory(properties);
    final Path filePath = findScopedFile(baseDir, fileIdentifier);
    if (Objects.isNull(filePath)) {
      return LocalDiskFileUtil.buildNotDeletedResult(fileIdentifier);
    }
    StorageTenantAclUtil.assertLocalPathInTenantNamespace(
        LocalTenantAclCheckDto.builder().properties(properties).baseDirectory(baseDir).resolvedFilePath(filePath).fileIdentifier(fileIdentifier).build());
    try {
      final boolean deleted = Files.deleteIfExists(filePath);
      log.debug(StorageConstant.LOG_FINISHED_FILE_DELETE, deleted, fileIdentifier);
      return FileDeleteResultDto.builder()
          .fileIdentifier(fileIdentifier)
          .deleted(deleted)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .build();
    } catch (final IOException ex) {
      throw new StorageException(CommonConstant.STR_DELETE_2, fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public boolean exists(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return false;
    }
    pathSanitizerHelper.validateFileIdentifierToken(fileIdentifier);
    final Path baseDir = LocalDiskFileUtil.resolveBaseDirectory(properties);
    final Path filePath = findScopedFile(baseDir, fileIdentifier);
    if (Objects.isNull(filePath)) {
      return false;
    }
    StorageTenantAclUtil.assertLocalPathInTenantNamespace(
        LocalTenantAclCheckDto.builder().properties(properties).baseDirectory(baseDir).resolvedFilePath(filePath).fileIdentifier(fileIdentifier).build());
    return Files.exists(filePath);
  }

  @Override
  public FileMetadataDto getMetadata(final String fileIdentifier) {
    final Path filePath = resolveValidatedFilePath(fileIdentifier);
    try {
      final long size = Files.size(filePath);
      final String cleanName =
          LocalDiskFileUtil.stripFileIdPrefix(filePath.getFileName().toString());
      final FileTime modifiedTime = Files.getLastModifiedTime(filePath);
      final LocalDateTime lastModified =
          LocalDateTime.ofInstant(modifiedTime.toInstant(), ZoneId.systemDefault());
      final Path baseDir = LocalDiskFileUtil.resolveBaseDirectory(properties);
      final String relativePath = LocalDiskFileUtil.toNormalizedRelativePath(baseDir, filePath);
      return FileMetadataDto.builder()
          .fileId(fileIdentifier)
          .fileName(cleanName)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .storagePath(relativePath)
          .contentType(mimeTypeHelper.resolveContentType(cleanName, null))
          .sizeBytes(size)
          .lastModified(lastModified)
          .build();
    } catch (final IOException ex) {
      throw new StorageException(CommonConstant.METHOD_GET_METADATA, fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_GENERATE_PRESIGNED_URL,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    final String fileIdentifier = requestDto.getFileIdentifier();
    pathSanitizerHelper.validateFileIdentifierToken(fileIdentifier);
    final Path baseDir = LocalDiskFileUtil.resolveBaseDirectory(properties);
    final Path candidate = LocalDiskFileUtil.findFileByIdentifier(baseDir, fileIdentifier);
    if (Objects.nonNull(candidate)) {
      StorageTenantAclUtil.assertLocalPathInTenantNamespace(
          LocalTenantAclCheckDto.builder().properties(properties).baseDirectory(baseDir).resolvedFilePath(candidate).fileIdentifier(fileIdentifier).build());
    }
    return LocalDiskFileUtil.buildLocalPresignedResponse(
        LocalPresignedRequestDto.builder()
            .properties(properties)
            .fileIdentifier(fileIdentifier)
            .requestedTtlSeconds(requestDto.getExpirationSeconds())
            .requestedMethod(requestDto.getHttpMethod())
            .build());
  }

  /**
   * Resolves safe relative subfolder name after path-traversal sanitization.
   *
   * @param folderPath raw subfolder path
   * @return sanitized subfolder or empty string
   */
  public String resolveSubFolder(final String folderPath) {
    if (Objects.isNull(folderPath)) {
      return CommonConstant.EMPTY_STRING;
    }
    pathSanitizerHelper.validateSafePath(folderPath);
    final String trimmed = folderPath.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    return trimmed;
  }

  /** Searches tenant subdirectory when tenant-namespaced keys are enabled. */
  public Path findScopedFile(final Path baseDir, final String fileIdentifier) {
    int maxDepth = StorageConstant.DEFAULT_MAX_LOCAL_WALK_DEPTH;
    if (Objects.nonNull(properties.getLocal())) { maxDepth = properties.getLocal().getMaxWalkDepth(); }
    final String tenant = StorageTenantAclUtil.resolveActiveNamespace(properties);
    if (Objects.nonNull(tenant)) {
      final Path tenantDir = baseDir.resolve(tenant).normalize();
      if (tenantDir.startsWith(baseDir)) { return LocalDiskFileUtil.findFileByIdentifier(tenantDir, fileIdentifier, maxDepth); }
    }
    return LocalDiskFileUtil.findFileByIdentifier(baseDir, fileIdentifier, maxDepth);
  }

  /** Resolves and verifies existence of a stored local file by its identifier. */
  public Path resolveValidatedFilePath(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) { throw new StorageFileNotFoundException(CommonConstant.STR_NULL); }
    pathSanitizerHelper.validateFileIdentifierToken(fileIdentifier);
    final Path baseDir = LocalDiskFileUtil.resolveBaseDirectory(properties);
    final Path filePath = findScopedFile(baseDir, fileIdentifier);
    if (Objects.isNull(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }
    if (!Files.exists(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }
    StorageTenantAclUtil.assertLocalPathInTenantNamespace(
        LocalTenantAclCheckDto.builder().properties(properties).baseDirectory(baseDir).resolvedFilePath(filePath).fileIdentifier(fileIdentifier).build());
    return filePath;
  }
}
