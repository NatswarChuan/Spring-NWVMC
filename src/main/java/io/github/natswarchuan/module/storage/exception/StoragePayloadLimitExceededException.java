package io.github.natswarchuan.module.storage.exception;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an uploaded file exceeds the configured maximum allowable size (HTTP 413).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
public class StoragePayloadLimitExceededException extends BaseBusinessException {

  private final long actualSizeBytes;
  private final long allowableSizeBytes;

  /**
   * Initializes a payload limit exceeded exception.
   *
   * @param actualSizeBytes actual file size in bytes
   * @param allowableSizeBytes maximum allowable size limit in bytes
   */
  public StoragePayloadLimitExceededException(final long actualSizeBytes, final long allowableSizeBytes) {
    super(
        StandardHttpStatus.PAYLOAD_TOO_LARGE,
        StorageConstant.ERR_STORAGE_PAYLOAD_TOO_LARGE,
        List.of(String.valueOf(actualSizeBytes), String.valueOf(allowableSizeBytes))
    );
    this.actualSizeBytes = actualSizeBytes;
    this.allowableSizeBytes = allowableSizeBytes;
  }
}

