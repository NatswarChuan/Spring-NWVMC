package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.security.tenant.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public final class ControllerRateLimitEvaluatorHelper {

  private final DeclarativeRateLimiterHelper rateLimiterHelper;

  /**
   * Evaluates rate limiting quota for the invoked controller method.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   */
  public void evaluateRateLimit(final Class<?> controllerInterface, final Method method) {
    final RateLimit rateLimit = resolveRateLimitAnnotation(controllerInterface, method);
    if (Objects.isNull(rateLimit)) {
      return;
    }

    final String partitionKey = resolvePartitionKey(rateLimit.partitionKey());
    final int remaining = rateLimiterHelper.checkAndConsume(
        partitionKey,
        rateLimit.requests(),
        rateLimit.windowSeconds()
    );

    injectRateLimitHeader(remaining);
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
   * Resolves partition key identity based on policy type.
   *
   * @param partitionPolicy policy identifier ("clientIp", "tenant", or literal key)
   * @return resolved string key
   */
  public String resolvePartitionKey(final String partitionPolicy) {
    if (Objects.equals(partitionPolicy, RateLimitConstant.PARTITION_TENANT)) {
      final String tenantId = TenantContextHolder.getTenantId();
      if (Objects.nonNull(tenantId)) {
        return tenantId;
      }
    }

    final DynamicHttpRequest request = SpringRuntimeBridge.getCurrentHttpRequest();
    if (Objects.nonNull(request)) {
      final String forwardedFor = request.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR);
      if (Objects.nonNull(forwardedFor)) {
        final int commaIndex = forwardedFor.indexOf(RateLimitConstant.DELIMITER_COMMA);
        if (commaIndex > 0) {
          return forwardedFor.substring(0, commaIndex).trim();
        }
        return forwardedFor.trim();
      }
      final String remoteAddr = request.getRemoteAddr();
      if (Objects.nonNull(remoteAddr)) {
        return remoteAddr;
      }
    }

    return RateLimitConstant.DEFAULT_PARTITION_KEY;
  }

  /**
   * Injects remaining token header into the current HTTP response.
   *
   * @param remaining remaining allowed token count
   */
  public void injectRateLimitHeader(final int remaining) {
    final DynamicHttpResponse response = SpringRuntimeBridge.getCurrentHttpResponse();
    if (Objects.nonNull(response)) {
      response.setHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING, String.valueOf(remaining));
    }
  }
}
