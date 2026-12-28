package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Pure stateless helper encapsulating local upload path confinement checks and upload result
 * builder initialization shared by Local Disk and AWS S3 storage providers.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class StorageUploadSupportUtil {

  private StorageUploadSupportUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves, creates, and verifies confinement of the target local upload directory. */
  public static Path resolveConfinedUploadDirectory(
      final FileStorageProperties properties,
      final StoragePathSanitizerHelper pathSanitizerHelper,
      final String subFolder) {
    final Path baseDirectory = LocalDiskFileUtil.resolveBaseDirectory(properties);
    final Path targetDirectory = pathSanitizerHelper.resolveConfinedPath(baseDirectory, subFolder);
    LocalDiskFileUtil.ensureDirectoryExists(targetDirectory);
    if (!LocalDiskFileUtil.isPathConfinedWithinBase(baseDirectory, targetDirectory)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD, subFolder, StorageConstant.ERR_LOCAL_PATH_OUTSIDE_ROOT);
    }
    return targetDirectory;
  }

  /** Rejects symlink upload destinations to prevent arbitrary filesystem overwrites. */
  public static void assertNonSymlinkUploadTarget(
      final Path targetFilePath, final String storedFileName) {
    if (Files.isSymbolicLink(targetFilePath)) {
      throw new StorageException(
          CommonConstant.STR_UPLOAD, storedFileName, StorageConstant.ERR_LOCAL_PATH_OUTSIDE_ROOT);
    }
  }

  /** Initializes common {@link FileUploadResultDto} builder fields from an upload request. */
  public static FileUploadResultDto.FileUploadResultDtoBuilder prepareUploadResultBuilder(
      final FileUploadRequestDto requestDto, final String provider, final String storagePath) {
    return FileUploadResultDto.builder()
        .originalFileName(requestDto.getOriginalFileName())
        .storagePath(storagePath)
        .provider(provider)
        .metadata(requestDto.getMetadata())
        .uploadedAt(LocalDateTime.now());
  }
}
