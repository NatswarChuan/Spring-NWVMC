package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.custom.UnsupportedJavaVersionException;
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
public final class JavaVersionGuardHelper {

  private static final int DETECTED_MAJOR_VERSION = resolveCurrentJavaMajorVersion();

  static {
    enforceJava21OrHigher();
  }

  private JavaVersionGuardHelper() {
    // Utility guard class - prevent instantiation
  }

  /**
   * Enforces that current JVM is Java 21 or higher, throwing {@link UnsupportedJavaVersionException} otherwise.
   */
  public static void enforceJava21OrHigher() {
    validateVersion(DETECTED_MAJOR_VERSION);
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
    return DETECTED_MAJOR_VERSION >= CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
  }

  /**
   * Gets the detected Java major version of the current JVM.
   *
   * @return numeric Java major version
   */
  public static int getDetectedJavaMajorVersion() {
    return DETECTED_MAJOR_VERSION;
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

    final String specVersion = System.getProperty("java.specification.version");
    if (Objects.nonNull(specVersion)) {
      final String trimmed = specVersion.trim();
      if (!trimmed.isEmpty()) {
        try {
          if (trimmed.startsWith("1.")) {
            return Integer.parseInt(trimmed.substring(2));
          }
          final int dotIdx = trimmed.indexOf('.');
          if (dotIdx > 0) {
            return Integer.parseInt(trimmed.substring(0, dotIdx));
          }
          return Integer.parseInt(trimmed);
        } catch (final NumberFormatException ex) {
          log.warn("Failed parsing java.specification.version '{}': {}", specVersion, ex.getMessage());
        }
      }
    }
    return CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION;
  }
}

