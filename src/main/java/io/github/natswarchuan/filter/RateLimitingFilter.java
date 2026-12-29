package io.github.natswarchuan.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.dto.RateLimitCounterDto;
import io.github.natswarchuan.common.dto.RuntimeDispatchContextDto;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.RateLimitBucketPolicyUtil;
import io.github.natswarchuan.common.util.RateLimitPathNormalizerUtil;
import io.github.natswarchuan.common.util.RateLimitResponseWriterUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.RateLimitPolicyProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.core.util.HttpRateLimitIdentityUtil;
import io.github.natswarchuan.core.util.RateLimitPartitionUtil;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java rate limiting filter protecting endpoints from brute-force and DoS traffic spikes,
 * isolating signed local downloads and supporting opt-in distributed Redis enforcement.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@OrderPriority(CommonConstant.TWO)
public final class RateLimitingFilter implements HttpFilterHandler {
  private final ObjectMapper objectMapper;
  private final MessageHelper messageHelper;
  private final boolean trustForwardedHeaders;
  private final RateLimitPolicyProperties policy;
  private final AtomicInteger trustedProxyHopsRef =
      new AtomicInteger(SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS);
  private final AtomicReference<Clock> clockReference = new AtomicReference<>(Clock.systemUTC());
  private final AtomicReference<RuntimeContext> runtimeContextRef = new AtomicReference<>();
  private final Cache<String, RateLimitCounterDto> requestCounters;

  /** Standalone constructor defaulting forwarded-header trust to {@code false}. */
  public RateLimitingFilter(final ObjectMapper objectMapper) {
    this(objectMapper, new MessageHelper(), false, new RateLimitPolicyProperties());
  }
  /** Spring Boot constructor binding policy, proxy hops, and localization helper. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper,
      final ControllerToApiProperties frameworkProperties,
      final MessageHelper messageHelper) {
    this(objectMapper, frameworkProperties, messageHelper, null);
  }
  /** Spring Boot constructor also binding optional {@link RuntimeContext} for distributed mode. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper,
      final ControllerToApiProperties frameworkProperties,
      final MessageHelper messageHelper,
      final RuntimeContext runtimeContext) {
    this(objectMapper, messageHelper,
        resolveTrustFlag(frameworkProperties), resolveRateLimitPolicy(frameworkProperties));
    this.trustedProxyHopsRef.set(RateLimitPartitionUtil.resolveTrustedProxyHops(frameworkProperties));
    this.runtimeContextRef.set(runtimeContext);
  }
  /** Backward-compatible constructor resolving properties without explicit {@link MessageHelper}. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper, final ControllerToApiProperties frameworkProperties) {
    this(objectMapper, frameworkProperties, new MessageHelper());
  }
  /** Explicit constructor configuring forwarded-header trust directly. */
  public RateLimitingFilter(final ObjectMapper objectMapper, final boolean trustForwardedHeaders) {
    this(objectMapper, new MessageHelper(), trustForwardedHeaders, new RateLimitPolicyProperties());
  }
  /** Full constructor initializing bounded Caffeine counter storage. */
  public RateLimitingFilter(
      final ObjectMapper objectMapper, final MessageHelper messageHelper,
      final boolean trustForwardedHeaders, final RateLimitPolicyProperties policy) {
    this.objectMapper = objectMapper;
    this.messageHelper = resolveMessageHelper(messageHelper);
    this.trustForwardedHeaders = trustForwardedHeaders;
    this.policy = resolvePolicyOrDefault(policy);
    this.requestCounters = Caffeine.newBuilder().maximumSize(this.policy.getCacheMaxSize())
        .expireAfterWrite(SecurityConstant.RATE_LIMIT_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS).build();
  }
  /** Returns non-null {@link MessageHelper} fallback instance. */
  public static MessageHelper resolveMessageHelper(final MessageHelper candidate) {
    if (Objects.nonNull(candidate)) { return candidate; }
    return new MessageHelper();
  }
  /** Returns non-null {@link RateLimitPolicyProperties} fallback instance. */
  public static RateLimitPolicyProperties resolvePolicyOrDefault(
      final RateLimitPolicyProperties candidate) {
    if (Objects.nonNull(candidate)) { return candidate; }
    return new RateLimitPolicyProperties();
  }
  /** Resolves {@code trustForwardedHeaders} flag safely from root framework properties. */
  public static boolean resolveTrustFlag(final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) { return false; }
    if (Objects.isNull(frameworkProperties.getSecurity())) { return false; }
    return frameworkProperties.getSecurity().isTrustForwardedHeaders();
  }
  /** Resolves nested {@link RateLimitPolicyProperties} safely from root framework properties. */
  public static RateLimitPolicyProperties resolveRateLimitPolicy(
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) { return new RateLimitPolicyProperties(); }
    if (Objects.isNull(frameworkProperties.getSecurity())) { return new RateLimitPolicyProperties(); }
    return resolvePolicyOrDefault(frameworkProperties.getSecurity().getRateLimit());
  }
  /** Creates an isolated filter instance pinned to a deterministic clock source. */
  public RateLimitingFilter withClock(final Clock customClock) {
    final RateLimitingFilter configured =
        new RateLimitingFilter(objectMapper, messageHelper, trustForwardedHeaders, policy);
    configured.trustedProxyHopsRef.set(this.trustedProxyHopsRef.get());
    configured.runtimeContextRef.set(this.runtimeContextRef.get());
    if (Objects.nonNull(customClock)) { configured.clockReference.set(customClock); }
    return configured;
  }
  /** Creates a filter instance binding an explicit {@link RuntimeContext}. */
  public RateLimitingFilter withRuntimeContext(final RuntimeContext runtimeContext) {
    final RateLimitingFilter configured =
        new RateLimitingFilter(objectMapper, messageHelper, trustForwardedHeaders, policy);
    configured.clockReference.set(this.clockReference.get());
    configured.trustedProxyHopsRef.set(this.trustedProxyHopsRef.get());
    configured.runtimeContextRef.set(runtimeContext);
    return configured;
  }
  /** Creates a filter instance with explicit forwarded-header trust configuration. */
  public RateLimitingFilter withTrustForwardedHeaders(final boolean trust) {
    return withTrustForwardedHeaders(trust, this.trustedProxyHopsRef.get());
  }
  /** Creates a filter instance with explicit forwarded-header trust and proxy-hop count. */
  public RateLimitingFilter withTrustForwardedHeaders(final boolean trust, final int hops) {
    final RateLimitingFilter configured =
        new RateLimitingFilter(objectMapper, messageHelper, trust, policy);
    configured.clockReference.set(this.clockReference.get());
    configured.runtimeContextRef.set(this.runtimeContextRef.get());
    configured.trustedProxyHopsRef.set(hops);
    return configured;
  }
  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request, final DynamicHttpResponse response, final DynamicFilterChain filterChain)
      throws Exception {
    if (!this.policy.isEnabled()) { filterChain.doFilter(request, response); return; }
    final String normalizedPath = extractNormalizedPath(request);
    if (RateLimitPathNormalizerUtil.matchesAnyPrefix(normalizedPath, this.policy.getExcludedPaths())) {
      filterChain.doFilter(request, response);
      return;
    }
    final boolean isAuth = isAuthenticationEndpointPath(normalizedPath);
    final boolean isSigned = RateLimitBucketPolicyUtil.isSignedDownloadPath(normalizedPath);
    final String bucketKey = RateLimitBucketPolicyUtil.resolveSignedOrAuthBucket(
        isSigned, extractClientIp(request), resolveBucketKey(request, isAuth));
    final int maxAllowed = resolveEffectiveLimit(isAuth, isSigned);
    final int status = evaluateQuotaStatus(bucketKey, maxAllowed,
        RateLimitBucketPolicyUtil.shouldUseDistributedForPath(this.policy, isAuth, isSigned));
    if (status == StandardHttpStatus.OK.value()) { filterChain.doFilter(request, response); return; }
    if (status == StandardHttpStatus.SERVICE_UNAVAILABLE.value()) {
      RateLimitBucketPolicyUtil.writeServiceUnavailableResponse(objectMapper, messageHelper, response);
      return;
    }
    log.warn(LogConstant.LOG_WARN_RATE_LIMIT, bucketKey, normalizedPath);
    writeRateLimitExceededResponse(request, response, maxAllowed);
  }
  /** Evaluates quota via distributed Redis provider when opted in, else local Caffeine bucket. */
  public int evaluateQuotaStatus(
      final String bucketKey, final int maxAllowed, final boolean useDistributed) {
    if (useDistributed) {
      return RateLimitBucketPolicyUtil.checkDistributedLimit(
          runtimeContextRef.get(), bucketKey, maxAllowed);
    }
    if (checkBucketWithinLimit(bucketKey, maxAllowed)) { return StandardHttpStatus.OK.value(); }
    return StandardHttpStatus.TOO_MANY_REQUESTS.value();
  }
  /** Resolves effective per-second cap across auth, signed-download, and general buckets. */
  public int resolveEffectiveLimit(final boolean isAuth, final boolean isSigned) {
    if (isSigned) {
      return RateLimitBucketPolicyUtil.resolveSignedCap(this.policy, this.policy.getAuthPerSecond());
    }
    return resolveMaxAllowed(isAuth);
  }
  /** Universal adapter method compatible with native servlet requests (jakarta or javax). */
  public void doFilterInternal(
      final Object request, final Object response, final Object filterChain) throws Exception {
    doFilterInternal(DynamicServletFilterBridge.wrapRequest(request),
        DynamicServletFilterBridge.wrapResponse(response), DynamicServletFilterBridge.wrapChain(filterChain));
  }
  /** Returns normalized request URI path or empty string when request/URI is null. */
  public String extractNormalizedPath(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) { return CommonConstant.EMPTY_STRING; }
    return RateLimitPathNormalizerUtil.normalizeUriPath(request.getRequestURI());
  }
  /** Determines whether a normalized URI path targets authentication endpoints. */
  public boolean isAuthenticationEndpointPath(final String normalizedPath) {
    return RateLimitPathNormalizerUtil.matchesAnyPrefix(normalizedPath, this.policy.getAuthPathPrefixes());
  }
  /** Determines whether the given request targets sensitive authentication endpoints. */
  public boolean isAuthenticationEndpoint(final DynamicHttpRequest request) {
    return isAuthenticationEndpointPath(extractNormalizedPath(request));
  }
  /** Determines whether the raw request targets authentication endpoints. */
  public boolean isAuthenticationEndpoint(final Object request) {
    if (Objects.isNull(request)) { return false; }
    return isAuthenticationEndpoint(DynamicServletFilterBridge.wrapRequest(request));
  }
  /** Resolves isolated bucket key (`auth:ip:` vs `gen:`) preventing cross-bucket collision. */
  public String resolveBucketKey(final DynamicHttpRequest request, final boolean isAuth) {
    if (isAuth) { return SecurityConstant.BUCKET_PREFIX_AUTH_IP + extractClientIp(request); }
    return SecurityConstant.BUCKET_PREFIX_GENERAL + resolveRateLimitPartitionKey(request);
  }
  /** Resolves configured per-second cap for auth vs general buckets. */
  public int resolveMaxAllowed(final boolean isAuthEndpoint) {
    if (isAuthEndpoint) { return this.policy.getAuthPerSecond(); }
    return this.policy.getGeneralPerSecond();
  }
  /** Checks if current partition key has exceeded permitted rate threshold. */
  public boolean checkRateLimit(final String clientIp) { return checkRateLimit(clientIp, false); }
  /** Checks rate limiting with isolated auth vs general bucket prefixing. */
  public boolean checkRateLimit(final String clientIp, final boolean isAuthEndpoint) {
    return checkBucketWithinLimit(resolveBucketPrefix(isAuthEndpoint) + clientIp, resolveMaxAllowed(isAuthEndpoint));
  }
  /** Returns bucket key prefix isolating auth and general counters. */
  public String resolveBucketPrefix(final boolean isAuthEndpoint) {
    if (isAuthEndpoint) { return SecurityConstant.BUCKET_PREFIX_AUTH_IP; }
    return SecurityConstant.BUCKET_PREFIX_GENERAL;
  }
  /** Atomically increments counter for {@code bucketKey} and checks against {@code maxAllowed}. */
  public boolean checkBucketWithinLimit(final String bucketKey, final int maxAllowed) {
    final long currentSecond = clockReference.get().millis() / SecurityConstant.MILLIS_PER_SECOND;
    final int[] observedCount = new int[CommonConstant.ONE];
    requestCounters.asMap().compute(bucketKey,
        (key, existing) -> HttpRateLimitIdentityUtil.captureCounterUpdate(existing, currentSecond, observedCount));
    return observedCount[CommonConstant.ZERO] <= maxAllowed;
  }
  /** Resolves partition key preferring authenticated principal, then client IP. */
  public String resolveRateLimitPartitionKey(final DynamicHttpRequest request) {
    return HttpRateLimitIdentityUtil.resolvePartitionKey(
        request, this.trustForwardedHeaders, this.trustedProxyHopsRef.get());
  }
  /** Computes updated rate limit counter. */
  public RateLimitCounterDto computeUpdatedCounter(final RateLimitCounterDto existing, final long currentSecond) {
    return HttpRateLimitIdentityUtil.computeUpdatedCounter(existing, currentSecond);
  }
  /** Extracts client IP safely, honoring rightmost trusted hops when enabled. */
  public String extractClientIp(final DynamicHttpRequest request) {
    return HttpRateLimitIdentityUtil.extractClientIp(
        request, this.trustForwardedHeaders, this.trustedProxyHopsRef.get());
  }
  /** Extracts client IP address from raw servlet request. */
  public String extractClientIp(final Object request) {
    return extractClientIp(DynamicServletFilterBridge.wrapRequest(request));
  }
  /** Backward-compatible overload emitting HTTP 429 response with default general limit header. */
  public void writeRateLimitExceededResponse(final DynamicHttpResponse response) throws Exception {
    writeRateLimitExceededResponse(null, response, this.policy.getGeneralPerSecond());
  }
  /** Writes localized UTF-8 HTTP 429 JSON response reusing active MDC {@code traceId}. */
  public void writeRateLimitExceededResponse(
      final DynamicHttpRequest request, final DynamicHttpResponse response, final int limit) throws Exception {
    RateLimitResponseWriterUtil.writeRateLimitExceededResponse(
        RuntimeDispatchContextDto.builder().objectMapper(objectMapper).messageHelper(messageHelper)
            .request(request).response(response).limit(limit).build());
  }
}
