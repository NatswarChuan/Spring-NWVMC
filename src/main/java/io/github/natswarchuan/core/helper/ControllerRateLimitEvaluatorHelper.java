package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.SpelExpressionEvaluationUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.core.util.RateLimitPartitionUtil;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Evaluates and enforces declarative {@link RateLimit} annotations on controller proxy calls.
 *
 * <p>Uses {@link SpringRuntimeBridge} for request context resolution with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class ControllerRateLimitEvaluatorHelper {

  private final RateLimiterProvider rateLimiterHelper;
  private final DynamicEntityMetricsHelper metricsHelper;

  /**
   * Initializes rate limit evaluator without metrics recording for isolated unit tests.
   *
   * @param rateLimiterHelper sliding window rate limiter provider
   */
  public ControllerRateLimitEvaluatorHelper(final RateLimiterProvider rateLimiterHelper) {
    this(rateLimiterHelper, null);
  }

  /**
   * Initializes rate limit evaluator with rate limiter provider and Micrometer rejection counter.
   *
   * @param rateLimiterHelper sliding window rate limiter provider
   * @param metricsHelper observability metrics helper
   */
  public ControllerRateLimitEvaluatorHelper(
      final RateLimiterProvider rateLimiterHelper,
      final DynamicEntityMetricsHelper metricsHelper) {
    this.rateLimiterHelper = rateLimiterHelper;
    this.metricsHelper = metricsHelper;
  }

  /**
   * Evaluates rate limiting quota for the invoked controller method without runtime arguments.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   */
  public void evaluateRateLimit(final Class<?> controllerInterface, final Method method) {
    evaluateRateLimit(controllerInterface, method, null);
  }

  /**
   * Evaluates rate limiting quota for invoked controller method and runtime arguments.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   * @param args runtime method arguments (may be {@code null})
   */
  public void evaluateRateLimit(
      final Class<?> controllerInterface, final Method method, final Object[] args) {
    final RateLimit rateLimit = resolveRateLimitAnnotation(controllerInterface, method);
    if (Objects.isNull(rateLimit)) {
      return;
    }
    final String rawPartitionKey = resolvePartitionKey(rateLimit.partitionKey(), method, args);
    final String scopedBucketKey =
        buildNamespacedBucketKey(controllerInterface, method, rawPartitionKey);
    final int windowSeconds = rateLimit.windowSeconds();
    try {
      final int remaining = rateLimiterHelper.checkAndConsume(
          scopedBucketKey, rateLimit.requests(), windowSeconds);
      injectRateLimitHeaders(remaining, windowSeconds);
    } catch (final RateLimitExceededException rejectedEx) {
      injectRejectedHeaders(windowSeconds);
      recordRateLimitRejectionMetric(rateLimit.partitionKey());
      throw rejectedEx;
    }
  }

  /**
   * Namespaces a resolved partition key by controller interface and method name to eliminate
   * cross-endpoint quota bucket collisions.
   *
   * @param controllerInterface target controller interface class
   * @param method invoked controller method descriptor
   * @param partitionKey raw resolved client/tenant/user partition key
   * @return endpoint-scoped rate-limit bucket key
   */
  public String buildNamespacedBucketKey(
      final Class<?> controllerInterface, final Method method, final String partitionKey) {
    return controllerInterface.getName()
        + CommonConstant.COLON_SEPARATOR
        + method.getName()
        + CommonConstant.COLON_SEPARATOR
        + partitionKey;
  }

  /**
   * Records a rate-limit rejection count when Micrometer metrics are enabled.
   *
   * @param partitionPolicy partition dimension policy string
   */
  public void recordRateLimitRejectionMetric(final String partitionPolicy) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordRateLimitRejected(partitionPolicy);
    }
  }

  /**
   * Resolves effective RateLimit annotation with method-level precedence over interface-level.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method
   * @return RateLimit annotation or null if absent
   */
  public RateLimit resolveRateLimitAnnotation(final Class<?> controllerInterface, final Method method) {
    if (method.isAnnotationPresent(RateLimit.class)) {
      return method.getAnnotation(RateLimit.class);
    }
    if (controllerInterface.isAnnotationPresent(RateLimit.class)) {
      return controllerInterface.getAnnotation(RateLimit.class);
    }
    return null;
  }

  /**
   * Resolves partition key identity based on policy type without method arguments.
   *
   * @param partitionPolicy policy identifier ("IP", "clientIp", "tenant", "#expr", or literal)
   * @return resolved string key
   */
  public String resolvePartitionKey(final String partitionPolicy) {
    return resolvePartitionKey(partitionPolicy, null, null);
  }

  /**
   * Resolves partition key identity from policy, method signature, and runtime arguments.
   *
   * @param partitionPolicy policy identifier ("IP", "clientIp", "USER", "TENANT", "GLOBAL", "#expr",
   *     or custom literal)
   * @param method invoked controller method (may be {@code null})
   * @param args invocation arguments (may be {@code null})
   * @return resolved partition key
   */
  public String resolvePartitionKey(
      final String partitionPolicy, final Method method, final Object[] args) {
    if (Objects.isNull(partitionPolicy)) {
      return resolveClientIpOrDefaultPartitionKey();
    }
    final String trimmed = partitionPolicy.trim();
    if (trimmed.isEmpty()) {
      return resolveClientIpOrDefaultPartitionKey();
    }
    if (RateLimitPartitionUtil.isTenantPolicy(trimmed)) {
      return resolveTenantOrFallbackPartitionKey();
    }
    if (RateLimitPartitionUtil.isUserPolicy(trimmed)) {
      return resolveUserOrFallbackPartitionKey();
    }
    if (RateLimitPartitionUtil.isIpPolicy(trimmed)) {
      return resolveClientIpOrDefaultPartitionKey();
    }
    if (RateLimitPartitionUtil.isGlobalPolicy(trimmed)) {
      return RateLimitConstant.PARTITION_GLOBAL;
    }
    if (trimmed.contains(CommonConstant.HASH_SYMBOL)) {
      return resolveSpelPartitionKey(trimmed, method, args);
    }
    return trimmed;
  }

  /**
   * Resolves the authenticated principal username for {@code USER} policy or falls back to client
   * IP when unauthenticated.
   *
   * @return resolved principal username or client IP fallback
   */
  public String resolveUserOrFallbackPartitionKey() {
    final String principal = RateLimitPartitionUtil.resolveAuthenticatedPrincipalOrNull();
    if (Objects.nonNull(principal)) {
      return principal;
    }
    return resolveClientIpOrDefaultPartitionKey();
  }

  /**
   * Evaluates a SpEL partition expression against runtime arguments with HTTP fallback.
   *
   * @param partitionPolicy SpEL expression containing {@code #}
   * @param method target controller method
   * @param args runtime method arguments
   * @return evaluated partition key
   */
  public String resolveSpelPartitionKey(
      final String partitionPolicy, final Method method, final Object[] args) {
    if (Objects.isNull(method)) {
      return resolveHttpFallbackPartitionKey(partitionPolicy);
    }
    if (Objects.isNull(args)) {
      return resolveHttpFallbackPartitionKey(partitionPolicy);
    }
    final String evaluated = SpelExpressionEvaluationUtil.evaluateKey(partitionPolicy, method, args);
    if (!RateLimitPartitionUtil.isPresentText(evaluated)) {
      return resolveHttpFallbackPartitionKey(partitionPolicy);
    }
    if (Objects.equals(evaluated, partitionPolicy)) {
      return resolveHttpFallbackPartitionKey(partitionPolicy);
    }
    return evaluated;
  }

  /**
   * Falls back to matching HTTP header or request parameter when SpEL args are unavailable.
   *
   * @param partitionPolicy raw SpEL partition key expression
   * @return header/query parameter value or client IP fallback
   */
  public String resolveHttpFallbackPartitionKey(final String partitionPolicy) {
    final DynamicHttpRequest request = SpringRuntimeBridge.getCurrentHttpRequest();
    if (Objects.isNull(request)) {
      return resolveClientIpOrDefaultPartitionKey();
    }
    final String lookupKey =
        partitionPolicy.trim().replace(CommonConstant.HASH_SYMBOL, CommonConstant.EMPTY_STRING);
    final String headerVal = request.getHeader(lookupKey);
    if (RateLimitPartitionUtil.isPresentText(headerVal)) {
      return headerVal.trim();
    }
    final String paramVal = request.getParameter(lookupKey);
    if (RateLimitPartitionUtil.isPresentText(paramVal)) {
      return paramVal.trim();
    }
    return resolveClientIpOrDefaultPartitionKey();
  }

  /**
   * Resolves the active tenant identifier or falls back to client IP/default key.
   *
   * @return resolved partition key
   */
  public String resolveTenantOrFallbackPartitionKey() {
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return resolveClientIpOrDefaultPartitionKey();
  }

  /**
   * Resolves the HTTP client IP partition key or the framework default partition key.
   *
   * @return resolved client IP or default key
   */
  public String resolveClientIpOrDefaultPartitionKey() {
    final String clientIp =
        RateLimitPartitionUtil.resolveClientIp(SpringRuntimeBridge.getCurrentHttpRequest());
    if (Objects.nonNull(clientIp)) {
      return clientIp;
    }
    return RateLimitConstant.DEFAULT_PARTITION_KEY;
  }

  /**
   * Injects remaining token and reset timestamp headers into the current HTTP response.
   *
   * @param remaining remaining allowed token count
   * @param windowSeconds configured window duration in seconds
   */
  public void injectRateLimitHeaders(final int remaining, final int windowSeconds) {
    final DynamicHttpResponse response = SpringRuntimeBridge.getCurrentHttpResponse();
    RateLimitPartitionUtil.injectAllowedHeaders(response, remaining, windowSeconds);
  }

  /**
   * Injects zero remaining, reset timestamp, and RFC 6585 {@code Retry-After} headers on rejection.
   *
   * @param windowSeconds configured window duration in seconds
   */
  public void injectRejectedHeaders(final int windowSeconds) {
    final DynamicHttpResponse response = SpringRuntimeBridge.getCurrentHttpResponse();
    RateLimitPartitionUtil.injectRejectedHeaders(response, windowSeconds);
  }
}
