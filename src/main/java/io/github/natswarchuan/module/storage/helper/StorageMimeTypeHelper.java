package io.github.natswarchuan.module.storage.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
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
    extensionToMimeMap.put(CommonConstant.STR_PDF, CommonConstant.STR_APPLICATION_PDF);
    extensionToMimeMap.put(CommonConstant.STR_JSON, CommonConstant.STR_APPLICATION_JSON);
    extensionToMimeMap.put(CommonConstant.STR_XML, CommonConstant.STR_APPLICATION_XML);
    extensionToMimeMap.put(CommonConstant.STR_TXT, CommonConstant.STR_TEXT_PLAIN);
    extensionToMimeMap.put(CommonConstant.STR_CSV, CommonConstant.STR_TEXT_CSV);
    extensionToMimeMap.put(CommonConstant.STR_HTML_2, CommonConstant.STR_TEXT_HTML);
    extensionToMimeMap.put(CommonConstant.STR_PNG, CommonConstant.STR_IMAGE_PNG);
    extensionToMimeMap.put(CommonConstant.STR_JPG, CommonConstant.STR_IMAGE_JPEG);
    extensionToMimeMap.put(CommonConstant.STR_JPEG, CommonConstant.STR_IMAGE_JPEG);
    extensionToMimeMap.put(CommonConstant.STR_GIF, CommonConstant.STR_IMAGE_GIF);
    extensionToMimeMap.put(CommonConstant.STR_SVG, CommonConstant.STR_IMAGE_SVG_XML);
    extensionToMimeMap.put(CommonConstant.STR_ZIP, CommonConstant.STR_APPLICATION_ZIP);
    extensionToMimeMap.put(CommonConstant.STR_GZ, CommonConstant.STR_APPLICATION_GZIP);
    extensionToMimeMap.put(CommonConstant.STR_TAR, CommonConstant.STR_APPLICATION_X_TAR);
  }

  /**
   * Resolves the MIME content type from a filename or explicitly provided candidate type.
   *
   * @param fileName file name
   * @param candidateContentType optional candidate content type
   * @return resolved safe MIME content type
   */
  public String resolveContentType(final String fileName, final String candidateContentType) {
    final String explicitMime = normalizeExplicitMimeType(candidateContentType);
    if (Objects.nonNull(explicitMime)) {
      return explicitMime;
    }
    if (Objects.isNull(fileName)) {
      return StorageConstant.DEFAULT_CONTENT_TYPE;
    }
    final int lastDot = fileName.lastIndexOf(CommonConstant.DOT_SEPARATOR);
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

  /**
   * Returns a normalized non-default MIME type string when explicitly provided by caller.
   *
   * @param candidateContentType candidate MIME type string
   * @return trimmed non-default MIME type or {@code null}
   */
  public String normalizeExplicitMimeType(final String candidateContentType) {
    if (Objects.isNull(candidateContentType)) {
      return null;
    }
    final String trimmed = candidateContentType.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (trimmed.equals(StorageConstant.DEFAULT_CONTENT_TYPE)) {
      return null;
    }
    return trimmed;
  }
}

