package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.util.Objects;

/**
 * Enterprise helper sanitizing file names and storage paths against path traversal vulnerabilities (CWE-22).
 *
 * @author NatswarChuan
 * @version 0.0.1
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
      return "file.bin";
    }
    final String trimmed = rawFileName.trim();
    if (trimmed.isEmpty()) {
      return "file.bin";
    }
    String cleanName = trimmed;
    final int lastSlash = cleanName.lastIndexOf(CommonConstant.SLASH_SEPARATOR);
    if (lastSlash >= 0) {
      cleanName = cleanName.substring(lastSlash + 1);
    }
    final int lastBackslash = cleanName.lastIndexOf("\\");
    if (lastBackslash >= 0) {
      cleanName = cleanName.substring(lastBackslash + 1);
    }
    final String sanitized = cleanName.replaceAll("[^a-zA-Z0-9._-]", CommonConstant.UNDERSCORE_SEPARATOR);
    if (sanitized.isEmpty()) {
      return "file.bin";
    }
    return sanitized;
  }

  /**
   * Validates that a folder path contains no parent directory traversal tokens.
   *
   * @param folderPath relative directory path
   * @throws StorageConfigurationException if illegal path traversal is detected
   */
  public void validateSafePath(final String folderPath) {
    if (Objects.isNull(folderPath)) {
      return;
    }
    if (folderPath.contains("..")) {
      throw new StorageConfigurationException("folderPath", "Path traversal sequences (..) are strictly prohibited");
    }
    if (folderPath.contains("\0")) {
      throw new StorageConfigurationException("folderPath", "Null byte sequences in paths are strictly prohibited");
    }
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
    if (lastDot < 0) {
      return CommonConstant.EMPTY_STRING;
    }
    if (lastDot == fileName.length() - 1) {
      return CommonConstant.EMPTY_STRING;
    }
    return fileName.substring(lastDot + 1).toLowerCase();
  }
}

