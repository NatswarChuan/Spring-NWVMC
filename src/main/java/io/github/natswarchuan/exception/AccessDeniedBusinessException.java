package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an authenticated user is forbidden from performing an operation (HTTP 403 Forbidden).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class AccessDeniedBusinessException extends BaseBusinessException {

  private final String entityName;
  private final String operation;

  /**
   * Initializes a new access denied exception with entity and operation context.
   *
   * @param entityName name of the protected entity
   * @param operation target business operation being denied
   */
  public AccessDeniedBusinessException(final String entityName, final String operation) {
    this(entityName, operation, SecurityConstant.ERR_FORBIDDEN);
  }

  /**
   * Initializes an access denied exception with entity context, operation detail, and explicit
   * error code.
   *
   * @param entityName name of the protected entity or policy
   * @param operation target business operation or denial explanation
   * @param errorCode i18n error code key
   */
  public AccessDeniedBusinessException(
      final String entityName, final String operation, final String errorCode) {
    super(StandardHttpStatus.FORBIDDEN, errorCode, List.of(entityName, operation));
    this.entityName = entityName;
    this.operation = operation;
  }
}
