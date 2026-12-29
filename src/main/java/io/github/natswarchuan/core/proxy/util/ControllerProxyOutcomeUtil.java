package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.proxy.dto.IdempotencyGuardTokenDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.security.util.ControllerOperationVerbUtil;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java stateless utility handling post-invocation transforms, resilience handles, datasource
 * context propagation, and idempotency cleanup around dynamic controller proxy calls.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-03
 */
@Slf4j
public final class ControllerProxyOutcomeUtil {

  private ControllerProxyOutcomeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether a proxy response is a live async/streaming emitter that must skip body masking,
   * DTO projection, and HTTP ETag caching.
   *
   * @param result execution result object
   * @return {@code true} for {@code SseEmitter} streaming responses
   */
  public static boolean isStreamingResponse(final Object result) {
    if (Objects.isNull(result)) {
      return false;
    }
    if (result.getClass().getSimpleName().endsWith(CommonConstant.STR_SSE_EMITTER)) {
      return true;
    }
    return io.github.natswarchuan.common.util.DynamicResponseUtil
        .isStreamingResponseBodyInstance(result);
  }

  /**
   * Applies field-level masking, outbound {@code readDto} projection, and HTTP cache headers unless
   * the execution produced a streaming response.
   *
   * @param method invoked controller method descriptor
   * @param rawResult raw invocation return value
   * @param deps bundled proxy dependencies
   * @return transformed response payload
   */
  public static Object applyPostExecutionTransforms(
      final Method method, final Object rawResult, final ProxyInvocationDependenciesHelper deps) {
    if (isStreamingResponse(rawResult)) {
      return rawResult;
    }
    applyDataMaskingToResult(rawResult, deps);
    ControllerDtoContractUtil.applyReadDtoIfPresent(rawResult, deps);
    return applyHttpCache(method, rawResult, deps);
  }

  /**
   * Inspects response entity and applies declarative field-level masking when present.
   *
   * @param result invocation result
   * @param deps bundled runtime dependencies
   */
  public static void applyDataMaskingToResult(
      final Object result, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(result)) {
      return;
    }
    if (Objects.isNull(deps)) {
      return;
    }
    if (Objects.isNull(deps.getFieldSecurityMaskingHelper())) {
      return;
    }
    final io.github.natswarchuan.common.response.ApiResponse<?> apiResponse =
        ControllerDtoBindingUtil.unwrapApiResponse(result);
    if (Objects.nonNull(apiResponse)) {
      applyDetachedMaskingToResponse(apiResponse, deps.getFieldSecurityMaskingHelper());
    }
  }

  /** Masks a detached clone of {@code apiResponse} data without mutating managed entities. */
  public static <T> void applyDetachedMaskingToResponse(
      final io.github.natswarchuan.common.response.ApiResponse<T> apiResponse,
      final io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper maskingHelper) {
    apiResponse.setData(maskingHelper.maskDetachedCopy(apiResponse.getData()));
  }

  /**
   * Applies HTTP caching evaluation when configured on the active controller or method.
   *
   * @param method invoked method descriptor
   * @param result execution result
   * @param deps bundled proxy dependencies
   * @return cached or enriched result
   */
  public static Object applyHttpCache(
      final Method method, final Object result, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getHttpCacheEvaluatorHelper())) {
      return result;
    }
    return deps.getHttpCacheEvaluatorHelper()
        .applyHttpCacheIfConfigured(
            ControllerDtoContractUtil.resolveActiveControllerInterface(), method, result);
  }

  /**
   * Resolves effective resilience circuit breaker for the active proxy controller and method.
   *
   * @param entityClass managed entity class
   * @param method invoked method descriptor
   * @param deps bundled proxy dependencies
   * @return active {@link CircuitBreaker} or {@code null}
   */
  public static CircuitBreaker resolveEffectiveCircuitBreaker(
      final Class<?> entityClass,
      final Method method,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return null;
    }
    return deps.getCircuitBreakerHelper()
        .resolveCircuitBreaker(
            ControllerDtoContractUtil.resolveActiveControllerInterface(), method, entityClass);
  }

  /**
   * Resolves effective retry configuration for the active proxy controller and method.
   *
   * @param entityClass managed entity class
   * @param method invoked method descriptor
   * @param deps bundled proxy dependencies
   * @return active {@link Retry} or {@code null}
   */
  public static Retry resolveEffectiveRetry(
      final Class<?> entityClass,
      final Method method,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getRetryHelper())) {
      return null;
    }
    return deps.getRetryHelper()
        .resolveRetry(
            ControllerDtoContractUtil.resolveActiveControllerInterface(), method, entityClass);
  }

  /**
   * Acquires execution permission from an active resilience circuit breaker if configured.
   *
   * @param circuitBreaker target circuit breaker instance
   * @param deps bundled runtime dependencies
   */
  public static void acquireCircuitBreakerPermission(
      final CircuitBreaker circuitBreaker, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return;
    }
    if (Objects.isNull(circuitBreaker)) {
      return;
    }
    deps.getCircuitBreakerHelper().acquirePermission(circuitBreaker);
  }

  /**
   * Releases an unused Resilience4j execution permit when subsequent guard setup fails prior to
   * downstream invocation.
   *
   * @param circuitBreaker target circuit breaker instance (nullable)
   */
  public static void releaseCircuitBreakerPermissionIfAcquired(final CircuitBreaker circuitBreaker) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_RELEASE_CB_PERMIT);
    try {
      if (Objects.isNull(circuitBreaker)) {
        return;
      }
      circuitBreaker.releasePermission();
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_RELEASE_CB_PERMIT);
    }
  }

  /**
   * Acquires an idempotency guard token descriptor when active for controller, entity, or method.
   *
   * @param entityClass managed entity class
   * @param method invoked method descriptor
   * @param deps bundled proxy dependencies
   * @return acquired {@link IdempotencyGuardTokenDto} or {@code null}
   */
  public static IdempotencyGuardTokenDto beginIdempotencyGuardToken(
      final Class<?> entityClass,
      final Method method,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getProxyIdempotencyGuardHelper())) {
      return null;
    }
    return deps.getProxyIdempotencyGuardHelper()
        .acquireGuardToken(
            ControllerDtoContractUtil.resolveActiveControllerInterface(), entityClass, method);
  }

  /**
   * Binds datasource routing key into thread-local context based on HTTP/method verb metadata.
   *
   * @param method target method descriptor
   * @param deps bundled runtime dependencies
   */
  public static void bindDataSourceContext(
      final Method method, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getDataSourceRoutingResolverHelper())) {
      return;
    }
    final boolean isRead = ControllerOperationVerbUtil.isReadOperation(method, method.getName());
    final String targetKey =
        deps.getDataSourceRoutingResolverHelper().resolveTargetDataSource(method, isRead);
    DataSourceContextHolder.setDataSourceKey(targetKey);
  }

  /**
   * Restores previous datasource routing key into thread-local context.
   *
   * @param previousKey previous routing key
   */
  public static void restoreDataSourceContext(final String previousKey) {
    if (Objects.nonNull(previousKey)) {
      DataSourceContextHolder.setDataSourceKey(previousKey);
      return;
    }
    DataSourceContextHolder.clear();
  }

  /**
   * Marks an active dynamic proxy idempotency token completed preserving TTL and claim ownership.
   *
   * @param token acquired guard token (nullable)
   * @param deps bundled runtime dependencies
   */
  public static void completeIdempotency(
      final IdempotencyGuardTokenDto token, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(token)) {
      return;
    }
    if (Objects.isNull(deps.getProxyIdempotencyGuardHelper())) {
      return;
    }
    deps.getProxyIdempotencyGuardHelper()
        .completeSafely(token.getKey(), token.getTtlSeconds(), token.getClaimToken());
  }

  /**
   * Releases an in-flight dynamic proxy idempotency token on execution failure when matching owner.
   *
   * @param token acquired guard token (nullable)
   * @param deps bundled runtime dependencies
   */
  public static void releaseIdempotency(
      final IdempotencyGuardTokenDto token, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(token)) {
      return;
    }
    if (Objects.isNull(deps.getProxyIdempotencyGuardHelper())) {
      return;
    }
    deps.getProxyIdempotencyGuardHelper().releaseSafely(token.getKey(), token.getClaimToken());
  }

  /**
   * Extracts wrapped HTTP response body via cached accessor for auxiliary wrappers.
   *
   * @param result candidate response wrapper
   * @return inner body property or {@code null}
   */
  public static Object extractWrappedBody(final Object result) {
    return PureJavaBeanAccessorUtil.getPropertyValue(result, CommonConstant.STR_BODY);
  }
}
