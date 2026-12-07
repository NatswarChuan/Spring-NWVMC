package io.github.natswarchuan.module.security.exception;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.BaseBusinessException;

/**
 * Fail-closed business exception thrown when dynamic database RBAC policy snapshots cannot be
 * loaded from persistence and no last-known-good snapshot is available (HTTP 503).
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class DatabaseRbacUnavailableException extends BaseBusinessException {

  /** Initializes a 503 Service Unavailable database-RBAC exception with standardized error code. */
  public DatabaseRbacUnavailableException() {
    super(
        StandardHttpStatus.SERVICE_UNAVAILABLE,
        SecurityConstant.ERR_DB_RBAC_UNAVAILABLE,
        SecurityConstant.MSG_DB_RBAC_UNAVAILABLE);
  }
}
