package io.github.natswarchuan.core.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests for {@link RateLimitPartitionUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-24
 */
public class RateLimitPartitionUtilTest {

  @AfterEach
  public void tearDown() {
    SecurityContextHolderBridge.clearContext();
  }

  @Test
  @DisplayName("Private constructor throws UnsupportedOperationException")
  public void constructor_ThrowsUnsupportedOperationException() throws NoSuchMethodException {
    final Constructor<RateLimitPartitionUtil> ctor =
        RateLimitPartitionUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Policy matchers handle case-insensitive IP, tenant, user, and global identifiers")
  public void policyMatchers_MatchCaseInsensitively() {
    assertThat(RateLimitPartitionUtil.isIpPolicy("IP")).isTrue();
    assertThat(RateLimitPartitionUtil.isIpPolicy("clientIp")).isTrue();
    assertThat(RateLimitPartitionUtil.isIpPolicy("ip")).isTrue();
    assertThat(RateLimitPartitionUtil.isTenantPolicy("tenant")).isTrue();
    assertThat(RateLimitPartitionUtil.isTenantPolicy("TENANT")).isTrue();
    assertThat(RateLimitPartitionUtil.isUserPolicy("USER")).isTrue();
    assertThat(RateLimitPartitionUtil.isUserPolicy("user")).isTrue();
    assertThat(RateLimitPartitionUtil.isGlobalPolicy("GLOBAL")).isTrue();
    assertThat(RateLimitPartitionUtil.isGlobalPolicy("global")).isTrue();
    assertThat(RateLimitPartitionUtil.isUserPolicy("IP")).isFalse();
  }

  @Test
  @DisplayName("Resolves authenticated principal or returns null when anonymous")
  public void resolveAuthenticatedPrincipalOrNull_HandlesAuthAndAnonymous() {
    SecurityContextHolderBridge.clearContext();
    assertThat(RateLimitPartitionUtil.resolveAuthenticatedPrincipalOrNull()).isNull();

    SecurityContextHolderBridge.setAuthentication("alice@corp.io", null, List.of("ROLE_USER"));
    assertThat(RateLimitPartitionUtil.resolveAuthenticatedPrincipalOrNull())
        .isEqualTo("alice@corp.io");
  }

  @Test
  @DisplayName("Injects allowed and rejected RFC 6585 rate-limit headers safely")
  public void injectHeaders_WritesRemainingResetAndRetryAfter() {
    RateLimitPartitionUtil.injectAllowedHeaders(null, 5, 60);
    RateLimitPartitionUtil.injectRejectedHeaders(null, 60);

    final DynamicHttpResponse response = Mockito.mock(DynamicHttpResponse.class);
    RateLimitPartitionUtil.injectAllowedHeaders(response, 12, 60);
    Mockito.verify(response).setHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING, "12");
    Mockito.verify(response)
        .setHeader(Mockito.eq(RateLimitConstant.HEADER_RATE_LIMIT_RESET), Mockito.anyString());

    final DynamicHttpResponse rejectedResponse = Mockito.mock(DynamicHttpResponse.class);
    RateLimitPartitionUtil.injectRejectedHeaders(rejectedResponse, 45);
    Mockito.verify(rejectedResponse)
        .setHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING, RateLimitConstant.ZERO_REMAINING);
    Mockito.verify(rejectedResponse).setHeader(RateLimitConstant.HEADER_RETRY_AFTER, "45");
    Mockito.verify(rejectedResponse)
        .setHeader(Mockito.eq(RateLimitConstant.HEADER_RATE_LIMIT_RESET), Mockito.anyString());
  }

  @Test
  @DisplayName("Resolves client IP via rightmost trusted hops, zero-DNS literal validation, and fallback")
  public void resolveClientIp_HandlesAllGuardClauses() {
    assertThat(RateLimitPartitionUtil.resolveClientIp(null)).isNull();
    assertThat(RateLimitPartitionUtil.isPresentText(null)).isFalse();
    assertThat(RateLimitPartitionUtil.isPresentText("   ")).isFalse();
    assertThat(RateLimitPartitionUtil.isPresentText("ok")).isTrue();

    final DynamicHttpRequest forwardedReq = Mockito.mock(DynamicHttpRequest.class);
    Mockito.when(forwardedReq.getRemoteAddr()).thenReturn("127.0.0.1");
    Mockito.when(forwardedReq.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR))
        .thenReturn("203.0.113.99, 198.51.100.10, 10.0.0.1");
    assertThat(RateLimitPartitionUtil.resolveClientIp(forwardedReq)).isEqualTo("127.0.0.1");
    assertThat(RateLimitPartitionUtil.resolveClientIp(forwardedReq, true)).isEqualTo("10.0.0.1");
    assertThat(RateLimitPartitionUtil.resolveClientIp(forwardedReq, true, 2))
        .isEqualTo("198.51.100.10");
    assertThat(RateLimitPartitionUtil.resolveClientIp(forwardedReq, true, 5))
        .isEqualTo("127.0.0.1");

    final DynamicHttpRequest spoofReq = Mockito.mock(DynamicHttpRequest.class);
    Mockito.when(spoofReq.getRemoteAddr()).thenReturn("127.0.0.1");
    Mockito.when(spoofReq.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR))
        .thenReturn("spoof.evil.local");
    assertThat(RateLimitPartitionUtil.resolveClientIp(spoofReq, true, 1)).isEqualTo("127.0.0.1");

    assertThat(RateLimitPartitionUtil.extractTrustedForwardedIp("2001:db8::1, ::1", 2, "127.0.0.1"))
        .isEqualTo("2001:db8::1");
    assertThat(LiteralIpAddressUtil.isLiteralIpAddress("[2001:db8::1%eth0]")).isTrue();
    assertThat(LiteralIpAddressUtil.isLiteralIpAddress("999.0.0.1")).isFalse();
    assertThat(LiteralIpAddressUtil.isLiteralIpAddress("2001:::1")).isFalse();
  }

  @Test
  @DisplayName("Legacy extractFirstForwardedIp remains available while deprecated")
  @SuppressWarnings("removal")
  public void extractFirstForwardedIp_LegacyCompat() {
    assertThat(RateLimitPartitionUtil.extractFirstForwardedIp("203.0.113.7, 10.0.0.1"))
        .isEqualTo("203.0.113.7");
  }
}
