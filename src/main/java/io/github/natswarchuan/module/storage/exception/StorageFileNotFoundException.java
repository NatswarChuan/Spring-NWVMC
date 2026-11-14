package io.github.natswarchuan.module.storage.exception;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a requested file cannot be found in the storage provider (HTTP 404).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
public class StorageFileNotFoundException extends BaseBusinessException {

  private final String fileIdentifier;

  /**
   * Initializes a storage file not found exception.
   *
   * @param fileIdentifier unique file identifier or relative storage path
   */
  public StorageFileNotFoundException(final String fileIdentifier) {
    super(
        StandardHttpStatus.NOT_FOUND,
        StorageConstant.ERR_STORAGE_FILE_NOT_FOUND,
        List.of(fileIdentifier)
    );
    this.fileIdentifier = fileIdentifier;
  }
}

