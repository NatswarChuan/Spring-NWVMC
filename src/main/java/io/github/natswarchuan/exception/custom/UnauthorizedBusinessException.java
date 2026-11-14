package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a request lacks valid authentication credentials (HTTP 401 Unauthorized).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class UnauthorizedBusinessException extends BaseBusinessException {

  private final String detailMessage;

  /**
   * Initializes a new unauthorized business exception.
   *
   * @param detailMessage detailed description explaining why authentication failed
   */
  public UnauthorizedBusinessException(final String detailMessage) {
    super(
        StandardHttpStatus.UNAUTHORIZED,
        SecurityConstant.ERR_UNAUTHORIZED,
        List.of(detailMessage)
    );
    this.detailMessage = detailMessage;
  }
}
