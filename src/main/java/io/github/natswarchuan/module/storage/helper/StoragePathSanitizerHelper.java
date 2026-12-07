package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * Enterprise helper sanitizing file names and storage paths against path traversal vulnerabilities (CWE-22).
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-08
 */
@AutoComponent
public final class StoragePathSanitizerHelper {

  /**
   * Sanitizes a raw filename by stripping path delimiters and illegal characters.
   *
   * @param rawFileName raw inbound file name
   * @return clean safe file name
   */
  public String sanitizeFileName(final String rawFileName) {
    if (Objects.isNull(rawFileName)) {
      return CommonConstant.STR_FILE_BIN;
    }
    final String trimmed = rawFileName.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.STR_FILE_BIN;
    }
    String cleanName = trimmed;
    final int lastSlash = cleanName.lastIndexOf(CommonConstant.SLASH_SEPARATOR);
    if (lastSlash >= CommonConstant.ZERO) {
      cleanName = cleanName.substring(lastSlash + CommonConstant.ONE);
    }
    final int lastBackslash = cleanName.lastIndexOf(CommonConstant.STR_SYMBOL_22);
    if (lastBackslash >= CommonConstant.ZERO) {
      cleanName = cleanName.substring(lastBackslash + CommonConstant.ONE);
    }
    final String sanitized =
        cleanName.replaceAll(CommonConstant.STR_A_Z_A_Z0_9_2, CommonConstant.UNDERSCORE_SEPARATOR);
    if (sanitized.isEmpty()) {
      return CommonConstant.STR_FILE_BIN;
    }
    return sanitized;
  }

  /**
   * Validates that a folder path contains no parent directory traversal tokens, drive letters, or
   * rooted path prefixes.
   *
   * @param folderPath relative directory path
   * @throws StorageConfigurationException if illegal path traversal is detected
   */
  public void validateSafePath(final String folderPath) {
    if (Objects.isNull(folderPath)) {
      return;
    }
    final String trimmed = folderPath.trim();
    if (trimmed.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
    if (trimmed.contains(CommonConstant.COLON_SEPARATOR)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
    if (trimmed.contains(CommonConstant.STR_SYMBOL_23)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
    if (trimmed.contains(CommonConstant.STR_SYMBOL_22)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
    if (trimmed.toLowerCase(Locale.ROOT).contains(SecurityConstant.PATH_TRAVERSAL_ENCODED)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
    if (trimmed.contains(CommonConstant.STR_0)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, CommonConstant.STR_NULL_BYTE_SEQUENCES_IN_PATHS_ARE_STR);
    }
  }

  /**
   * Validates that a single file identifier contains no directory separators or traversal tokens.
   *
   * @param fileIdentifier requested file identifier
   * @throws StorageConfigurationException when identifier attempts path traversal
   */
  public void validateFileIdentifierToken(final String fileIdentifier) {
    if (Objects.isNull(fileIdentifier)) {
      return;
    }
    validateSafePath(fileIdentifier);
    if (fileIdentifier.contains(CommonConstant.SLASH_SEPARATOR)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FILE_IDENTIFIER,
          CommonConstant.STR_PATH_TRAVERSAL_SEQUENCES_ARE_STRICTL);
    }
  }

  /**
   * Resolves a relative child path inside {@code baseDir} strictly enforcing canonical path
   * confinement.
   *
   * @param baseDir normalized base storage directory
   * @param relativeSegment relative folder or filename segment
   * @return canonical {@link Path} confined strictly beneath {@code baseDir}
   * @throws StorageConfigurationException when resolved path escapes {@code baseDir}
   */
  public Path resolveConfinedPath(final Path baseDir, final String relativeSegment) {
    final Path normalizedBase = baseDir.toAbsolutePath().normalize();
    if (Objects.isNull(relativeSegment)) {
      return normalizedBase;
    }
    final String trimmed = relativeSegment.trim();
    if (trimmed.isEmpty()) {
      return normalizedBase;
    }
    validateSafePath(trimmed);
    final Path resolved = normalizedBase.resolve(trimmed).toAbsolutePath().normalize();
    if (!resolved.startsWith(normalizedBase)) {
      throw new StorageConfigurationException(
          CommonConstant.STR_FOLDER_PATH, StorageConstant.ERR_LOCAL_PATH_OUTSIDE_ROOT);
    }
    return resolved;
  }

  /**
   * Extracts the file extension from a filename.
   *
   * @param fileName file name
   * @return lowercase extension without dot, or empty string
   */
  public String extractExtension(final String fileName) {
    if (Objects.isNull(fileName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final int lastDot = fileName.lastIndexOf(CommonConstant.DOT_SEPARATOR);
    if (lastDot < CommonConstant.ZERO) {
      return CommonConstant.EMPTY_STRING;
    }
    if (lastDot == fileName.length() - CommonConstant.ONE) {
      return CommonConstant.EMPTY_STRING;
    }
    return fileName.substring(lastDot + CommonConstant.ONE).toLowerCase(Locale.ROOT);
  }
}

