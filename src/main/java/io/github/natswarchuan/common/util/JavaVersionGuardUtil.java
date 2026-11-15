package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.UnsupportedJavaVersionException;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java runtime guard enforcing strict JVM version boundaries (Java 21 LTS or higher).
 *
 * <p>Rejects any execution attempt on JDK versions strictly below 21 (e.g. Java 8, 11, 17)
 * immediately during bootstrap before any framework subsystem initializes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class JavaVersionGuardUtil {

  static {
    enforceJava21OrHigher();
  }

  private JavaVersionGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Enforces that current JVM is Java 21 or higher, throwing {@link UnsupportedJavaVersionException} otherwise.
   */
  public static void enforceJava21OrHigher() {
    validateVersion(CommonConstant.DETECTED_JAVA_MAJOR_VERSION);
  }

  /**
   * Validates a specific major version against the framework's minimum requirement of Java 21.
   *
   * @param majorVersion numeric major Java version
   * @throws UnsupportedJavaVersionException if majorVersion is strictly less than 21
   */
  public static void validateVersion(final int majorVersion) {
    if (majorVersion < CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION) {
      final String errorMsg = CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + majorVersion;
      log.error(errorMsg);
      throw new UnsupportedJavaVersionException(majorVersion);
    }
  }

  /**
   * Checks whether the current runtime is running on Java 21 or higher.
   *
   * @return true if current Java major version is 21 or higher
   */
  public static boolean isJava21OrHigher() {
    return CommonConstant.DETECTED_JAVA_MAJOR_VERSION >= CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
  }

  /**
   * Gets the detected Java major version of the current JVM.
   *
   * @return numeric Java major version
   */
  public static int getDetectedJavaMajorVersion() {
    return CommonConstant.DETECTED_JAVA_MAJOR_VERSION;
  }

  /**
   * Resolves the current JVM major version using Runtime.version() with fallback to system properties.
   *
   * @return numeric Java major version
   */
  public static int resolveCurrentJavaMajorVersion() {
    try {
      return Runtime.version().feature();
    } catch (final Throwable ignored) {
      // Fallback for non-standard environments
    }
    return parseJavaSpecificationVersion(System.getProperty(CommonConstant.PROP_JAVA_SPEC_VERSION));
  }

  /**
   * Parses a specification version string into its major version integer.
   *
   * @param specVersion specification version string
   * @return parsed major version or minimum required Java version fallback
   */
  public static int parseJavaSpecificationVersion(final String specVersion) {
    if (Objects.isNull(specVersion)) {
      return CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
    }
    final String trimmed = specVersion.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
    }
    try {
      if (trimmed.startsWith(CommonConstant.LEGACY_JAVA_VERSION_PREFIX)) {
        return Integer.parseInt(trimmed.substring(CommonConstant.TWO));
      }
      final int dotIdx = trimmed.indexOf(CommonConstant.DOT_SEPARATOR);
      if (dotIdx > CommonConstant.ZERO) {
        return Integer.parseInt(trimmed.substring(CommonConstant.ZERO, dotIdx));
      }
      return Integer.parseInt(trimmed);
    } catch (final NumberFormatException ex) {
      return CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
    }
  }
}

