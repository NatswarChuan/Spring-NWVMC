package io.github.natswarchuan.module.storage.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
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
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.stream.Stream;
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
      throw new StorageException("upload", "requestDto", "Upload request descriptor must not be null");
    }
    final String fileId = UuidUtil.generateUuidV7String();
    final String sanitizedName = pathSanitizerHelper.sanitizeFileName(requestDto.getOriginalFileName());
    final String storedFileName = fileId + CommonConstant.UNDERSCORE_SEPARATOR + sanitizedName;
    final String subFolder = resolveSubFolder(requestDto.getFolderPath());

    final Path targetDirectory = resolveBaseDirectory().resolve(subFolder);
    ensureDirectoryExists(targetDirectory);

    final Path targetFilePath = targetDirectory.resolve(storedFileName);
    final byte[] fileBytes = resolveFileBytes(requestDto);

    try {
      Files.write(targetFilePath, fileBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    } catch (final IOException ex) {
      throw new StorageException("upload", targetFilePath.toString(), ex.getMessage());
    }

    final String sha256 = checksumHelper.calculateSha256(fileBytes);
    final String contentType = mimeTypeHelper.resolveContentType(sanitizedName, requestDto.getContentType());
    final String downloadUrl = properties.getLocal().getUrlPrefix() + fileId;
    final String storageRelativePath = resolveStorageRelativePath(subFolder, storedFileName);

    return FileUploadResultDto.builder()
        .fileId(fileId)
        .storedFileName(storedFileName)
        .originalFileName(requestDto.getOriginalFileName())
        .downloadUrl(downloadUrl)
        .storagePath(storageRelativePath)
        .provider(StorageConstant.PROVIDER_LOCAL)
        .contentType(contentType)
        .sizeBytes(fileBytes.length)
        .checksumSha256(sha256)
        .metadata(requestDto.getMetadata())
        .uploadedAt(LocalDateTime.now())
        .build();
  }

  @Override
  public FileDownloadDto download(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageFileNotFoundException("null");
    }
    final Path filePath = findFileByIdentifier(fileIdentifier);
    if (Objects.isNull(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }
    if (!Files.exists(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }

    try {
      final byte[] bytes = Files.readAllBytes(filePath);
      final String fileName = filePath.getFileName().toString();
      final String cleanFileName = stripFileIdPrefix(fileName);
      final String contentType = mimeTypeHelper.resolveContentType(cleanFileName, null);
      final String sha256 = checksumHelper.calculateSha256(bytes);
      final FileTime modifiedTime = Files.getLastModifiedTime(filePath);
      final LocalDateTime lastModified = LocalDateTime.ofInstant(modifiedTime.toInstant(), ZoneId.systemDefault());

      return FileDownloadDto.builder()
          .fileId(fileIdentifier)
          .fileName(cleanFileName)
          .contentType(contentType)
          .contentLength(bytes.length)
          .etag(sha256)
          .lastModified(lastModified)
          .contentBytes(bytes)
          .contentStream(new ByteArrayInputStream(bytes))
          .build();
    } catch (final IOException ex) {
      throw new StorageException("download", fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public FileDeleteResultDto delete(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return FileDeleteResultDto.builder()
          .fileIdentifier("null")
          .deleted(false)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .build();
    }
    final Path filePath = findFileByIdentifier(fileIdentifier);
    if (Objects.isNull(filePath)) {
      return FileDeleteResultDto.builder()
          .fileIdentifier(fileIdentifier)
          .deleted(false)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .build();
    }
    try {
      final boolean deleted = Files.deleteIfExists(filePath);
      return FileDeleteResultDto.builder()
          .fileIdentifier(fileIdentifier)
          .deleted(deleted)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .build();
    } catch (final IOException ex) {
      throw new StorageException("delete", fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public boolean exists(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return false;
    }
    final Path filePath = findFileByIdentifier(fileIdentifier);
    if (Objects.isNull(filePath)) {
      return false;
    }
    return Files.exists(filePath);
  }

  @Override
  public FileMetadataDto getMetadata(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      throw new StorageFileNotFoundException("null");
    }
    final Path filePath = findFileByIdentifier(fileIdentifier);
    if (Objects.isNull(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }
    if (!Files.exists(filePath)) {
      throw new StorageFileNotFoundException(fileIdentifier);
    }
    try {
      final long size = Files.size(filePath);
      final String fileName = filePath.getFileName().toString();
      final String cleanFileName = stripFileIdPrefix(fileName);
      final String contentType = mimeTypeHelper.resolveContentType(cleanFileName, null);
      final FileTime modifiedTime = Files.getLastModifiedTime(filePath);
      final LocalDateTime lastModified = LocalDateTime.ofInstant(modifiedTime.toInstant(), ZoneId.systemDefault());

      return FileMetadataDto.builder()
          .fileId(fileIdentifier)
          .fileName(cleanFileName)
          .provider(StorageConstant.PROVIDER_LOCAL)
          .storagePath(filePath.toString())
          .contentType(contentType)
          .sizeBytes(size)
          .lastModified(lastModified)
          .build();
    } catch (final IOException ex) {
      throw new StorageException("getMetadata", fileIdentifier, ex.getMessage());
    }
  }

  @Override
  public PresignedUrlResponseDto generatePresignedUrl(final PresignedUrlRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException("generatePresignedUrl", "requestDto", "Request descriptor must not be null");
    }
    final long ttl = resolveEffectiveTtlSeconds(requestDto.getExpirationSeconds());
    final LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(ttl);
    final String token = UuidUtil.generateUuidV7String();
    final String url = properties.getLocal().getUrlPrefix() + requestDto.getFileIdentifier()
        + "?" + StorageConstant.PARAM_TOKEN + "=" + token
        + "&" + StorageConstant.PARAM_EXPIRES + "=" + ttl;

    return PresignedUrlResponseDto.builder()
        .presignedUrl(url)
        .fileIdentifier(requestDto.getFileIdentifier())
        .httpMethod(resolveEffectiveHttpMethod(requestDto.getHttpMethod()))
        .expiresAt(expiresAt)
        .expirationSeconds(ttl)
        .build();
  }

  /**
   * Resolves the relative storage path combining subfolder and stored file name.
   *
   * @param subFolder normalized subfolder
   * @param storedFileName stored file name
   * @return relative storage path
   */
  public String resolveStorageRelativePath(final String subFolder, final String storedFileName) {
    if (subFolder.isEmpty()) {
      return storedFileName;
    }
    return subFolder + CommonConstant.SLASH_SEPARATOR + storedFileName;
  }

  /**
   * Resolves effective presigned URL TTL in seconds.
   *
   * @param requestedSeconds requested expiration seconds
   * @return positive TTL in seconds
   */
  public long resolveEffectiveTtlSeconds(final long requestedSeconds) {
    if (requestedSeconds > 0L) {
      return requestedSeconds;
    }
    return StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;
  }

  /**
   * Resolves effective HTTP method for presigned URL generation.
   *
   * @param requestedMethod requested HTTP verb
   * @return resolved HTTP verb
   */
  public String resolveEffectiveHttpMethod(final String requestedMethod) {
    if (Objects.nonNull(requestedMethod)) {
      return requestedMethod;
    }
    return "GET";
  }

  /**
   * Resolves the base storage path configured in application properties.
   *
   * @return base directory path
   */
  public Path resolveBaseDirectory() {
    final String baseDir = properties.getLocal().getBaseDir();
    return Paths.get(baseDir).toAbsolutePath().normalize();
  }

  /**
   * Ensures that a directory exists, creating parent hierarchy if configured.
   *
   * @param dir target directory
   */
  public void ensureDirectoryExists(final Path dir) {
    if (Files.exists(dir)) {
      return;
    }
    try {
      Files.createDirectories(dir);
    } catch (final IOException ex) {
      throw new StorageException("ensureDirectoryExists", dir.toString(), ex.getMessage());
    }
  }

  /**
   * Resolves safe relative sub-folder string.
   *
   * @param folderPath raw folder path
   * @return normalized relative folder path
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

  /**
   * Reads raw bytes from upload request descriptor.
   *
   * @param requestDto upload request
   * @return byte array
   */
  public byte[] resolveFileBytes(final FileUploadRequestDto requestDto) {
    if (Objects.nonNull(requestDto.getContentBytes())) {
      return requestDto.getContentBytes();
    }
    final InputStream stream = requestDto.getContentStream();
    if (Objects.isNull(stream)) {
      return new byte[0];
    }
    try {
      return stream.readAllBytes();
    } catch (final IOException ex) {
      throw new StorageException("resolveFileBytes", requestDto.getOriginalFileName(), ex.getMessage());
    }
  }

  /**
   * Locates a file on disk matching the given identifier or stored file name.
   *
   * @param identifier unique file identifier or prefix
   * @return matching Path or null if not found
   */
  public Path findFileByIdentifier(final String identifier) {
    final Path baseDir = resolveBaseDirectory();
    if (!Files.exists(baseDir)) {
      return null;
    }
    try (final Stream<Path> stream = Files.walk(baseDir, 5)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> matchesFileIdentifier(p, identifier))
          .findFirst()
          .orElse(null);
    } catch (final IOException ex) {
      return null;
    }
  }

  /**
   * Checks whether a candidate file path matches the requested file identifier.
   *
   * @param candidatePath file path on disk
   * @param identifier target file identifier
   * @return true if file name starts with or contains identifier
   */
  public boolean matchesFileIdentifier(final Path candidatePath, final String identifier) {
    final String fileName = candidatePath.getFileName().toString();
    if (fileName.startsWith(identifier)) {
      return true;
    }
    return fileName.contains(identifier);
  }

  /**
   * Strips the UUIDv7 prefix from a stored file name to restore user-facing name.
   *
   * @param storedFileName stored name with prefix
   * @return clean original name
   */
  public String stripFileIdPrefix(final String storedFileName) {
    if (Objects.isNull(storedFileName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int underscoreIndex = storedFileName.indexOf(CommonConstant.UNDERSCORE_SEPARATOR);
    if (underscoreIndex < 0) {
      return storedFileName;
    }
    if (underscoreIndex + 1 >= storedFileName.length()) {
      return storedFileName;
    }
    return storedFileName.substring(underscoreIndex + 1);
  }
}

