package io.github.natswarchuan.module.storage.exception;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when storage configuration is invalid or missing required credentials (HTTP 400).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Getter
public class StorageConfigurationException extends BaseBusinessException {

  private final String propertyName;
  private final String reason;

  /**
   * Initializes a storage configuration exception.
   *
   * @param propertyName configuration property name
   * @param reason failure reason
   */
  public StorageConfigurationException(final String propertyName, final String reason) {
    this(io.github.natswarchuan.common.constant.ErrorConstant.ERR_STORAGE_CONFIG_INVALID, propertyName, reason);
  }

  /**
   * Initializes a storage configuration exception with an explicit localized error code.
   *
   * @param errorCode i18n error code key
   * @param propertyName configuration property or policy name
   * @param reason safe diagnostic reason
   */
  public StorageConfigurationException(
      final String errorCode, final String propertyName, final String reason) {
    super(StandardHttpStatus.BAD_REQUEST, errorCode, List.of(propertyName, reason));
    this.propertyName = propertyName;
    this.reason = reason;
  }
}

