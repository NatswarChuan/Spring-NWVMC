package io.github.natswarchuan.module.integration.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import io.github.natswarchuan.module.integration.handler.RestClientExchangeInvocationHandler;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying fail-closed outbound SSRF checks, query-string log redaction, and 5 MiB
 * response body capping for third-party HTTP integrations.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class ThirdPartyRestClientSsrfAndCapTest {

  @Test
  @DisplayName("Blocks loopback/metadata SSRF targets by default and strips query tokens from logs")
  public void testSsrfBlockAndQueryRedaction() {
    assertThat(
            ThirdPartySsrfGuardUtil.stripUrlQueryForLog(
                "https://api.example.com/v1/items?apiKey=secret&page=1"))
        .isEqualTo("https://api.example.com/v1/items");
    assertThat(ThirdPartySsrfGuardUtil.stripUrlQueryForLog(null)).isEmpty();
    assertThatThrownBy(
            () ->
                ThirdPartySsrfGuardUtil.assertTargetAllowed(
                    null, "MetadataSvc", "http://169.254.169.254/latest/meta-data/"))
        .isInstanceOf(ThirdPartyIntegrationException.class);
    assertThatThrownBy(
            () ->
                ThirdPartySsrfGuardUtil.assertTargetAllowed(
                    null, "LoopbackSvc", "http://127.0.0.1:8080/internal"))
        .isInstanceOf(ThirdPartyIntegrationException.class);
  }

  @Test
  @DisplayName("Bounded UTF-8 stream reader accepts normal payloads and rejects payloads > 5 MiB")
  public void testFiveMiBResponseCap() throws Exception {
    final RestClientExchangeInvocationHandler handler =
        new RestClientExchangeInvocationHandler("PartnerSvc", System.currentTimeMillis());
    final String small =
        handler.readStreamBoundedUtf8(
            new ByteArrayInputStream("{\"ok\":true}".getBytes(StandardCharsets.UTF_8)));
    assertThat(small).isEqualTo("{\"ok\":true}");

    final byte[] oversized = new byte[5 * 1024 * 1024 + 16];
    assertThatThrownBy(() -> handler.readStreamBoundedUtf8(new ByteArrayInputStream(oversized)))
        .isInstanceOf(ThirdPartyIntegrationException.class);
  }
}
