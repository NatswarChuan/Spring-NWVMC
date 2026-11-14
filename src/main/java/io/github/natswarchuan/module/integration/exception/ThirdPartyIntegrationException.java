package io.github.natswarchuan.module.integration.exception;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import java.util.Objects;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when an outbound HTTP request to a third-party partner fails.
 *
 * <p>Carries HTTP 502 BAD_GATEWAY to cleanly indicate external partner failure rather than internal application fault.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class ThirdPartyIntegrationException extends BaseBusinessException {

  /**
   * Constructs ThirdPartyIntegrationException with default message.
   */
  public ThirdPartyIntegrationException() {
    super(
        StandardHttpStatus.BAD_GATEWAY,
        ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED,
        ThirdPartyIntegrationConstant.MSG_THIRD_PARTY_CALL_FAILED
    );
  }

  /**
   * Constructs ThirdPartyIntegrationException with specific service name and detail.
   *
   * @param serviceName external partner or system name
   * @param detail failure detail
   */
  public ThirdPartyIntegrationException(final String serviceName, final String detail) {
    super(
        StandardHttpStatus.BAD_GATEWAY,
        ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED,
        ThirdPartyIntegrationConstant.MSG_FAIL_PREFIX + serviceName
            + ThirdPartyIntegrationConstant.MSG_FAIL_DELIMITER + detail
    );
  }

  /**
   * Constructs ThirdPartyIntegrationException with underlying cause.
   *
   * @param serviceName external partner name
   * @param cause underlying cause
   */
  public ThirdPartyIntegrationException(final String serviceName, final Throwable cause) {
    super(
        StandardHttpStatus.BAD_GATEWAY,
        ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED,
        ThirdPartyIntegrationConstant.MSG_FAIL_PREFIX + serviceName
            + ThirdPartyIntegrationConstant.MSG_FAIL_SUFFIX
    );
    if (Objects.nonNull(cause)) {
      initCause(cause);
    }
  }
}
