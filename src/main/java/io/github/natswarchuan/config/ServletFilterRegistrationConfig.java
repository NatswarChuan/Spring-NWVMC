package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.exception.handler.ServletFilterExceptionHandler;
import io.github.natswarchuan.filter.RateLimitingFilter;
import io.github.natswarchuan.filter.RequestTimeZoneFilter;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java configuration lazily registering servlet {@code FilterRegistrationBean} proxies for
 * framework exception handling, timezone resolution, and HTTP rate limiting.
 *
 * <p>Executes after {@code ObjectMapper} and framework properties are bound, adding zero
 * compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
@AutoConfigurationBean
@RequiredArgsConstructor
public class ServletFilterRegistrationConfig {

  private final ServletFilterExceptionHandler servletFilterExceptionHandler;
  private final RequestTimeZoneFilter requestTimeZoneFilter;
  private final RateLimitingFilter rateLimitingFilter;

  /**
   * Registers {@link ServletFilterExceptionHandler} directly after {@code TraceIdFilter}.
   *
   * @return reflective {@code FilterRegistrationBean} instance or {@code null}
   */
  @AutoBean(
      value = BridgeConstant.BEAN_EXCEPTION_HANDLER_FILTER_REGISTRATION,
      targetTypeName = BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN)
  public Object servletFilterExceptionHandlerRegistrationBean() {
    return buildFilterRegistrationBean(
        this.servletFilterExceptionHandler,
        BridgeConstant.FILTER_NAME_EXCEPTION_HANDLER,
        BridgeConstant.FILTER_ORDER_EXCEPTION_HANDLER);
  }

  /**
   * Registers {@link RequestTimeZoneFilter} directly after the servlet exception handler.
   *
   * @return reflective {@code FilterRegistrationBean} instance or {@code null}
   */
  @AutoBean(
      value = BridgeConstant.BEAN_TIMEZONE_FILTER_REGISTRATION,
      targetTypeName = BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN)
  public Object requestTimeZoneFilterRegistrationBean() {
    return buildFilterRegistrationBean(
        this.requestTimeZoneFilter,
        BridgeConstant.FILTER_NAME_TIMEZONE,
        BridgeConstant.FILTER_ORDER_TIMEZONE);
  }

  /**
   * Registers {@link RateLimitingFilter} after Spring Security ({@code -100}) before MVC.
   *
   * @return reflective {@code FilterRegistrationBean} instance or {@code null}
   */
  @AutoBean(
      value = BridgeConstant.BEAN_RATE_LIMIT_FILTER_REGISTRATION,
      targetTypeName = BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN)
  public Object rateLimitingFilterRegistrationBean() {
    return buildFilterRegistrationBean(
        this.rateLimitingFilter,
        BridgeConstant.FILTER_NAME_RATE_LIMIT,
        BridgeConstant.FILTER_ORDER_RATE_LIMIT);
  }

  /**
   * Builds a reflective Spring Boot {@code FilterRegistrationBean} wrapping a pure-Java handler.
   *
   * @param handler framework servlet filter handler
   * @param filterName registered servlet filter name
   * @param order servlet filter precedence order
   * @return configured {@code FilterRegistrationBean} or {@code null} if servlet API unavailable
   */
  public Object buildFilterRegistrationBean(
      final HttpFilterHandler handler, final String filterName, final int order) {
    final Object filterProxy = DynamicServletFilterBridge.createFilterProxy(handler);
    if (Objects.isNull(filterProxy)) {
      return null;
    }
    try {
      final Class<?> regClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN);
      final Class<?> filterInterface = DynamicServletFilterBridge.resolveFilterInterface();
      final Object registration =
          ReflectionMetadataCacheUtil.resolveConstructor(regClass).newInstance();
      ReflectionMetadataCacheUtil.resolveMethod(
              regClass, CommonConstant.STR_SET_FILTER, filterInterface)
          .invoke(registration, filterProxy);
      ReflectionMetadataCacheUtil.resolveMethod(regClass, CommonConstant.STR_SET_ORDER, int.class)
          .invoke(registration, order);
      ReflectionMetadataCacheUtil.resolveMethod(
              regClass, CommonConstant.STR_ADD_URL_PATTERNS, String[].class)
          .invoke(registration, (Object) new String[] {BridgeConstant.URL_PATTERN_ALL});
      ReflectionMetadataCacheUtil.resolveMethod(regClass, CommonConstant.STR_SET_NAME, String.class)
          .invoke(registration, filterName);
      return registration;
    } catch (final Exception ex) {
      log.debug(BridgeConstant.LOG_FILTER_BEAN_REG_SKIPPED, filterName, ex.getMessage(), ex);
      return null;
    }
  }
}
