package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Configuration initializing modern HTTP RestClient with distributed correlation trace propagation.
 *
 * <p>Automatically propagates the distributed correlation trace header {@code X-Request-ID}
 * across microservice boundaries with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
public class RestClientConfig {

  /**
   * Initializes the shared RestClient bean for outbound integrations reflectively.
   *
   * @return the configured RestClient instance
   */
  @AutoBean(value = CommonConstant.BEAN_REST_CLIENT, targetTypeName = BridgeConstant.CLASS_REST_CLIENT)
  public Object restClient() {
    try {
      final Class<?> restClientClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REST_CLIENT);
      final Method builderFactoryMethod =
          ReflectionMetadataCacheUtil.resolveMethod(restClientClass, CommonConstant.STR_BUILDER);
      final Object builder = builderFactoryMethod.invoke(null);
      final Class<?> builderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REST_CLIENT_BUILDER);
      applyDefaultJsonHeaders(builderClass, builder);
      final Class<?> interceptorInterface = ReflectionMetadataCacheUtil.resolveClass(
          BridgeConstant.CLASS_CLIENT_HTTP_REQUEST_INTERCEPTOR);
      final Object interceptorProxy = Proxy.newProxyInstance(
          interceptorInterface.getClassLoader(),
          new Class<?>[]{interceptorInterface},
          this::invokeRequestInterceptorProxy
      );
      final Method interceptorMethod = ReflectionMetadataCacheUtil.resolveMethod(
          builderClass, CommonConstant.STR_REQUEST_INTERCEPTOR, interceptorInterface);
      interceptorMethod.invoke(builder, interceptorProxy);
      final Method buildMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builderClass, CommonConstant.STR_BUILD);
      return buildMethod.invoke(builder);
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_REFLECTIVE_REST_CLIENT_INITIALIZATIO, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /** Registers default JSON Content-Type and Accept headers on a RestClient builder. */
  public void applyDefaultJsonHeaders(final Class<?> builderClass, final Object builder)
      throws Exception {
    final Method defaultHeaderMethod = ReflectionMetadataCacheUtil.resolveMethod(
        builderClass, CommonConstant.STR_DEFAULT_HEADER, String.class, String[].class);
    defaultHeaderMethod.invoke(
        builder,
        HttpHeaderConstant.HEADER_CONTENT_TYPE,
        (Object) new String[]{StandardMediaTypeConstant.APPLICATION_JSON});
    defaultHeaderMethod.invoke(
        builder,
        HttpHeaderConstant.HEADER_ACCEPT,
        (Object) new String[]{StandardMediaTypeConstant.APPLICATION_JSON});
  }

  /**
   * Handles method invocations on the dynamic ClientHttpRequestInterceptor proxy.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args invocation arguments
   * @return invocation result
   * @throws Exception if request execution fails
   */
  public Object invokeRequestInterceptorProxy(
      final Object proxy,
      final Method method,
      final Object[] args) throws Exception {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, CommonConstant.STR_INTERCEPT, methodName);
    }
    if (!Objects.equals(methodName, CommonConstant.STR_INTERCEPT)) {
      return null;
    }
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.THREE) {
      return null;
    }
    return interceptAndPropagateTraceId(
        args[CommonConstant.ZERO], args[CommonConstant.ONE], args[CommonConstant.TWO]);
  }

  /**
   * Propagates X-Request-ID header on outbound HTTP requests and executes the client request.
   *
   * @param request outbound request
   * @param body request body byte array
   * @param execution request execution chain
   * @return client HTTP response
   * @throws Exception if execution fails
   */
  public Object interceptAndPropagateTraceId(
      final Object request,
      final Object body,
      final Object execution) throws Exception {
    final String existingTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    final String traceId;
    if (Objects.nonNull(existingTraceId)) {
      traceId = existingTraceId;
    } else {
      traceId = UuidUtil.generateUuidV7().toString();
    }
    final Method getHeadersMethod = ReflectionMetadataCacheUtil.resolveMethod(
        request.getClass(), CommonConstant.STR_GET_HEADERS);
    final Object headers = getHeadersMethod.invoke(request);
    final Method setHeaderMethod = ReflectionMetadataCacheUtil.resolveMethod(
        headers.getClass(), CommonConstant.SETTER_PREFIX, String.class, String.class);
    setHeaderMethod.invoke(headers, HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    final Class<?> httpRequestClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_REQUEST);
    final Method executeMethod = ReflectionMetadataCacheUtil.resolveMethod(
        execution.getClass(), CommonConstant.STR_EXECUTE, httpRequestClass, byte[].class);
    return executeMethod.invoke(execution, request, body);
  }
}
