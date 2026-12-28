package io.github.natswarchuan.filter;


import io.github.natswarchuan.common.dto.RateLimitCounterDto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests for {@link RateLimitingFilter} ensuring reliable request rate regulation.
 *
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class RateLimitingFilterTest {

  private RateLimitingFilter rateLimitingFilter;

  @Mock
  private FilterChain filterChain;

  @BeforeEach
  public void setUp() {
    final ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    final Clock fixedClock =
        Clock.fixed(Instant.ofEpochSecond(TestConstant.SAMPLE_EPOCH_SECOND_1000), ZoneOffset.UTC);
    rateLimitingFilter = new RateLimitingFilter(mapper).withClock(fixedClock);
  }

  @Test
  @DisplayName("doFilterInternal: allows request di tiep via filterparentin when tan suat duoi nguong")
  public void doFilterInternal_UnderRateLimit_ProceedsThroughChain()
      throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(TestConstant.DEFAULT_REMOTE_IP);
    final MockHttpServletResponse response = new MockHttpServletResponse();

    rateLimitingFilter.doFilterInternal(request, response, filterChain);

    then(filterChain).should().doFilter(request, response);
    assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
  }

  @Test
  @DisplayName("doFilterInternal: returns HTTP 429 and Retry-After when tan suat vuot qua nguong allows")
  public void doFilterInternal_OverRateLimit_Returns429TooManyRequests()
      throws Exception {
    final String clientIp = TestConstant.DEFAULT_ATTACK_IP;
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(clientIp);
    request.setRequestURI(TestConstant.ENDPOINT_AUTH_LOGIN);

    for (int i = 0; i < SecurityConstant.RATE_LIMIT_AUTH_PER_SECOND; i++) {
      rateLimitingFilter.checkRateLimit(clientIp, true);
    }

    final MockHttpServletResponse response = new MockHttpServletResponse();
    rateLimitingFilter.doFilterInternal(request, response, filterChain);

    assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
    assertThat(response.getHeader(SecurityConstant.HEADER_RETRY_AFTER))
        .isEqualTo(SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TRACE_ID)).isNotNull();
  }

  @Test
  @DisplayName("extractClientIp: ignores X-Forwarded-For by default and selects rightmost trusted hops")
  public void extractClientIp_WithXForwardedFor_ReturnsRightmostTrustedHop() {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(TestConstant.DEFAULT_REMOTE_IP);
    request.addHeader(
        HttpHeaderConstant.HEADER_FORWARDED_FOR,
        TestConstant.SAMPLE_FORWARDED_IPS
    );

    assertThat(rateLimitingFilter.extractClientIp(request)).isEqualTo(TestConstant.DEFAULT_REMOTE_IP);
    final RateLimitingFilter oneHopFilter = rateLimitingFilter.withTrustForwardedHeaders(true);
    assertThat(oneHopFilter.extractClientIp(request)).isEqualTo("10.0.0.1");
    final RateLimitingFilter twoHopFilter = rateLimitingFilter.withTrustForwardedHeaders(true, 2);
    assertThat(twoHopFilter.extractClientIp(request)).isEqualTo(TestConstant.SAMPLE_CLIENT_IP);
  }

  @Test
  @DisplayName("computeUpdatedCounter: automatically resets counter when stepping into the next epoch second")
  public void computeUpdatedCounter_NewSecond_ResetsCounterToOne() {
    final RateLimitCounterDto oldCounter = new RateLimitCounterDto(
        TestConstant.SAMPLE_EPOCH_SECOND_1000,
        new AtomicInteger(TestConstant.SAMPLE_COUNT_150)
    );

    final RateLimitCounterDto updatedCounter = rateLimitingFilter.computeUpdatedCounter(
        oldCounter,
        TestConstant.SAMPLE_EPOCH_SECOND_1001
    );

    assertThat(updatedCounter.getEpochSecond()).isEqualTo(TestConstant.SAMPLE_EPOCH_SECOND_1001);
    assertThat(updatedCounter.getCount().get()).isEqualTo(CommonConstant.ONE);
  }

  @Test
  @DisplayName("withClock: falls back safely to UTC clock when null is supplied")
  public void withClock_NullClock_RetainsSystemClockFallback() {
    final ObjectMapper mapper = new ObjectMapper();
    final RateLimitingFilter fallbackFilter = new RateLimitingFilter(mapper).withClock(null);

    assertThat(fallbackFilter.checkRateLimit(TestConstant.DEFAULT_REMOTE_IP, false)).isTrue();
  }
}
