package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Objects;

/**
 * Pure utility resolving the active Spring-NWVMC framework release version from package manifest
 * metadata with safe compile-time constant fallback during exploded classpath execution and tests.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class FrameworkVersionUtil {

  private FrameworkVersionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the active Spring-NWVMC artifact version string.
   *
   * @return semantic version string (never blank)
   */
  public static String resolveVersion() {
    final Package pkg = FrameworkVersionUtil.class.getPackage();
    if (Objects.isNull(pkg)) {
      return CommonConstant.FRAMEWORK_VERSION;
    }
    final String implVersion = pkg.getImplementationVersion();
    if (Objects.isNull(implVersion)) {
      return CommonConstant.FRAMEWORK_VERSION;
    }
    final String trimmed = implVersion.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.FRAMEWORK_VERSION;
    }
    return trimmed;
  }
}
