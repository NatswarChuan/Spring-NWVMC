package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.LocalPresignedRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Pure stateless HMAC-SHA256 signing and constant-time verification utility for local storage
 * presigned download URLs ({@code /api/v1/storage/signed-download/{fileId}}).
 *
 * <p>Uses length-prefixed canonical encoding binding HTTP verb, tenant ID, file ID, and UTC
 * expiry epoch seconds.
 *
 * @author NatswarChuan
 * @version 0.1.8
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

  /** Rejects file identifiers containing delimiter characters or blank values. */
  public static void assertSafeFileIdentifier(final String fileId) {
    if (Objects.isNull(fileId)) {
      throw new StorageConfigurationException(
          StorageConstant.PARAM_FILE_ID, StorageConstant.ERR_LOCAL_FILE_ID_DELIMITER);
    }
    if (fileId.isBlank()) {
      throw new StorageConfigurationException(
          StorageConstant.PARAM_FILE_ID, StorageConstant.ERR_LOCAL_FILE_ID_DELIMITER);
    }
    if (fileId.contains(StorageConstant.LOCAL_SIG_DELIMITER)) {
      throw new StorageConfigurationException(
          StorageConstant.PARAM_FILE_ID, StorageConstant.ERR_LOCAL_FILE_ID_DELIMITER);
    }
  }

  /** Enforces HTTP {@code GET}-only signing for local storage presigned URLs. */
  public static String requireGetMethodForLocal(final String requestedMethod) {
    final String resolved = LocalDiskFileUtil.resolveEffectiveHttpMethod(requestedMethod);
    if (!Objects.equals(resolved, CommonConstant.HTTP_METHOD_GET)) {
      throw new StorageConfigurationException(
          ErrorConstant.ERR_STORAGE_METHOD_NOT_ALLOWED,
          StorageConstant.PROVIDER_LOCAL,
          StorageConstant.ERR_LOCAL_PRESIGN_GET_ONLY);
    }
    return resolved;
  }

  /** Computes canonical HMAC-SHA256 URL-safe Base64 signature over length-prefixed payload. */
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
          StorageConstant.CONFIG_LOCAL_SIGNING_SECRET, StorageConstant.ERR_LOCAL_SIGNING_FAILED);
    }
  }

  /** Encodes a single field as {@code <byteLength>:<value>} preventing delimiter collisions. */
  public static String encodeLengthPrefixed(final String raw) {
    final String safe = Objects.requireNonNullElse(raw, CommonConstant.EMPTY_STRING);
    return safe.getBytes(StandardCharsets.UTF_8).length + CommonConstant.COLON_SEPARATOR + safe;
  }

  /**
   * Builds length-prefixed canonical signing payload binding HTTP verb, tenant, file ID, and UTC
   * expiry epoch seconds.
   */
  public static String buildCanonicalPayload(
      final String fileId, final SignedDownloadCheckDto check) {
    assertSafeFileIdentifier(fileId);
    final String method = normalizeVerb(check.getHttpMethod());
    final String tenant = Objects.requireNonNullElse(check.getTenantId(), CommonConstant.EMPTY_STRING);
    final String expires = String.valueOf(check.getExpiresEpochSeconds());
    return encodeLengthPrefixed(method)
        + CommonConstant.PIPE_SEPARATOR
        + encodeLengthPrefixed(tenant)
        + CommonConstant.PIPE_SEPARATOR
        + encodeLengthPrefixed(fileId)
        + CommonConstant.PIPE_SEPARATOR
        + encodeLengthPrefixed(expires);
  }

  /** Normalizes verification HTTP verb defaulting blank values to {@code GET}. */
  public static String normalizeVerb(final String rawMethod) {
    if (Objects.isNull(rawMethod)) {
      return CommonConstant.HTTP_METHOD_GET;
    }
    if (rawMethod.isBlank()) {
      return CommonConstant.HTTP_METHOD_GET;
    }
    return rawMethod.trim().toUpperCase(Locale.ROOT);
  }

  /** Verifies expiry window, GET verb, delimiter safety, and constant-time HMAC signature. */
  public static void verifyOrThrow(
      final FileStorageProperties properties,
      final String fileId,
      final SignedDownloadCheckDto check) {
    if (Objects.isNull(check)) {
      throw deniedInvalid(fileId);
    }
    if (Objects.isNull(check.getSignature())) {
      throw deniedInvalid(fileId);
    }
    assertSafeFileIdForVerify(fileId);
    final String method = normalizeVerb(check.getHttpMethod());
    if (!Objects.equals(method, CommonConstant.HTTP_METHOD_GET)) {
      throw deniedInvalid(fileId);
    }
    assertExpiryWithinWindow(fileId, check.getExpiresEpochSeconds());
    final String secret = requireValidSigningSecret(properties);
    final SignedDownloadCheckDto normalized =
        SignedDownloadCheckDto.builder()
            .tenantId(check.getTenantId())
            .expiresEpochSeconds(check.getExpiresEpochSeconds())
            .signature(check.getSignature())
            .httpMethod(method)
            .build();
    final String expected = computeSignature(secret, buildCanonicalPayload(fileId, normalized));
    if (!ConstantTimeComparisonUtil.constantTimeEquals(expected, check.getSignature())) {
      throw deniedInvalid(fileId);
    }
  }

  /** Validates file ID delimiter constraints returning HTTP 403 on verification path. */
  public static void assertSafeFileIdForVerify(final String fileId) {
    if (Objects.isNull(fileId)) {
      throw deniedInvalid(CommonConstant.EMPTY_STRING);
    }
    if (fileId.isBlank()) {
      throw deniedInvalid(fileId);
    }
    if (fileId.contains(StorageConstant.LOCAL_SIG_DELIMITER)) {
      throw deniedInvalid(fileId);
    }
  }

  /** Rejects expired timestamps and forged far-future expiry epochs beyond max TTL ceiling. */
  public static void assertExpiryWithinWindow(
      final String fileId, final long expiresEpochSeconds) {
    final long now = Instant.now().getEpochSecond();
    if (expiresEpochSeconds < now) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_EXPIRED);
    }
    final long maxAllowed = now + StorageConstant.MAX_PRESIGNED_TTL_SECONDS;
    if (expiresEpochSeconds > maxAllowed) {
      throw deniedInvalid(fileId);
    }
  }

  /** Builds a signed GET local download response appending HMAC-covered {@code tenant} when bound. */
  public static PresignedUrlResponseDto buildSignedPresignedResponse(
      final LocalPresignedRequestDto req, final String tenant) {
    final long ttl = LocalDiskFileUtil.resolveEffectiveTtlSeconds(req.getRequestedTtlSeconds());
    final String method = requireGetMethodForLocal(req.getRequestedMethod());
    assertSafeFileIdentifier(req.getFileIdentifier());
    final String secret = requireValidSigningSecret(req.getProperties());
    final long expiresEpoch = Instant.now().getEpochSecond() + ttl;
    final String safeTenant = Objects.requireNonNullElse(tenant, CommonConstant.EMPTY_STRING);
    final SignedDownloadCheckDto check =
        SignedDownloadCheckDto.builder()
            .tenantId(safeTenant)
            .expiresEpochSeconds(expiresEpoch)
            .httpMethod(method)
            .build();
    final String sig = computeSignature(secret, buildCanonicalPayload(req.getFileIdentifier(), check));
    final String url = buildSignedUrlString(req, safeTenant, expiresEpoch, sig);
    return PresignedUrlResponseDto.builder()
        .presignedUrl(url)
        .fileIdentifier(req.getFileIdentifier())
        .httpMethod(method)
        .expiresAt(LocalDateTime.ofInstant(Instant.ofEpochSecond(expiresEpoch), ZoneOffset.UTC))
        .expirationSeconds(ttl)
        .build();
  }

  /** Formats the query string for a signed local download URL including encoded tenant when present. */
  public static String buildSignedUrlString(
      final LocalPresignedRequestDto req,
      final String safeTenant,
      final long expiresEpoch,
      final String sig) {
    final StringBuilder url =
        new StringBuilder(req.getProperties().getLocal().getSignedDownloadPath())
            .append(req.getFileIdentifier())
            .append(CommonConstant.STR_SYMBOL_20)
            .append(StorageConstant.PARAM_EXPIRES)
            .append(CommonConstant.STR_SYMBOL_18)
            .append(expiresEpoch)
            .append(CommonConstant.STR_SYMBOL_19)
            .append(StorageConstant.PARAM_SIG)
            .append(CommonConstant.STR_SYMBOL_18)
            .append(sig);
    if (!safeTenant.isBlank()) {
      url.append(CommonConstant.STR_SYMBOL_19)
          .append(StorageConstant.PARAM_TENANT)
          .append(CommonConstant.STR_SYMBOL_18)
          .append(GcsSignedUrlV4Util.urlEncode(safeTenant));
    }
    return url.toString();
  }

  /** Creates a redacted HTTP 403 access denied exception for invalid signed URLs. */
  public static AccessDeniedBusinessException deniedInvalid(final String fileId) {
    return new AccessDeniedBusinessException(
        StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_INVALID);
  }
}
