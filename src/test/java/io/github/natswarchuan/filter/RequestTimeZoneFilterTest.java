package io.github.natswarchuan.filter;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying RequestTimeZoneFilter header extraction and thread-local binding.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RequestTimeZoneFilterTest {

  @AfterEach
  void tearDown() {
    TimeZoneContextHolder.clear();
  }

  @Test
  @DisplayName("Should extract X-Timezone header and set response header and thread-local context")
  void testExtractXTimezoneHeader() throws Exception {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final RequestTimeZoneFilter filter = new RequestTimeZoneFilter(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaderConstant.HEADER_TIMEZONE, "Asia/Ho_Chi_Minh");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final FilterChain chain = (req, res) -> {
      assertThat(TimeZoneContextHolder.getTimeZone()).isEqualTo(ZoneId.of("Asia/Ho_Chi_Minh"));
    };

    filter.doFilterInternal(request, response, chain);

    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TIMEZONE)).isEqualTo("Asia/Ho_Chi_Minh");
    // Thread-local must be cleaned up after request
    assertThat(TimeZoneContextHolder.getTimeZone().getId()).isEqualTo("Z");
  }

  @Test
  @DisplayName("Should extract standard Time-Zone header as fallback")
  void testExtractStandardTimeZoneHeader() throws Exception {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final RequestTimeZoneFilter filter = new RequestTimeZoneFilter(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaderConstant.HEADER_TIME_ZONE, "Europe/London");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final FilterChain chain = (req, res) -> {
      assertThat(TimeZoneContextHolder.getTimeZone()).isEqualTo(ZoneId.of("Europe/London"));
    };

    filter.doFilterInternal(request, response, chain);
    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TIMEZONE)).isEqualTo("Europe/London");
  }

  @Test
  @DisplayName("Should fallback to configured default timezone (UTC) when no header is present")
  void testFallbackToDefaultUtc() throws Exception {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final RequestTimeZoneFilter filter = new RequestTimeZoneFilter(properties);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final FilterChain chain = (req, res) -> {
      assertThat(TimeZoneContextHolder.getTimeZone().getId()).isEqualTo("UTC");
    };

    filter.doFilterInternal(request, response, chain);
    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TIMEZONE)).isEqualTo("UTC");
  }
}

