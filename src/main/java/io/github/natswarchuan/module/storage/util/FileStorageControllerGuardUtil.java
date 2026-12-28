package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import java.util.Objects;

/**
 * Pure stateless guardrail utility enforcing authenticated access and pre-buffering multipart byte
 * limits for {@link io.github.natswarchuan.module.storage.controller.FileStorageController}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class FileStorageControllerGuardUtil {

  private FileStorageControllerGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Rejects unauthenticated callers when container security properties are bound and active.
   *
   * @param frameworkProperties bound framework properties (nullable in standalone unit tests)
   */
  public static void assertAuthenticatedIfSecurityEnabled(
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      return;
    }
    final SecurityPolicyProperties security = frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return;
    }
    if (!security.isEnabled()) {
      return;
    }
    if (!SecurityRuntimeBridge.isAuthenticated()) {
      throw new UnauthorizedBusinessException(SecurityConstant.MSG_UNAUTHORIZED);
    }
  }

  /**
   * Verifies multipart size metadata against configured max bytes before allocating payload buffers.
   *
   * @param frameworkProperties bound framework properties (nullable)
   * @param declaredSizeBytes reported uploaded file byte count
   */
  public static void assertPreUploadSizeWithinLimit(
      final ControllerToApiProperties frameworkProperties, final long declaredSizeBytes) {
    final long maxBytes = resolveConfiguredMaxBytes(frameworkProperties);
    if (maxBytes <= CommonConstant.ZERO_LONG) {
      return;
    }
    if (declaredSizeBytes > maxBytes) {
      throw new StoragePayloadLimitExceededException(declaredSizeBytes, maxBytes);
    }
  }

  /** Reads configured storage max upload bytes or returns the default constant. */
  public static long resolveConfiguredMaxBytes(final ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES;
    }
    final FileStorageProperties storageProps = props.getStorage();
    if (Objects.isNull(storageProps)) {
      return StorageConstant.DEFAULT_MAX_FILE_SIZE_BYTES;
    }
    return storageProps.getMaxFileSize();
  }
}
