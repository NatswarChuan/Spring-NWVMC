package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.StandardMediaType;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.lang.reflect.InvocationHandler;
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
      final Class<?> restClientClass = Class.forName(BridgeConstant.CLASS_REST_CLIENT);
      final Object builder = restClientClass.getMethod("builder").invoke(null);
      final Class<?> builderClass = Class.forName(BridgeConstant.CLASS_REST_CLIENT_BUILDER);
      final Method defaultHeaderMethod = builderClass.getMethod("defaultHeader", String.class, String[].class);
      defaultHeaderMethod.invoke(
          builder,
          HttpHeaderConstant.HEADER_CONTENT_TYPE,
          (Object) new String[]{StandardMediaType.APPLICATION_JSON}
      );
      defaultHeaderMethod.invoke(
          builder,
          HttpHeaderConstant.HEADER_ACCEPT,
          (Object) new String[]{StandardMediaType.APPLICATION_JSON}
      );

      final Class<?> interceptorInterface = Class.forName(BridgeConstant.CLASS_CLIENT_HTTP_REQUEST_INTERCEPTOR);
      final Object interceptorProxy = Proxy.newProxyInstance(
          interceptorInterface.getClassLoader(),
          new Class<?>[]{interceptorInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              if (Objects.equals(method.getName(), "intercept")) {
                return interceptAndPropagateTraceId(args[0], args[1], args[2]);
              }
              return null;
            }
          }
      );
      builderClass.getMethod("requestInterceptor", interceptorInterface).invoke(builder, interceptorProxy);
      return builderClass.getMethod("build").invoke(builder);
    } catch (final Exception ex) {
      log.debug("Reflective RestClient initialization fallback: {}", ex.getMessage());
      return new Object();
    }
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
    final Object headers = request.getClass().getMethod("getHeaders").invoke(request);
    headers.getClass().getMethod("set", String.class, String.class)
        .invoke(headers, HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    return execution.getClass()
        .getMethod("execute", Class.forName(BridgeConstant.CLASS_HTTP_REQUEST), byte[].class)
        .invoke(execution, request, body);
  }
}
