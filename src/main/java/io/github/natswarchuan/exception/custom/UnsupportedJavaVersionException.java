package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.base.BaseBusinessException;

/**
 * Custom exception raised when the framework detects a host JVM version strictly below Java 21.
 *
 * <p>Enforces the architectural mandate that Java 21 (LTS) or higher is required.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class UnsupportedJavaVersionException extends BaseBusinessException {

  /**
   * Initializes exception with detected Java runtime version string.
   *
   * @param detectedVersion detected JVM version string or integer
   */
  public UnsupportedJavaVersionException(final String detectedVersion) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        CommonConstant.ERR_UNSUPPORTED_JAVA_VERSION,
        CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + detectedVersion
    );
  }

  /**
   * Initializes exception with detected integer major version.
   *
   * @param majorVersion detected JVM major version number
   */
  public UnsupportedJavaVersionException(final int majorVersion) {
    this(String.valueOf(majorVersion));
  }
}

