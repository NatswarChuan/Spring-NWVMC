package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.dto.RuntimeDispatchContextDto;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Pure stateless writer emitting localized UTF-8 HTTP 429 rate-limit responses reusing active MDC
 * {@code traceId} correlation tokens.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class RateLimitResponseWriterUtil {

  private RateLimitResponseWriterUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Writes localized UTF-8 HTTP 429 JSON response with {@code Retry-After} and limit headers. */
  public static void writeRateLimitExceededResponse(final RuntimeDispatchContextDto ctx)
      throws Exception {
    final DynamicHttpResponse response = ctx.getResponse();
    final ObjectMapper objectMapper = ctx.getObjectMapper();
    response.setStatus(StandardHttpStatus.TOO_MANY_REQUESTS.value());
    response.setContentType(StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setHeader(
        SecurityConstant.HEADER_RETRY_AFTER, SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    response.setHeader(SecurityConstant.HEADER_RATE_LIMIT_LIMIT, String.valueOf(ctx.getLimit()));
    final String traceId = resolveTraceIdFromMdcOrNew();
    response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    final Locale locale = LocaleResolutionUtil.resolveDefaultSupportedLocale(ctx.getRequest());
    final String localized = resolveLocalizedRateLimitMessage(ctx.getMessageHelper(), locale);
    final ApiResponse<Void> errorResponse =
        ApiResponse.errorWithTraceId(SecurityConstant.ERR_TOO_MANY_REQUESTS, localized, traceId);
    response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
  }

  /** Reuses existing MDC traceId when available, otherwise generates UUIDv7. */
  public static String resolveTraceIdFromMdcOrNew() {
    final String existing = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    return UuidUtil.generateUuidV7String();
  }

  /** Resolves localized HTTP 429 message from 20-language bundles with English fallback. */
  public static String resolveLocalizedRateLimitMessage(
      final MessageHelper messageHelper, final Locale locale) {
    final String resolved =
        messageHelper.getMessageForLocale(SecurityConstant.ERR_TOO_MANY_REQUESTS, null, locale);
    if (Objects.isNull(resolved)) {
      return SecurityConstant.MSG_TOO_MANY_REQUESTS;
    }
    if (resolved.isBlank()) {
      return SecurityConstant.MSG_TOO_MANY_REQUESTS;
    }
    if (Objects.equals(resolved, SecurityConstant.ERR_TOO_MANY_REQUESTS)) {
      return SecurityConstant.MSG_TOO_MANY_REQUESTS;
    }
    return resolved;
  }
}
