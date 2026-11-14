package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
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
    super(
        StandardHttpStatus.FORBIDDEN,
        SecurityConstant.ERR_FORBIDDEN,
        List.of(entityName, operation)
    );
    this.entityName = entityName;
    this.operation = operation;
  }
}
