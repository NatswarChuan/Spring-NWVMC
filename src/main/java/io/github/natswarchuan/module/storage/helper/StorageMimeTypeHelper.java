package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Enterprise helper resolving standardized MIME content types from filenames and extensions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoComponent
public final class StorageMimeTypeHelper {

  private final Map<String, String> extensionToMimeMap;

  /**
   * Initializes the helper with standard MIME mappings.
   */
  public StorageMimeTypeHelper() {
    this.extensionToMimeMap = new HashMap<>();
    extensionToMimeMap.put("pdf", "application/pdf");
    extensionToMimeMap.put("json", "application/json");
    extensionToMimeMap.put("xml", "application/xml");
    extensionToMimeMap.put("txt", "text/plain");
    extensionToMimeMap.put("csv", "text/csv");
    extensionToMimeMap.put("html", "text/html");
    extensionToMimeMap.put("png", "image/png");
    extensionToMimeMap.put("jpg", "image/jpeg");
    extensionToMimeMap.put("jpeg", "image/jpeg");
    extensionToMimeMap.put("gif", "image/gif");
    extensionToMimeMap.put("svg", "image/svg+xml");
    extensionToMimeMap.put("zip", "application/zip");
    extensionToMimeMap.put("gz", "application/gzip");
    extensionToMimeMap.put("tar", "application/x-tar");
  }

  /**
   * Resolves the MIME content type from a filename or explicitly provided candidate type.
   *
   * @param fileName file name
   * @param candidateContentType optional candidate content type
   * @return resolved safe MIME content type
   */
  public String resolveContentType(final String fileName, final String candidateContentType) {
    if (Objects.nonNull(candidateContentType)) {
      final String trimmed = candidateContentType.trim();
      if (!trimmed.isEmpty()) {
        if (!trimmed.equals(StorageConstant.DEFAULT_CONTENT_TYPE)) {
          return trimmed;
        }
      }
    }
    if (Objects.isNull(fileName)) {
      return StorageConstant.DEFAULT_CONTENT_TYPE;
    }
    final int lastDot = fileName.lastIndexOf(".");
    if (lastDot < 0) {
      return StorageConstant.DEFAULT_CONTENT_TYPE;
    }
    final String ext = fileName.substring(lastDot + 1).toLowerCase();
    final String mapped = extensionToMimeMap.get(ext);
    if (Objects.nonNull(mapped)) {
      return mapped;
    }
    return StorageConstant.DEFAULT_CONTENT_TYPE;
  }
}

