package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when a request parameter, path expression, or data type is invalid (HTTP 400 Bad Request).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class InvalidParameterException extends BaseBusinessException {

  private final String parameterName;

  /**
   * Initializes a new invalid parameter exception.
   *
   * @param parameterName name of the invalid request parameter or field
   * @param detailMessage detailed description explaining why the parameter was rejected
   */
  public InvalidParameterException(final String parameterName, final String detailMessage) {
    super(
        StandardHttpStatus.BAD_REQUEST,
        ErrorConstant.ERR_INVALID_PARAMETER,
        List.of(parameterName, detailMessage)
    );
    this.parameterName = parameterName;
  }
}
