package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.RateLimitPolicyProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Stateless bucket routing and opt-in distributed Redis rate-limit delegation utility supporting
 * dedicated signed-download buckets and HTTP 503 outage handling without expanding filter size.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class RateLimitBucketPolicyUtil {

  private RateLimitBucketPolicyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns {@code true} when normalized path targets local signed-download endpoint. */
  public static boolean isSignedDownloadPath(final String normalizedPath) {
    if (Objects.isNull(normalizedPath)) {
      return false;
    }
    return normalizedPath.startsWith(StorageConstant.DEFAULT_LOCAL_SIGNED_PATH);
  }

  /** Checks opt-in distributed {@link RateLimiterProvider}; returns {@code 200}/{@code 429}/{@code 503}. */
  public static int checkDistributedLimit(
      final RuntimeContext runtimeContext,
      final String bucketKey,
      final int maxAllowed) {
    if (Objects.isNull(runtimeContext)) {
      return StandardHttpStatus.OK.value();
    }
    final RateLimiterProvider provider = resolveProvider(runtimeContext);
    if (Objects.isNull(provider)) {
      return StandardHttpStatus.OK.value();
    }
    try {
      provider.checkAndConsume(bucketKey, maxAllowed, CommonConstant.ONE);
      return StandardHttpStatus.OK.value();
    } catch (final RateLimitExceededException exceeded) {
      return StandardHttpStatus.TOO_MANY_REQUESTS.value();
    } catch (final ServiceUnavailableBusinessException outage) {
      return StandardHttpStatus.SERVICE_UNAVAILABLE.value();
    }
  }

  /** Resolves optional {@link RateLimiterProvider} bean from {@link RuntimeContext}. */
  public static RateLimiterProvider resolveProvider(final RuntimeContext runtimeContext) {
    try {
      return runtimeContext.getBean(RateLimiterProvider.class);
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Returns {@code true} when distributed rate limiting is explicitly opted in. */
  public static boolean isDistributedEnabled(final RateLimitPolicyProperties policy) {
    if (Objects.isNull(policy)) {
      return false;
    }
    return policy.isDistributed();
  }

  /** Writes localized UTF-8 HTTP 503 JSON response when backing distributed store is unavailable. */
  public static void writeServiceUnavailableResponse(
      final ObjectMapper objectMapper,
      final MessageHelper messageHelper,
      final DynamicHttpResponse response) {
    if (Objects.isNull(response)) {
      return;
    }
    try {
      response.setStatus(StandardHttpStatus.SERVICE_UNAVAILABLE.value());
      response.setContentType(
          io.github.natswarchuan.common.constant.StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
      response.setCharacterEncoding(StandardCharsets.UTF_8.name());
      String msg = ErrorConstant.MSG_SERVICE_UNAVAILABLE;
      if (Objects.nonNull(messageHelper)) {
        msg = messageHelper.getMessageOrDefault(ErrorConstant.ERR_SERVICE_UNAVAILABLE, null, msg);
      }
      final ApiResponse<Void> body =
          ApiResponse.error(ErrorConstant.ERR_SERVICE_UNAVAILABLE, msg);
      response.getWriter().write(objectMapper.writeValueAsString(body));
    } catch (final Exception ex) {
      log.warn(ErrorConstant.MSG_SERVICE_UNAVAILABLE);
    }
  }

  /** Resolves {@link RuntimeContext} safely from properties or returns {@code null}. */
  public static boolean shouldUseDistributedForPath(
      final RateLimitPolicyProperties policy, final boolean isAuth, final boolean isSigned) {
    if (!isDistributedEnabled(policy)) {
      return false;
    }
    if (isAuth) {
      return true;
    }
    return isSigned;
  }

  /** Computes bucket key isolating auth, signed-download, and general traffic cleanly. */
  public static String resolveSignedOrAuthBucket(
      final boolean isSigned, final String clientIp, final String fallbackKey) {
    if (isSigned) {
      return SecurityConstant.BUCKET_PREFIX_SIGNED + clientIp;
    }
    return fallbackKey;
  }

  /** Resolves per-second cap for signed-download bucket from policy properties. */
  public static int resolveSignedCap(
      final RateLimitPolicyProperties policy, final int fallbackCap) {
    if (Objects.isNull(policy)) {
      return fallbackCap;
    }
    return Math.max(CommonConstant.ONE, policy.getSignedDownloadPerSecond());
  }

  /** Extracts non-null properties reference or {@code null}. */
  public static RateLimitPolicyProperties extractPolicy(final ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return null;
    }
    if (Objects.isNull(props.getSecurity())) {
      return null;
    }
    return props.getSecurity().getRateLimit();
  }
}
