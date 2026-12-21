package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Pure stateless NIO file system path resolution, lookup, and payload byte utility for local
 * disk storage operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class LocalDiskFileUtil {

  private LocalDiskFileUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the relative storage path combining subfolder and stored file name.
   *
   * @param subFolder normalized subfolder
   * @param storedFileName stored file name
   * @return relative storage path
   */
  public static String resolveStorageRelativePath(
      final String subFolder, final String storedFileName) {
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
  public static long resolveEffectiveTtlSeconds(final long requestedSeconds) {
    if (requestedSeconds > CommonConstant.ZERO_LONG) {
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
  public static String resolveEffectiveHttpMethod(final String requestedMethod) {
    if (Objects.nonNull(requestedMethod)) {
      return requestedMethod;
    }
    return CommonConstant.HTTP_METHOD_GET;
  }

  /**
   * Resolves normalized absolute base directory configured in storage properties.
   *
   * @param properties storage configuration properties
   * @return base directory {@link Path}
   */
  public static Path resolveBaseDirectory(final FileStorageProperties properties) {
    return Paths.get(properties.getLocal().getBaseDir()).toAbsolutePath().normalize();
  }

  /**
   * Ensures target directory exists, creating parent hierarchy when absent.
   *
   * @param dir target directory
   */
  public static void ensureDirectoryExists(final Path dir) {
    if (Files.exists(dir)) {
      return;
    }
    try {
      Files.createDirectories(dir);
    } catch (final IOException ex) {
      throw new StorageException(
          CommonConstant.STR_ENSURE_DIRECTORY_EXISTS, dir.toString(), ex.getMessage());
    }
  }

  /**
   * Reads raw bytes from upload request descriptor.
   *
   * @param requestDto upload request
   * @return byte array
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
    } catch (final IOException ex) {
      throw new StorageException(
          CommonConstant.STR_RESOLVE_FILE_BYTES,
          requestDto.getOriginalFileName(),
          ex.getMessage());
    }
  }

  /**
   * Locates a file on disk matching the given identifier or stored prefix.
   *
   * @param baseDir base storage directory
   * @param identifier unique file identifier or prefix
   * @return matching {@link Path} or {@code null} if absent
   */
  public static Path findFileByIdentifier(final Path baseDir, final String identifier) {
    if (Objects.isNull(baseDir)) {
      return null;
    }
    if (Objects.isNull(identifier)) {
      return null;
    }
    if (identifier.isBlank()) {
      return null;
    }
    if (!Files.exists(baseDir)) {
      return null;
    }
    final Path normalizedBase = baseDir.toAbsolutePath().normalize();
    try (final Stream<Path> stream = Files.walk(normalizedBase, CommonConstant.FIVE)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(candidate -> isPathConfinedWithinBase(normalizedBase, candidate))
          .filter(candidate -> matchesFileIdentifier(candidate, identifier))
          .findFirst()
          .orElse(null);
    } catch (final IOException ex) {
      return null;
    }
  }

  /**
   * Ensures a discovered file path resides strictly inside {@code normalizedBase} and rejects
   * symbolic links pointing outside base storage.
   *
   * @param normalizedBase canonical base storage directory
   * @param candidatePath candidate file path
   * @return {@code true} if strictly confined regular file
   */
  public static boolean isPathConfinedWithinBase(
      final Path normalizedBase, final Path candidatePath) {
    final Path normalizedCandidate = candidatePath.toAbsolutePath().normalize();
    if (!normalizedCandidate.startsWith(normalizedBase)) {
      return false;
    }
    if (Files.isSymbolicLink(candidatePath)) {
      return false;
    }
    try {
      return candidatePath.toRealPath().startsWith(normalizedBase.toRealPath());
    } catch (final IOException ex) {
      return false;
    }
  }

  /**
   * Checks whether candidate file name matches the exact stored file name or exact {@code
   * fileId_} prefix (never loose substring matching).
   *
   * @param candidatePath file path on disk
   * @param identifier target file identifier
   * @return {@code true} when exact file name or {@code identifier + "_"} prefix matches
   */
  public static boolean matchesFileIdentifier(
      final Path candidatePath, final String identifier) {
    final String fileName = candidatePath.getFileName().toString();
    if (Objects.equals(fileName, identifier)) {
      return true;
    }
    return fileName.startsWith(identifier + CommonConstant.UNDERSCORE_SEPARATOR);
  }

  /**
   * Strips the UUIDv7 prefix from stored file name to restore original name.
   *
   * @param storedFileName stored name with UUID prefix
   * @return original file name
   */
  public static String stripFileIdPrefix(final String storedFileName) {
    if (Objects.isNull(storedFileName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int underscoreIndex = storedFileName.indexOf(CommonConstant.UNDERSCORE_SEPARATOR);
    if (underscoreIndex < CommonConstant.ZERO) {
      return storedFileName;
    }
    if (underscoreIndex + CommonConstant.ONE >= storedFileName.length()) {
      return storedFileName;
    }
    return storedFileName.substring(underscoreIndex + CommonConstant.ONE);
  }

  /**
   * Builds a non-deleted result descriptor when target file does not exist.
   *
   * @param fileIdentifier requested file identifier
   * @return delete result marked {@code false}
   */
  public static FileDeleteResultDto buildNotDeletedResult(final String fileIdentifier) {
    return FileDeleteResultDto.builder()
        .fileIdentifier(fileIdentifier)
        .deleted(false)
        .provider(StorageConstant.PROVIDER_LOCAL)
        .build();
  }
}

