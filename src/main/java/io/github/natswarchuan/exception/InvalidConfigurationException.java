package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Fail-Fast startup exception raised when framework configuration properties or entity
 * declarations violate structural, security, or boundary invariants.
 *
 * <p>Surfaces exact offending properties or entity classes together with corrective remediation
 * guidance during application bootstrap before unsafe defaults reach production traffic.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public class InvalidConfigurationException extends BaseBusinessException {

  /**
   * Initializes a Fail-Fast configuration exception with a standardized error code and remediation
   * message.
   *
   * @param errorCode standardized configuration diagnostic code
   * @param message actionable diagnostic message detailing offending setting and corrective step
   */
  public InvalidConfigurationException(final String errorCode, final String message) {
    super(StandardHttpStatus.INTERNAL_SERVER_ERROR, errorCode, message);
  }
}
