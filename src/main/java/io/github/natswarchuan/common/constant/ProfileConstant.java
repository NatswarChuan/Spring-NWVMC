package io.github.natswarchuan.common.constant;

/**
 * Standardized Spring Profile identifiers for multi-environment lifecycle management.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class ProfileConstant {

  private ProfileConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Profile identifier for local developer environments. */
  public static final String LOCAL = "local";

  /** Profile identifier for shared development and integration environments. */
  public static final String DEV = "dev";

  /** Profile identifier for automated testing and CI execution. */
  public static final String TEST = "test";

  /** Profile identifier for pre-production and user acceptance testing (UAT). */
  public static final String STAGING = "staging";

  /** Profile identifier for live production environments. */
  public static final String PROD = "prod";

  /** Profile expression matching either local or development environments. */
  public static final String LOCAL_OR_DEV = "local | dev";

  /** Profile expression matching either staging or production environments. */
  public static final String STAGING_OR_PROD = "staging | prod";
}
