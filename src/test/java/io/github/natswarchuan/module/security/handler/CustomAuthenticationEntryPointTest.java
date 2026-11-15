package io.github.natswarchuan.module.security.handler;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;

/**
 * Unit tests for {@link CustomAuthenticationEntryPoint}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class CustomAuthenticationEntryPointTest {

  private CustomAuthenticationEntryPoint authenticationEntryPoint;
  private ObjectMapper objectMapper;

  @BeforeEach
  public void setUp() {
    objectMapper = ObjectMapperFactoryUtil.createDefaultMapper();
    authenticationEntryPoint = new CustomAuthenticationEntryPoint(objectMapper);
    MDC.clear();
  }

  @Test
  @DisplayName("commence: Writes 401 Unauthorized ApiResponse JSON with traceId header")
  public void commence_AuthenticationException_WritesUnauthorizedApiResponse() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/orders");

    final MockHttpServletResponse response = new MockHttpServletResponse();
    final AuthenticationException exception = new BadCredentialsException("Invalid token signature");

    authenticationEntryPoint.commence(request, response, exception);

    assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TRACE_ID)).isNotBlank();

    final ApiResponse<?> apiResponse = objectMapper.readValue(
        response.getContentAsString(),
        ApiResponse.class
    );
    assertThat(apiResponse.getCode()).isEqualTo(SecurityConstant.ERR_UNAUTHORIZED);
    assertThat(apiResponse.getMessage()).isEqualTo(SecurityConstant.MSG_UNAUTHORIZED);
  }

  @Test
  @DisplayName("resolveTraceId: Propagates existing traceId from MDC when present")
  public void resolveTraceId_MdcPresent_ReturnsExistingTraceId() {
    final String expectedTraceId = "0192e850-9999-7000-8000-000000000099";
    MDC.put(CommonConstant.KEY_TRACE_ID, expectedTraceId);

    final String resolved = authenticationEntryPoint.resolveTraceId();

    assertThat(resolved).isEqualTo(expectedTraceId);
  }
}

