package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an unexpected failure occurs during Java Dynamic Proxy dispatching (HTTP 500).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class ProxyInvocationException extends BaseBusinessException {

  private final String methodName;

  /**
   * Initializes a new proxy invocation exception.
   *
   * @param methodName name of the dynamic proxy method being invoked
   * @param detailMessage detailed description of the invocation failure
   */
  public ProxyInvocationException(final String methodName, final String detailMessage) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        ErrorConstant.ERR_PROXY_INVOCATION,
        List.of(methodName, detailMessage)
    );
    this.methodName = methodName;
  }
}
