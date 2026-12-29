package io.github.natswarchuan.module.webhook.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.webhook.dto.WebhookTimestampVerifyRequestDto;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying timestamp-bound webhook HMAC verification and clock-skew rejection.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class WebhookHardeningAndTimestampTest {

  @Test
  @DisplayName("verifySignatureWithTimestamp accepts fresh valid signatures and rejects stale replays")
  public void testTimestampBoundHmacVerification() {
    final WebhookHmacSignerHelper signer = new WebhookHmacSignerHelper();
    final long now = Instant.now().getEpochSecond();
    final String payload = "{\"event\":\"ORDER_PAID\"}";
    final String secret = "whsec_test_secret_value";
    final String sig = signer.computeSignature(now + "." + payload, secret);

    assertThat(
            signer.verifySignatureWithTimestamp(
                WebhookTimestampVerifyRequestDto.builder()
                    .payload(payload)
                    .secretKey(secret)
                    .headerSignature(sig)
                    .timestampEpochSeconds(now)
                    .maxSkewSeconds(300L)
                    .build()))
        .isTrue();

    assertThat(
            signer.verifySignatureWithTimestamp(
                WebhookTimestampVerifyRequestDto.builder()
                    .payload(payload)
                    .secretKey(secret)
                    .headerSignature(sig)
                    .timestampEpochSeconds(now - 900L)
                    .maxSkewSeconds(300L)
                    .build()))
        .isFalse();
  }
}
