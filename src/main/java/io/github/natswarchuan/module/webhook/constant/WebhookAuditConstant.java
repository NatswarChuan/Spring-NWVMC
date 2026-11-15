package io.github.natswarchuan.module.webhook.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Bounded retention constants for outbound webhook delivery audit history.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class WebhookAuditConstant {

  private WebhookAuditConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Maximum retained delivery audit receipts in memory to prevent unbounded heap growth. */
  public static final int MAX_AUDIT_HISTORY_SIZE = 1000;
}

