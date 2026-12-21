package io.github.natswarchuan.module.cache.http.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import io.github.natswarchuan.module.cache.http.dto.HttpCacheEvaluationResultDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Unit test for {@link HttpCacheEvaluatorHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class HttpCacheEvaluatorHelperTest {

  private final ObjectMapper objectMapper = new ObjectMapper();
  private final HttpCacheEvaluatorHelper helper = new HttpCacheEvaluatorHelper(objectMapper);

  @Test
  @DisplayName("Should compute deterministic weak ETag for payload")
  void shouldComputeDeterministicWeakETag() {
    final String eTag1 = helper.computePayloadHash("sample-payload-data");
    final String eTag2 = helper.computePayloadHash("sample-payload-data");
    final String eTagOther = helper.computePayloadHash("different-data");

    assertThat(eTag1).startsWith("W/\"").endsWith("\"");
    assertThat(eTag1).isEqualTo(eTag2);
    assertThat(eTag1).isNotEqualTo(eTagOther);

    final String nullTag = helper.computePayloadHash(null);
    assertThat(nullTag).isEqualTo("W/\"null\"");
  }

  @Test
  @DisplayName("Should build Cache-Control directive correctly")
  void shouldBuildCacheControlDirective() {
    final HttpCacheable publicCache = mock(HttpCacheable.class);
    when(publicCache.isPrivate()).thenReturn(false);
    when(publicCache.maxAgeSeconds()).thenReturn(120);
    when(publicCache.mustRevalidate()).thenReturn(true);

    final String directivePublic = helper.buildCacheControlDirective(publicCache);
    assertThat(directivePublic).isEqualTo("public, max-age=120, must-revalidate");

    final HttpCacheable privateCache = mock(HttpCacheable.class);
    when(privateCache.isPrivate()).thenReturn(true);
    when(privateCache.maxAgeSeconds()).thenReturn(30);
    when(privateCache.mustRevalidate()).thenReturn(false);

    final String directivePrivate = helper.buildCacheControlDirective(privateCache);
    assertThat(directivePrivate).isEqualTo("private, max-age=30");
  }

  @Test
  @DisplayName("Should evaluate If-None-Match matching logic")
  void shouldEvaluateIfNoneMatchMatching() {
    final String eTag = "W/\"abcdef123456\"";

    assertThat(helper.isIfNoneMatchMatching(null, eTag)).isFalse();
    assertThat(helper.isIfNoneMatchMatching("W/\"abcdef123456\"", null)).isFalse();
    assertThat(helper.isIfNoneMatchMatching("*", eTag)).isTrue();
    assertThat(helper.isIfNoneMatchMatching("W/\"abcdef123456\"", eTag)).isTrue();
    assertThat(helper.isIfNoneMatchMatching("\"abcdef123456\"", eTag)).isTrue();
    assertThat(helper.isIfNoneMatchMatching("W/\"mismatch\"", eTag)).isFalse();
  }

  @Test
  @DisplayName("Should evaluate cache and return HTTP 304 when ETag matches")
  void shouldReturnHttp304WhenETagMatches() {
    final HttpCacheable cacheable = mock(HttpCacheable.class);
    when(cacheable.maxAgeSeconds()).thenReturn(60);
    when(cacheable.isPrivate()).thenReturn(false);
    when(cacheable.mustRevalidate()).thenReturn(true);
    when(cacheable.generateETag()).thenReturn(true);

    final String payload = "test-response-content";
    final String expectedETag = helper.computePayloadHash(payload);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpCacheConstant.HEADER_IF_NONE_MATCH, expectedETag);
    request.setRequestURI("/api/v1/items");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    try {
      final ResponseEntity<?> response = ResponseEntity.ok(payload);
      final ResponseEntity<?> result = helper.applyHttpCaching(cacheable, response);

      assertThat(result).isNotNull();
      assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
      assertThat(result.getHeaders().getFirst(HttpCacheConstant.HEADER_ETAG)).isEqualTo(expectedETag);
      assertThat(result.getBody()).isNull();
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
  }

  @Test
  @DisplayName("Should attach ETag and Cache-Control headers when fresh or mismatch")
  void shouldAttachHeadersWhenFresh() {
    final HttpCacheable cacheable = mock(HttpCacheable.class);
    when(cacheable.maxAgeSeconds()).thenReturn(60);
    when(cacheable.isPrivate()).thenReturn(false);
    when(cacheable.mustRevalidate()).thenReturn(true);
    when(cacheable.generateETag()).thenReturn(true);

    final String payload = "test-response-content";
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/items");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    try {
      final ResponseEntity<?> response = ResponseEntity.ok(payload);
      final ResponseEntity<?> result = helper.applyHttpCaching(cacheable, response);

      assertThat(result).isNotNull();
      assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(result.getHeaders().getFirst(HttpCacheConstant.HEADER_ETAG)).isNotEmpty();
      assertThat(result.getHeaders().getFirst(HttpCacheConstant.HEADER_CACHE_CONTROL)).contains("max-age=60");
      assertThat(result.getBody()).isEqualTo(payload);
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
  }

  @Test
  @DisplayName("Should compute identical ETag for two ApiResponse envelopes with different traceIds")
  public void shouldHashDeterministicApiResponseDataIgnoringTraceId() {
    final HttpCacheable cacheable = mock(HttpCacheable.class);
    when(cacheable.maxAgeSeconds()).thenReturn(60);
    when(cacheable.isPrivate()).thenReturn(false);
    when(cacheable.mustRevalidate()).thenReturn(true);
    when(cacheable.generateETag()).thenReturn(true);

    final ApiResponse<String> firstEnvelope =
        ApiResponse.<String>builder()
            .code("SUCCESS")
            .data("stable-product-dto")
            .traceId("01960000-0000-7000-8000-000000000001")
            .build();
    final ApiResponse<String> secondEnvelope =
        ApiResponse.<String>builder()
            .code("SUCCESS")
            .data("stable-product-dto")
            .traceId("01960000-0000-7000-8000-000000000002")
            .build();

    final MockHttpServletRequest firstReq = new MockHttpServletRequest();
    firstReq.setRequestURI("/api/v1/public/products/cached/1");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(firstReq));
    final String firstEtag;
    try {
      final ResponseEntity<?> firstRes =
          helper.applyHttpCaching(cacheable, ResponseEntity.ok(firstEnvelope));
      firstEtag = firstRes.getHeaders().getFirst(HttpCacheConstant.HEADER_ETAG);
      assertThat(firstRes.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(firstEtag).isEqualTo(helper.computePayloadHash("stable-product-dto"));
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }

    final MockHttpServletRequest secondReq = new MockHttpServletRequest();
    secondReq.addHeader(HttpCacheConstant.HEADER_IF_NONE_MATCH, firstEtag);
    secondReq.setRequestURI("/api/v1/public/products/cached/1");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(secondReq));
    try {
      final ResponseEntity<?> secondRes =
          helper.applyHttpCaching(cacheable, ResponseEntity.ok(secondEnvelope));
      assertThat(secondRes.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
      assertThat(secondRes.getHeaders().getFirst(HttpCacheConstant.HEADER_ETAG))
          .isEqualTo(firstEtag);
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
  }
}

