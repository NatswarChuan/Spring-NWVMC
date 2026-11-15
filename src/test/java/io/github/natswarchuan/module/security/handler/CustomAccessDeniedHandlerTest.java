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
import org.springframework.security.access.AccessDeniedException;

/**
 * Unit tests for {@link CustomAccessDeniedHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class CustomAccessDeniedHandlerTest {

  private CustomAccessDeniedHandler accessDeniedHandler;
  private ObjectMapper objectMapper;

  @BeforeEach
  public void setUp() {
    objectMapper = ObjectMapperFactoryUtil.createDefaultMapper();
    accessDeniedHandler = new CustomAccessDeniedHandler(objectMapper);
    MDC.clear();
  }

  @Test
  @DisplayName("handle: Writes 403 Forbidden ApiResponse JSON with traceId header")
  public void handle_AccessDeniedException_WritesForbiddenApiResponse() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/products/secure-action");

    final MockHttpServletResponse response = new MockHttpServletResponse();
    final AccessDeniedException exception = new AccessDeniedException("User lacks necessary role");

    accessDeniedHandler.handle(request, response, exception);

    assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
    assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
    assertThat(response.getHeader(HttpHeaderConstant.HEADER_TRACE_ID)).isNotBlank();

    final ApiResponse<?> apiResponse = objectMapper.readValue(
        response.getContentAsString(),
        ApiResponse.class
    );
    assertThat(apiResponse.getCode()).isEqualTo(SecurityConstant.ERR_FORBIDDEN);
    assertThat(apiResponse.getMessage()).isEqualTo(SecurityConstant.MSG_FORBIDDEN);
  }

  @Test
  @DisplayName("resolveTraceId: Propagates existing traceId from MDC when present")
  public void resolveTraceId_MdcPresent_ReturnsExistingTraceId() {
    final String expectedTraceId = "0192e850-7000-7000-8000-000000000001";
    MDC.put(CommonConstant.KEY_TRACE_ID, expectedTraceId);

    final String resolved = accessDeniedHandler.resolveTraceId();

    assertThat(resolved).isEqualTo(expectedTraceId);
  }
}

