package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookAuditConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import java.util.Deque;
import java.util.Objects;

/**
 * Pure Java bounded deque utility preventing unbounded memory growth in webhook audit logs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class WebhookAuditDequeUtil {

  private WebhookAuditDequeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Appends a delivery receipt to a concurrent deque while evicting oldest entries once the
   * maximum capacity threshold is reached.
   *
   * @param history target concurrent deque
   * @param receipt delivery receipt to record
   */
  public static void offerBoundedReceipt(
      final Deque<WebhookDeliveryReceiptDto> history, final WebhookDeliveryReceiptDto receipt) {
    if (Objects.isNull(history)) {
      return;
    }
    if (Objects.isNull(receipt)) {
      return;
    }
    while (history.size() >= WebhookAuditConstant.MAX_AUDIT_HISTORY_SIZE) {
      history.pollFirst();
    }
    history.offerLast(receipt);
  }
}

