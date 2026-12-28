package io.github.natswarchuan.module.storage.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.HashMap;
import java.util.Locale;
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
    final String extensionMime = resolveMimeByExtension(fileName);
    if (Objects.nonNull(extensionMime)) {
      return extensionMime;
    }
    final String explicitMime = normalizeExplicitMimeType(candidateContentType);
    if (Objects.isNull(explicitMime)) {
      return StorageConstant.DEFAULT_CONTENT_TYPE;
    }
    if (isSafeNonActiveMimeType(explicitMime)) {
      return explicitMime;
    }
    return StorageConstant.DEFAULT_CONTENT_TYPE;
  }

  /** Looks up canonical MIME type strictly by file extension, or {@code null} when unknown. */
  public String resolveMimeByExtension(final String fileName) {
    if (Objects.isNull(fileName)) {
      return null;
    }
    final int lastDot = fileName.lastIndexOf(CommonConstant.DOT_SEPARATOR);
    if (lastDot < CommonConstant.ZERO) {
      return null;
    }
    final String ext = fileName.substring(lastDot + CommonConstant.ONE).toLowerCase(Locale.ROOT);
    return extensionToMimeMap.get(ext);
  }

  /** Rejects script-executable active MIME types supplied solely by untrusted clients. */
  public boolean isSafeNonActiveMimeType(final String mimeType) {
    final String lower = mimeType.toLowerCase(Locale.ROOT);
    if (lower.startsWith(CommonConstant.STR_TEXT_HTML)) {
      return false;
    }
    if (lower.startsWith(CommonConstant.STR_IMAGE_SVG_XML)) {
      return false;
    }
    if (lower.startsWith(StorageConstant.TOKEN_MIME_XHTML)) {
      return false;
    }
    if (lower.contains(StorageConstant.TOKEN_MIME_XML)) {
      return false;
    }
    return !lower.contains(StorageConstant.TOKEN_MIME_JAVASCRIPT);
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

