package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests verifying {@link ResponsePayloadWriterUtil#copyResponseEntityHeaders} preserves
 * {@code ETag} and {@code Cache-Control} headers onto servlet responses.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-25
 */
public class ResponsePayloadWriterUtilTest {

  @Test
  @DisplayName("Copies ETag and Cache-Control headers from ResponseEntity onto HttpServletResponse")
  public void shouldCopyResponseEntityHeadersToServletResponse() {
    final HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.ETAG, "W/\"abc123\"");
    headers.set(HttpHeaders.CACHE_CONTROL, "private, max-age=60, must-revalidate");
    final ResponseEntity<String> entity = new ResponseEntity<>("ok", headers, HttpStatus.OK);
    final MockHttpServletResponse servletResponse = new MockHttpServletResponse();

    ResponsePayloadWriterUtil.copyResponseEntityHeaders(servletResponse, entity);

    assertThat(servletResponse.getHeader(HttpHeaders.ETAG)).isEqualTo("W/\"abc123\"");
    assertThat(servletResponse.getHeader(HttpHeaders.CACHE_CONTROL))
        .isEqualTo("private, max-age=60, must-revalidate");
  }

  @Test
  @DisplayName("Safely ignores null response or null ResponseEntity inputs")
  public void shouldIgnoreNullInputsGracefully() {
    final MockHttpServletResponse servletResponse = new MockHttpServletResponse();
    ResponsePayloadWriterUtil.copyResponseEntityHeaders(null, ResponseEntity.ok("x"));
    ResponsePayloadWriterUtil.copyResponseEntityHeaders(servletResponse, null);
    assertThat(servletResponse.getHeaderNames()).isEmpty();
  }
}
