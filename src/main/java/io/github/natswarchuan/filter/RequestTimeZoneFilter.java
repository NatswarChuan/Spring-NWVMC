package io.github.natswarchuan.filter;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import java.time.ZoneId;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java filter resolving and binding client request TimeZone to {@link TimeZoneContextHolder}.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@OrderPriority(5)
@RequiredArgsConstructor
public class RequestTimeZoneFilter implements HttpFilterHandler {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Default public constructor.
   */
  public RequestTimeZoneFilter() {
    this.frameworkProperties = null;
  }

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain) throws Exception {
    final ZoneId resolvedZone = resolveClientTimeZone(request);
    TimeZoneContextHolder.setTimeZone(resolvedZone);
    response.setHeader(HttpHeaderConstant.HEADER_TIMEZONE, resolvedZone.getId());

    try {
      filterChain.doFilter(request, response);
    } finally {
      TimeZoneContextHolder.clear();
    }
  }

  /**
   * Universal adapter method compatible with native servlet requests (jakarta or javax).
   *
   * @param request raw servlet request
   * @param response raw servlet response
   * @param filterChain raw filter chain
   * @throws Exception when processing fails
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
   * Resolves target ZoneId from framework request headers or properties.
   *
   * @param request framework HTTP request
   * @return resolved ZoneId
   */
  public ZoneId resolveClientTimeZone(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return resolveConfiguredDefaultZone();
    }
    if (!isHeaderTimezoneEnabled()) {
      return resolveConfiguredDefaultZone();
    }
    final ZoneId xTimezone = resolveZoneIdFromHeader(request, HttpHeaderConstant.HEADER_TIMEZONE);
    if (Objects.nonNull(xTimezone)) {
      return xTimezone;
    }
    final ZoneId stdTimeZone = resolveZoneIdFromHeader(request, HttpHeaderConstant.HEADER_TIME_ZONE);
    if (Objects.nonNull(stdTimeZone)) {
      return stdTimeZone;
    }
    return resolveConfiguredDefaultZone();
  }

  /** Checks whether client header timezone override is enabled in {@code dateTime} properties. */
  public boolean isHeaderTimezoneEnabled() {
    if (Objects.isNull(frameworkProperties)) {
      return true;
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return true;
    }
    return frameworkProperties.getDateTime().isEnableHeaderTimezone();
  }

  /**
   * Parses a {@link ZoneId} from a specific HTTP request header when present and non-blank.
   *
   * @param request framework HTTP request
   * @param headerName target header name
   * @return parsed {@link ZoneId} or {@code null}
   */
  public ZoneId resolveZoneIdFromHeader(
      final DynamicHttpRequest request, final String headerName) {
    final String rawValue = request.getHeader(headerName);
    if (Objects.isNull(rawValue)) {
      return null;
    }
    final String trimmed = rawValue.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (trimmed.length() > SecurityConstant.MAX_TIMEZONE_HEADER_LENGTH) {
      return null;
    }
    return TimeZoneContextHolder.parseZoneIdSafe(trimmed);
  }

  /**
   * Resolves target ZoneId from raw servlet request.
   *
   * @param request raw servlet request
   * @return resolved ZoneId
   */
  public ZoneId resolveClientTimeZone(final Object request) {
    if (Objects.isNull(request)) {
      return resolveConfiguredDefaultZone();
    }
    return resolveClientTimeZone(DynamicServletFilterBridge.wrapRequest(request));
  }

  /**
   * Resolves configured default ZoneId from ControllerToApiProperties.
   *
   * @return default ZoneId
   */
  public ZoneId resolveConfiguredDefaultZone() {
    if (Objects.isNull(frameworkProperties)) {
      return TimeZoneContextHolder.parseZoneIdSafe(CommonConstant.EMPTY_STRING);
    }
    if (Objects.isNull(frameworkProperties.getDateTime())) {
      return TimeZoneContextHolder.parseZoneIdSafe(CommonConstant.EMPTY_STRING);
    }
    final String defaultZone = frameworkProperties.getDateTime().getDefaultTimezone();
    return TimeZoneContextHolder.parseZoneIdSafe(defaultZone);
  }
}
