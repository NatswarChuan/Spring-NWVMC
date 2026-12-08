package io.github.natswarchuan.module.storage.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Enterprise helper validating inbound storage requests against size thresholds and permitted extensions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoComponent
@RequiredArgsConstructor
public final class StorageValidationHelper {

  private final FileStorageProperties properties;
  private final StoragePathSanitizerHelper pathSanitizerHelper;

  /**
   * Validates file upload size and extension compliance.
   *
   * @param requestDto inbound upload request descriptor
   */
  public void validateUploadRequest(final FileUploadRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageConfigurationException(CommonConstant.STR_REQUEST_DTO, CommonConstant.STR_UPLOAD_REQUEST_DESCRIPTOR_MUST_NOT_B);
    }
    final long maxAllowed = properties.getMaxFileSize();
    final long declaredSize = requestDto.getSizeBytes();
    final long actualSize = resolveActualByteLength(requestDto, declaredSize);
    final long effectiveSize = Math.max(declaredSize, actualSize);
    if (isSizeLimitExceeded(effectiveSize, maxAllowed)) {
      throw new StoragePayloadLimitExceededException(effectiveSize, maxAllowed);
    }
    validateExtensionIfConfigured(requestDto.getOriginalFileName(), properties.getAllowedExtensions());
  }

  /** Returns byte array length when pre-buffered bytes exist, otherwise {@code fallbackSize}. */
  public long resolveActualByteLength(
      final FileUploadRequestDto requestDto, final long fallbackSize) {
    if (Objects.isNull(requestDto.getContentBytes())) {
      return fallbackSize;
    }
    return requestDto.getContentBytes().length;
  }

  /**
   * Checks whether the file size exceeds a positive configured maximum limit.
   *
   * @param size payload size in bytes
   * @param maxAllowed maximum allowed bytes
   * @return true if limit is active and exceeded
   */
  public boolean isSizeLimitExceeded(final long size, final long maxAllowed) {
    if (maxAllowed <= 0L) {
      return false;
    }
    return size > maxAllowed;
  }

  /**
   * Validates that the file extension belongs to the configured allowed extensions list.
   *
   * @param originalFileName original file name
   * @param allowedExtensions list of allowed extensions
   */
  public void validateExtensionIfConfigured(
      final String originalFileName,
      final List<String> allowedExtensions) {
    if (Objects.isNull(allowedExtensions)) {
      return;
    }
    if (allowedExtensions.isEmpty()) {
      return;
    }
    final String ext = pathSanitizerHelper.extractExtension(originalFileName);
    final boolean matches = allowedExtensions.stream().anyMatch(e -> e.equalsIgnoreCase(ext));
    if (!matches) {
      throw new StorageConfigurationException(CommonConstant.STR_ALLOWED_EXTENSIONS, CommonConstant.STR_FILE_EXTENSION + ext + CommonConstant.STR_IS_NOT_PERMITTED);
    }
  }
}

