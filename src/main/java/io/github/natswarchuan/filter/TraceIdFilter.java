package io.github.natswarchuan.filter;

import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.common.util.LocaleResolutionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.util.Locale;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.module.tracing.dto.W3cTraceContextDto;
import io.github.natswarchuan.module.tracing.helper.W3cTraceContextPropagatorHelper;
import java.lang.reflect.Method;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Pure Java filter extracting or generating W3C TraceContext headers (RFC 9110 / W3C Trace Context recommendation)
 * and propagating trace identifiers into SLF4J MDC and HTTP response headers across the request lifecycle.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@AutoComponent
@OrderPriority(1)
public class TraceIdFilter implements HttpFilterHandler {

  private final W3cTraceContextPropagatorHelper propagatorHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Default public constructor initializing default helper instance.
   */
  public TraceIdFilter() {
    this(new W3cTraceContextPropagatorHelper(), null);
  }

  /**
   * Constructor with dependency injection.
   *
   * @param propagatorHelper injected W3C TraceContext propagator helper
   */
  public TraceIdFilter(final W3cTraceContextPropagatorHelper propagatorHelper) {
    this(propagatorHelper, null);
  }

  /**
   * Constructor injecting trace propagator and configured framework i18n properties.
   *
   * @param propagatorHelper injected W3C TraceContext propagator helper
   * @param frameworkProperties bound framework configuration properties
   */
  public TraceIdFilter(
      final W3cTraceContextPropagatorHelper propagatorHelper,
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(propagatorHelper)) {
      this.propagatorHelper = new W3cTraceContextPropagatorHelper();
    } else {
      this.propagatorHelper = propagatorHelper;
    }
    this.frameworkProperties = frameworkProperties;
  }

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain) throws Exception {
    final String incomingTraceparent = request.getHeader(HttpHeaderConstant.HEADER_W3C_TRACEPARENT);
    final String incomingTracestate = request.getHeader(HttpHeaderConstant.HEADER_W3C_TRACESTATE);
    final String incomingRequestId = request.getHeader(HttpHeaderConstant.HEADER_TRACE_ID);

    final W3cTraceContextDto context = propagatorHelper.parseOrGenerateContext(
        incomingTraceparent,
        incomingTracestate,
        incomingRequestId
    );

    final Locale requestLocale =
        LocaleResolutionUtil.resolveConfiguredRequestLocale(request, this.frameworkProperties);
    LocaleContextUtil.setLocale(requestLocale);

    MDC.put(CommonConstant.KEY_TRACE_ID, context.getTraceId());
    MDC.put(CommonConstant.KEY_SPAN_ID, context.getSpanId());
    MDC.put(CommonConstant.KEY_PARENT_SPAN_ID, context.getParentSpanId());
    if (Objects.nonNull(context.getTracestate())) {
      MDC.put(HttpHeaderConstant.HEADER_W3C_TRACESTATE, context.getTracestate());
    }

    response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, context.getTraceId());
    response.setHeader(HttpHeaderConstant.HEADER_W3C_TRACEPARENT, context.toTraceparentHeader());
    response.setHeader(HttpHeaderConstant.HEADER_SPAN_ID, context.getSpanId());
    appendHstsHeaderIfHttps(request, response);

    try {
      filterChain.doFilter(request, response);
    } finally {
      LocaleContextUtil.clearLocale();
      MDC.remove(CommonConstant.KEY_TRACE_ID);
      MDC.remove(CommonConstant.KEY_SPAN_ID);
      MDC.remove(CommonConstant.KEY_PARENT_SPAN_ID);
      MDC.remove(HttpHeaderConstant.HEADER_W3C_TRACESTATE);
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
   * Reads or generates trace identifier from wrapped or raw request.
   *
   * @param request HTTP request
   * @return valid trace ID string
   */
  public String extractOrGenerateTraceId(final Object request) {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final String incomingRequestId = req.getHeader(HttpHeaderConstant.HEADER_TRACE_ID);
    final String incomingTraceparent = req.getHeader(HttpHeaderConstant.HEADER_W3C_TRACEPARENT);
    final W3cTraceContextDto context = propagatorHelper.parseOrGenerateContext(
        incomingTraceparent,
        null,
        incomingRequestId
    );
    return context.getTraceId();
  }

  /**
   * Emits HTTP Strict-Transport-Security when the incoming request arrived over HTTPS.
   *
   * @param request active HTTP request abstraction
   * @param response active HTTP response abstraction
   */
  public void appendHstsHeaderIfHttps(
      final DynamicHttpRequest request, final DynamicHttpResponse response) {
    if (!isHttpsRequest(request)) {
      return;
    }
    response.setHeader(
        SecurityConstant.HEADER_STRICT_TRANSPORT_SECURITY, SecurityConstant.HEADER_VALUE_HSTS);
  }

  /**
   * Evaluates direct HTTPS scheme or trusted reverse-proxy forwarded HTTPS protocol header.
   *
   * @param request active HTTP request abstraction
   * @return {@code true} when transport or trusted proxy protocol is HTTPS
   */
  public boolean isHttpsRequest(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return false;
    }
    final String nativeScheme = resolveNativeRequestScheme(request);
    if (HttpHeaderConstant.SCHEME_HTTPS.equalsIgnoreCase(nativeScheme)) {
      return true;
    }
    if (!isTrustForwardedHeadersEnabled()) {
      return false;
    }
    final String proto = request.getHeader(HttpHeaderConstant.HEADER_FORWARDED_PROTO);
    return HttpHeaderConstant.SCHEME_HTTPS.equalsIgnoreCase(proto);
  }

  /**
   * Resolves the underlying servlet URI scheme reflectively without compile-time servlet imports.
   *
   * @param request active HTTP request abstraction
   * @return URI scheme string or {@code null} when unavailable
   */
  public String resolveNativeRequestScheme(final DynamicHttpRequest request) {
    final Object nativeReq = request.getNativeRequest();
    if (Objects.isNull(nativeReq)) {
      return null;
    }
    try {
      final Method getScheme =
          ReflectionMetadataCacheUtil.resolveMethod(
              nativeReq.getClass(), HttpHeaderConstant.METHOD_GET_SCHEME);
      if (Objects.isNull(getScheme)) {
        return null;
      }
      final Object value = getScheme.invoke(nativeReq);
      if (Objects.isNull(value)) {
        return null;
      }
      return String.valueOf(value);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Returns whether trusted reverse-proxy forwarded headers may indicate TLS termination.
   *
   * @return {@code true} when {@code X-Forwarded-Proto} is trusted
   */
  public boolean isTrustForwardedHeadersEnabled() {
    if (Objects.isNull(this.frameworkProperties)) {
      return false;
    }
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    return security.isTrustForwardedHeaders();
  }
}
