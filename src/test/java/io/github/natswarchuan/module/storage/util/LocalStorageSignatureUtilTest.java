package io.github.natswarchuan.module.storage.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying HMAC-SHA256 local storage presigned download signing and constant-time
 * verification rules (valid, expired, tampered, cross-tenant, and missing/short secret).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class LocalStorageSignatureUtilTest {

  @Test
  @DisplayName("Valid HMAC signature verifies cleanly; tamper, expiry, and cross-tenant fail 403")
  public void testVerifyValidAndFailureModes() {
    final String secret = "dedicated-local-signing-secret-with-more-than-32-bytes!";
    final FileStorageProperties props = new FileStorageProperties();
    props.getLocal().setSigningSecret(secret);
    final long future = Instant.now().getEpochSecond() + 300L;
    final String sig =
        LocalStorageSignatureUtil.computeSignature(
            secret, LocalStorageSignatureUtil.buildCanonicalPayload("tenant-a", "file-1", future));

    LocalStorageSignatureUtil.verifyOrThrow(
        props,
        "file-1",
        SignedDownloadCheckDto.builder()
            .tenantId("tenant-a")
            .expiresEpochSeconds(future)
            .signature(sig)
            .build());

    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props,
                    "file-1",
                    SignedDownloadCheckDto.builder()
                        .tenantId("tenant-b")
                        .expiresEpochSeconds(future)
                        .signature(sig)
                        .build()))
        .isInstanceOf(AccessDeniedBusinessException.class);

    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props,
                    "file-1",
                    SignedDownloadCheckDto.builder()
                        .tenantId("tenant-a")
                        .expiresEpochSeconds(future)
                        .signature(sig + "x")
                        .build()))
        .isInstanceOf(AccessDeniedBusinessException.class);

    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props,
                    "file-1",
                    SignedDownloadCheckDto.builder()
                        .tenantId("tenant-a")
                        .expiresEpochSeconds(Instant.now().getEpochSecond() - 10L)
                        .signature(sig)
                        .build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("Missing or shorter than 32-byte secret fails closed with configuration exception")
  public void testRejectsMissingOrShortSecret() {
    final FileStorageProperties shortProps = new FileStorageProperties();
    shortProps.getLocal().setSigningSecret("too-short");
    assertThatThrownBy(() -> LocalStorageSignatureUtil.requireValidSigningSecret(shortProps))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> LocalStorageSignatureUtil.requireValidSigningSecret(null))
        .isInstanceOf(StorageConfigurationException.class);
    assertThat(
            LocalStorageSignatureUtil.buildCanonicalPayload(null, "doc-1", 100L))
        .isEqualTo("|doc-1|100");
  }
}
