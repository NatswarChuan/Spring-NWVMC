package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.List;
import java.util.Objects;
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

  /**
   * Initializes a proxy invocation exception preserving the root cause {@link Throwable}.
   *
   * @param methodName name of the dynamic proxy method being invoked
   * @param cause root failure throwable
   */
  public ProxyInvocationException(final String methodName, final Throwable cause) {
    this(methodName, resolveDetailMessage(cause));
    if (Objects.nonNull(cause)) {
      initCause(cause);
    }
  }

  /**
   * Resolves a safe non-null message string from a throwable cause.
   *
   * @param cause root failure throwable
   * @return message text or class simple name
   */
  public static String resolveDetailMessage(final Throwable cause) {
    if (Objects.isNull(cause)) {
      return ErrorConstant.ERR_PROXY_INVOCATION;
    }
    if (Objects.nonNull(cause.getMessage())) {
      return cause.getMessage();
    }
    return cause.getClass().getSimpleName();
  }
}
