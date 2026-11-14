package io.github.natswarchuan.module.webhook.exception;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom business exception thrown when a webhook dispatch fails or has invalid configuration.
 * Carries HTTP status 502 Bad Gateway to signify downstream webhook delivery failure.
 *
 * @author NatswarChuan
 */
public class WebhookDeliveryException extends BaseBusinessException {

  /**
   * Initializes webhook delivery exception with detailed message.
   *
   * @param message human readable error description
   */
  public WebhookDeliveryException(final String message) {
    super(StandardHttpStatus.BAD_GATEWAY, WebhookConstant.ERR_WEBHOOK_DELIVERY_FAILED, message);
  }

  /**
   * Initializes webhook delivery exception with custom status and error code.
   *
   * @param httpStatus the HTTP status code
   * @param errorCode the error code identifier
   * @param message human readable error description
   */
  public WebhookDeliveryException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final String message) {
    super(httpStatus, errorCode, message);
  }
}

