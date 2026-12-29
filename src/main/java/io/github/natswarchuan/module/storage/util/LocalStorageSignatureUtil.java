package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Pure stateless HMAC-SHA256 signing and constant-time verification utility for local storage
 * presigned download URLs ({@code /api/v1/storage/signed-download/{fileId}}).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class LocalStorageSignatureUtil {

  private LocalStorageSignatureUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves and validates the dedicated local signing secret (never reuses JWT secret). */
  public static String requireValidSigningSecret(final FileStorageProperties properties) {
    if (Objects.isNull(properties)) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, StorageConstant.ERR_LOCAL_SIGNING_SECRET);
    }
    if (Objects.isNull(properties.getLocal())) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, StorageConstant.ERR_LOCAL_SIGNING_SECRET);
    }
    final String secret = properties.getLocal().getSigningSecret();
    if (Objects.isNull(secret)) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, StorageConstant.ERR_LOCAL_SIGNING_SECRET);
    }
    if (secret.getBytes(StandardCharsets.UTF_8).length
        < StorageConstant.MIN_LOCAL_SIGNING_SECRET_BYTES) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, StorageConstant.ERR_LOCAL_SIGNING_SECRET);
    }
    return secret;
  }

  /** Computes canonical HMAC-SHA256 URL-safe Base64 signature over {@code tenant|fileId|expires}. */
  public static String computeSignature(
      final String signingSecret, final String canonicalPayload) {
    try {
      final Mac mac = Mac.getInstance(StorageConstant.ALGORITHM_HMAC_SHA256);
      mac.init(
          new SecretKeySpec(
              signingSecret.getBytes(StandardCharsets.UTF_8),
              StorageConstant.ALGORITHM_HMAC_SHA256));
      final byte[] digest = mac.doFinal(canonicalPayload.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, ex.getMessage());
    }
  }

  /** Builds canonical signing input string binding tenant, file ID, and UTC expiry epoch. */
  public static String buildCanonicalPayload(
      final String tenantId, final String fileId, final long expiresEpochSeconds) {
    final String safeTenant = Objects.requireNonNullElse(tenantId, CommonConstant.EMPTY_STRING);
    return safeTenant
        + CommonConstant.PIPE_SEPARATOR
        + fileId
        + CommonConstant.PIPE_SEPARATOR
        + expiresEpochSeconds;
  }

  /** Verifies URL expiry and constant-time HMAC signature; throws HTTP 403 on tamper/expiry. */
  public static void verifyOrThrow(
      final FileStorageProperties properties,
      final String fileId,
      final SignedDownloadCheckDto check) {
    if (Objects.isNull(check)) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_INVALID);
    }
    if (Objects.isNull(check.getSignature())) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_INVALID);
    }
    if (check.getExpiresEpochSeconds() < Instant.now().getEpochSecond()) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_EXPIRED);
    }
    final String secret = requireValidSigningSecret(properties);
    final String expected =
        computeSignature(
            secret,
            buildCanonicalPayload(
                check.getTenantId(), fileId, check.getExpiresEpochSeconds()));
    if (!ConstantTimeComparisonUtil.constantTimeEquals(expected, check.getSignature())) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_INVALID);
    }
  }
}
