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
 * Unit tests verifying length-prefixed verb-bound HMAC-SHA256 local storage signed download
 * signing, expiry ceilings, delimiter rejection, and GET-only policy.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class LocalStorageSignatureUtilTest {

  @Test
  @DisplayName("Valid length-prefixed HMAC verifies; tamper, expiry, far-future, cross-tenant, and PUT fail")
  public void testVerifyValidAndFailureModes() {
    final String secret = "dedicated-local-signing-secret-with-more-than-32-bytes!";
    final FileStorageProperties props = new FileStorageProperties();
    props.getLocal().setSigningSecret(secret);
    final long future = Instant.now().getEpochSecond() + 300L;
    final SignedDownloadCheckDto base =
        SignedDownloadCheckDto.builder()
            .tenantId("tenant-a")
            .expiresEpochSeconds(future)
            .httpMethod("GET")
            .build();
    final String canonical = LocalStorageSignatureUtil.buildCanonicalPayload("file-1", base);
    final String sig = LocalStorageSignatureUtil.computeSignature(secret, canonical);
    final SignedDownloadCheckDto valid = base.toBuilder().signature(sig).build();

    LocalStorageSignatureUtil.verifyOrThrow(props, "file-1", valid);
    assertThat(canonical).startsWith("3:GET|8:tenant-a|6:file-1|");
    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props, "file-1", valid.toBuilder().tenantId("tenant-b").build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props, "file-1", valid.toBuilder().httpMethod("PUT").build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props, "file-1", valid.toBuilder().signature(sig + "x").build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props,
                    "file-1",
                    valid.toBuilder().expiresEpochSeconds(Instant.now().getEpochSecond() - 10L).build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                LocalStorageSignatureUtil.verifyOrThrow(
                    props,
                    "file-1",
                    valid.toBuilder().expiresEpochSeconds(Instant.now().getEpochSecond() + 999999L).build()))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("Missing/short secret, PUT presign, and pipe delimiter fail with 400 StorageConfigurationException")
  public void testRejectsMissingSecretPutAndPipe() {
    final FileStorageProperties shortProps = new FileStorageProperties();
    shortProps.getLocal().setSigningSecret("too-short");
    assertThatThrownBy(() -> LocalStorageSignatureUtil.requireValidSigningSecret(shortProps))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> LocalStorageSignatureUtil.requireValidSigningSecret(null))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> LocalStorageSignatureUtil.requireGetMethodForLocal("PUT"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> LocalStorageSignatureUtil.assertSafeFileIdentifier("bad|id"))
        .isInstanceOf(StorageConfigurationException.class);
    assertThat(
            LocalStorageSignatureUtil.buildCanonicalPayload(
                "doc-1",
                SignedDownloadCheckDto.builder().expiresEpochSeconds(100L).build()))
        .isEqualTo("3:GET|0:|5:doc-1|3:100");
  }
}
