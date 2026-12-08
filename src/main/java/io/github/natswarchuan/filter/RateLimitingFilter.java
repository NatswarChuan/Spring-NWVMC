package io.github.natswarchuan.filter;


import io.github.natswarchuan.common.dto.RateLimitCounterDto;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.core.util.HttpRateLimitIdentityUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java rate limiting filter protecting system from brute-force and DoS traffic spikes.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@OrderPriority(CommonConstant.TWO)
public final class RateLimitingFilter implements HttpFilterHandler {

  private final ObjectMapper objectMapper;
  private final boolean trustForwardedHeaders;
  private final AtomicReference<Clock> clockReference = new AtomicReference<>(Clock.systemUTC());
  private final Cache<String, RateLimitCounterDto> requestCounters = Caffeine.newBuilder()
      .maximumSize(SecurityConstant.RATE_LIMIT_CACHE_MAX_SIZE)
      .expireAfterWrite(SecurityConstant.RATE_LIMIT_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS)
      .build();

  /** Standalone constructor defaulting forwarded-header trust to {@code false}. */
  public RateLimitingFilter(final ObjectMapper objectMapper) {
    this(objectMapper, false);
  }

  /** Spring Boot constructor resolving {@code trustForwardedHeaders} from security properties. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper, final ControllerToApiProperties frameworkProperties) {
    this(objectMapper, resolveTrustFlag(frameworkProperties));
  }

  /** Explicit internal constructor configuring forwarded-header trust directly. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper, final boolean trustForwardedHeaders) {
    this.objectMapper = objectMapper;
    this.trustForwardedHeaders = trustForwardedHeaders;
  }

  /** Resolves {@code trustForwardedHeaders} flag safely from root framework properties. */
  public static boolean resolveTrustFlag(final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(frameworkProperties.getSecurity())) {
      return false;
    }
    return frameworkProperties.getSecurity().isTrustForwardedHeaders();
  }

  /**
   * Creates an isolated filter instance pinned to a deterministic clock source.
   *
   * @param customClock deterministic clock instance
   * @return configured rate limiting filter instance
   */
  public RateLimitingFilter withClock(final Clock customClock) {
    final RateLimitingFilter configuredFilter =
        new RateLimitingFilter(objectMapper, trustForwardedHeaders);
    if (Objects.nonNull(customClock)) {
      configuredFilter.clockReference.set(customClock);
    }
    return configuredFilter;
  }

  /**
   * Creates a filter instance with explicit forwarded-header trust configuration.
   *
   * @param trust {@code true} only behind trusted reverse proxies
   * @return configured rate limiting filter instance
   */
  public RateLimitingFilter withTrustForwardedHeaders(final boolean trust) {
    final RateLimitingFilter configuredFilter = new RateLimitingFilter(objectMapper, trust);
    configuredFilter.clockReference.set(this.clockReference.get());
    return configuredFilter;
  }

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain) throws Exception {
    final String partitionKey = resolveRateLimitPartitionKey(request);
    final boolean isAuth = isAuthenticationEndpoint(request);
    final boolean allowed = checkRateLimit(partitionKey, isAuth);

    if (allowed) {
      filterChain.doFilter(request, response);
      return;
    }

    log.warn(LogConstant.LOG_WARN_RATE_LIMIT, partitionKey, request.getRequestURI());
    writeRateLimitExceededResponse(response);
  }

  /**
   * Universal adapter method compatible with native servlet requests (jakarta or javax).
   *
   * @param request raw servlet request
   * @param response raw servlet response
   * @param filterChain raw filter chain
   * @throws Exception on filter error
   */
  public void doFilterInternal(
      final Object request,
      final Object response,
      final Object filterChain) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(filterChain);
    doFilterInternal(req, resp, chain);
  }

  /**
   * Determines whether the given request targets sensitive authentication endpoints.
   *
   * @param request framework HTTP request
   * @return true if targeting authentication
   */
  public boolean isAuthenticationEndpoint(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return false;
    }
    final String uri = request.getRequestURI();
    if (Objects.isNull(uri)) {
      return false;
    }
    if (uri.equals(CommonConstant.STR_API_V1_AUTH)) {
      return true;
    }
    return uri.startsWith(CommonConstant.STR_API_V1_AUTH_2);
  }

  /**
   * Determines whether the raw request targets authentication endpoints.
   *
   * @param request raw servlet request
   * @return true if targeting authentication
   */
  public boolean isAuthenticationEndpoint(final Object request) {
    if (Objects.isNull(request)) {
      return false;
    }
    return isAuthenticationEndpoint(DynamicServletFilterBridge.wrapRequest(request));
  }

  /**
   * Checks if current IP has exceeded permitted rate threshold.
   *
   * @param clientIp client IP
   * @return true if allowed
   */
  public boolean checkRateLimit(final String clientIp) {
    return checkRateLimit(clientIp, false);
  }

  /**
   * Checks rate limiting with threshold variation for authentication endpoints.
   *
   * @param clientIp client IP address
   * @param isAuthEndpoint whether request targets authentication endpoints
   * @return true if allowed
   */
  public boolean checkRateLimit(final String clientIp, final boolean isAuthEndpoint) {
    final long currentSecond =
        clockReference.get().millis() / SecurityConstant.MILLIS_PER_SECOND;
    final int[] observedCount = new int[CommonConstant.ONE];
    requestCounters.asMap().compute(
        clientIp,
        (key, existing) ->
            HttpRateLimitIdentityUtil.captureCounterUpdate(existing, currentSecond, observedCount));
    int maxAllowed = SecurityConstant.DEFAULT_RATE_LIMIT_PER_SECOND;
    if (isAuthEndpoint) {
      maxAllowed = SecurityConstant.RATE_LIMIT_AUTH_PER_SECOND;
    }
    return observedCount[CommonConstant.ZERO] <= maxAllowed;
  }

  /** Resolves partition key preferring authenticated principal, API key, then client IP. */
  public String resolveRateLimitPartitionKey(final DynamicHttpRequest request) {
    return HttpRateLimitIdentityUtil.resolvePartitionKey(request, this.trustForwardedHeaders);
  }

  /** Computes updated rate limit counter. */
  public RateLimitCounterDto computeUpdatedCounter(
      final RateLimitCounterDto existing, final long currentSecond) {
    return HttpRateLimitIdentityUtil.computeUpdatedCounter(existing, currentSecond);
  }

  /** Extracts client IP safely, honoring {@code X-Forwarded-For} only when trusted. */
  public String extractClientIp(final DynamicHttpRequest request) {
    return HttpRateLimitIdentityUtil.extractClientIp(request, this.trustForwardedHeaders);
  }

  /**
   * Extracts client IP address from raw servlet request.
   *
   * @param request raw servlet request
   * @return client IP string
   */
  public String extractClientIp(final Object request) {
    return extractClientIp(DynamicServletFilterBridge.wrapRequest(request));
  }

  /**
   * Writes rate limit exceeded response.
   *
   * @param response framework HTTP response
   * @throws Exception on write error
   */
  public void writeRateLimitExceededResponse(final DynamicHttpResponse response) throws Exception {
    response.setStatus(StandardHttpStatus.TOO_MANY_REQUESTS.value());
    response.setContentType(StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setHeader(
        SecurityConstant.HEADER_RETRY_AFTER,
        SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS
    );

    final String traceId = UuidUtil.generateUuidV7String();
    response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);

    final ApiResponse<Void> errorResponse = ApiResponse.error(
        SecurityConstant.ERR_TOO_MANY_REQUESTS,
        SecurityConstant.MSG_TOO_MANY_REQUESTS
    );
    final String jsonBody = objectMapper.writeValueAsString(errorResponse);
    response.getWriter().write(jsonBody);
  }
}
