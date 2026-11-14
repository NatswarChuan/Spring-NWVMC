package io.github.natswarchuan.module.storage.exception;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an underlying storage operation fails unexpectedly.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
public class StorageException extends BaseBusinessException {

  private final String operation;
  private final String targetIdentifier;

  /**
   * Initializes a storage exception with operation context and error details.
   *
   * @param operation name of the failed storage operation
   * @param targetIdentifier file identifier or path
   * @param detailMessage human-readable error cause
   */
  public StorageException(final String operation, final String targetIdentifier, final String detailMessage) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        StorageConstant.ERR_STORAGE_OPERATION_FAILED,
        List.of(operation, targetIdentifier, detailMessage)
    );
    this.operation = operation;
    this.targetIdentifier = targetIdentifier;
  }
}

