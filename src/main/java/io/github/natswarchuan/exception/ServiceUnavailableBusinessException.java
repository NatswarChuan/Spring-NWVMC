package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a backing dependency or distributed store is temporarily
 * unavailable (HTTP 503 Service Unavailable).
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
public class ServiceUnavailableBusinessException extends BaseBusinessException {

  private final String dependencyName;

  /**
   * Initializes a service unavailable exception for the named dependency.
   *
   * @param dependencyName name of the unavailable dependency or subsystem
   * @param detailMessage safe diagnostic summary for server logs
   */
  public ServiceUnavailableBusinessException(
      final String dependencyName, final String detailMessage) {
    super(
        StandardHttpStatus.SERVICE_UNAVAILABLE,
        ErrorConstant.ERR_SERVICE_UNAVAILABLE,
        List.of(dependencyName, detailMessage));
    this.dependencyName = dependencyName;
  }

  /**
   * Initializes a service unavailable exception with an explicit localized error code.
   *
   * @param errorCode i18n error code key
   * @param dependencyName name of the unavailable dependency or subsystem
   * @param detailMessage safe diagnostic summary
   */
  public ServiceUnavailableBusinessException(
      final String errorCode, final String dependencyName, final String detailMessage) {
    super(
        StandardHttpStatus.SERVICE_UNAVAILABLE,
        errorCode,
        List.of(dependencyName, detailMessage));
    this.dependencyName = dependencyName;
  }
}
