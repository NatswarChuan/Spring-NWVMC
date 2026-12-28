package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.dto.BridgeProxyInvocationDto;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic reflection bridge adapting {@link GlobalExceptionHandler} into Spring WebMVC's
 * {@code HandlerExceptionResolver} using cached metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class WebMvcExceptionResolverBridge {

  private WebMvcExceptionResolverBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Creates a dynamic proxy implementing host HandlerExceptionResolver that delegates all
   * controller exceptions to {@link GlobalExceptionHandler}.
   *
   * @param exceptionHandler pure Java GlobalExceptionHandler bean
   * @param objectMapper Jackson ObjectMapper
   * @return HandlerExceptionResolver proxy instance
   */
  public static Object createHandlerExceptionResolverProxy(
      final GlobalExceptionHandler exceptionHandler, final ObjectMapper objectMapper) {
    try {
      final Class<?> resolverInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HANDLER_EXCEPTION_RESOLVER);
      final Class<?> orderedInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ORDERED);
      final Class<?> mavClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MODEL_AND_VIEW);
      return Proxy.newProxyInstance(
          resolverInterface.getClassLoader(),
          new Class<?>[] {resolverInterface, orderedInterface},
          (proxy, method, args) ->
              invokeHandlerExceptionResolverProxy(
                  BridgeProxyInvocationDto.builder()
                      .exceptionHandler(exceptionHandler).objectMapper(objectMapper)
                      .targetClass(mavClass).proxy(proxy).method(method).args(args).build()));
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_FAILED_TO_CREATE_HANDLER_EXCEPTION_R, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /**
   * Builds an updated {@code HandlerExceptionResolver} list inserting {@code resolverProxy}
   * immediately after {@code ExceptionHandlerExceptionResolver} so host
   * {@code @RestControllerAdvice} handlers run first.
   *
   * @param current existing resolver list in composite (nullable)
   * @param resolverProxy framework dynamic HandlerExceptionResolver proxy
   * @return newly ordered resolver list
   */
  public static List<Object> buildOrderedResolverList(
      final List<Object> current, final Object resolverProxy) {
    final List<Object> updated = new ArrayList<>();
    if (Objects.isNull(current)) {
      updated.add(resolverProxy);
      return updated;
    }
    int insertIndex = CommonConstant.ZERO;
    for (int i = CommonConstant.ZERO; i < current.size(); i++) {
      final Object candidate = current.get(i);
      if (isExceptionHandlerResolver(candidate)) {
        insertIndex = i + CommonConstant.ONE;
      }
      updated.add(candidate);
    }
    updated.add(insertIndex, resolverProxy);
    return updated;
  }

  /** Returns {@code true} when {@code candidate} is Spring's ExceptionHandlerExceptionResolver. */
  public static boolean isExceptionHandlerResolver(final Object candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    return Objects.equals(
        candidate.getClass().getName(),
        BridgeConstant.CLASS_EXCEPTION_HANDLER_EXCEPTION_RESOLVER);
  }

  /**
   * Dispatches method invocations on the dynamic HandlerExceptionResolver proxy.
   *
   * @param req proxy invocation descriptor
   * @return invocation result
   */
  public static Object invokeHandlerExceptionResolverProxy(final BridgeProxyInvocationDto req) {
    final String methodName = req.getMethod().getName();
    if (Objects.equals(methodName, CommonConstant.STR_GET_ORDER)) {
      return BridgeConstant.LOWEST_PRECEDENCE_MINUS_TEN;
    }
    if (Objects.equals(methodName, CommonConstant.STR_RESOLVE_EXCEPTION)) {
      return handleAndWriteExceptionResponse(
          BridgeProxyInvocationDto.builder()
              .exceptionHandler(req.getExceptionHandler())
              .objectMapper(req.getObjectMapper())
              .response((HttpServletResponse) req.getArgs()[CommonConstant.ONE])
              .throwable((Throwable) req.getArgs()[CommonConstant.THREE])
              .targetClass(req.getTargetClass())
              .build());
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(req.getProxy(), req.getArgs());
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          req.getProxy(), CommonConstant.STR_DYNAMIC_GLOBAL_HANDLER_EXCEPTION_RES, methodName);
    }
    return null;
  }

  /**
   * Invokes GlobalExceptionHandler, writes status, headers, and JSON body into HttpServletResponse,
   * and returns an empty ModelAndView to signal exception resolution completion.
   *
   * @param req invocation descriptor carrying handler, mapper, response, throwable, and ModelAndView class
   * @return empty ModelAndView instance
   */
  public static Object handleAndWriteExceptionResponse(final BridgeProxyInvocationDto req) {
    try {
      if (isResponseAlreadyCommitted(req.getResponse())) {
        return null;
      }
      final Throwable targetEx = unwrapExceptionCauseIfPresent(req.getThrowable());
      final Object responseEntity = req.getExceptionHandler().handleAnyException(targetEx);
      writeResponseEntityIfPresent(responseEntity, req.getResponse(), req.getObjectMapper());
      final Constructor<?> mavCtor = ReflectionMetadataCacheUtil.resolveConstructor(req.getTargetClass());
      if (Objects.nonNull(mavCtor)) {
        return mavCtor.newInstance();
      }
      return null;
    } catch (final Exception writeEx) {
      log.warn(CommonConstant.STR_EXCEPTION_RESPONSE_SERIALIZATION_FAI, writeEx.getMessage(), writeEx);
      return null;
    }
  }

  /** Returns {@code true} when {@code response} is non-null and already committed. */
  public static boolean isResponseAlreadyCommitted(final HttpServletResponse response) {
    if (Objects.isNull(response)) {
      return false;
    }
    return response.isCommitted();
  }

  /**
   * Unwraps wrapper exceptions to their underlying cause.
   *
   * @param ex thrown exception
   * @return unwrapped cause or original exception
   */
  public static Throwable unwrapExceptionCauseIfPresent(final Throwable ex) {
    if (Objects.isNull(ex.getCause())) {
      return ex;
    }
    final String exClassName = ex.getClass().getSimpleName();
    if (Objects.equals(exClassName, CommonConstant.STR_UNDECLARED_THROWABLE_EXCEPTION)) {
      return ex.getCause();
    }
    if (Objects.equals(exClassName, CommonConstant.STR_INVOCATION_TARGET_EXCEPTION)) {
      return ex.getCause();
    }
    if (Objects.equals(exClassName, CommonConstant.STR_SERVLET_EXCEPTION)) {
      return ex.getCause();
    }
    return ex;
  }

  /**
   * Writes status, headers, and JSON body from a ResponseEntity into HttpServletResponse using
   * cached reflection lookups.
   *
   * @param responseEntity ResponseEntity instance
   * @param response HttpServletResponse instance
   * @param objectMapper Jackson ObjectMapper
   * @throws Exception if reflective access or stream writing fails
   */
  public static void writeResponseEntityIfPresent(
      final Object responseEntity,
      final HttpServletResponse response,
      final ObjectMapper objectMapper)
      throws Exception {
    if (Objects.isNull(responseEntity)) {
      return;
    }
    if (Objects.isNull(response)) {
      return;
    }
    if (response.isCommitted()) {
      return;
    }
    final Method getStatusMethod = ReflectionMetadataCacheUtil.resolveMethod(
        responseEntity.getClass(), CommonConstant.STR_GET_STATUS_CODE);
    final Object statusObj = getStatusMethod.invoke(responseEntity);
    final Method valueMethod =
        ReflectionMetadataCacheUtil.resolveMethod(statusObj.getClass(), CommonConstant.STR_VALUE);
    response.setStatus((int) valueMethod.invoke(statusObj));
    copyResponseHeaders(responseEntity, response);
    final Method getBodyMethod = ReflectionMetadataCacheUtil.resolveMethod(
        responseEntity.getClass(), CommonConstant.STR_GET_BODY);
    final Object body = getBodyMethod.invoke(responseEntity);
    response.setContentType(CommonConstant.STR_APPLICATION_JSON_CHARSET_UTF_8);
    response.setCharacterEncoding(CommonConstant.STR_UTF_8);
    if (Objects.isNull(body)) {
      return;
    }
    if (Objects.isNull(objectMapper)) {
      return;
    }
    final OutputStream out = response.getOutputStream();
    objectMapper.writeValue(out, body);
    out.flush();
  }

  /** Copies reflective {@code ResponseEntity} headers onto the active servlet response. */
  public static void copyResponseHeaders(
      final Object responseEntity, final HttpServletResponse response) throws Exception {
    final Method getHeadersMethod = ReflectionMetadataCacheUtil.resolveMethod(
        responseEntity.getClass(), CommonConstant.STR_GET_HEADERS);
    final Object headersObj = getHeadersMethod.invoke(responseEntity);
    if (!(headersObj instanceof Map<?, ?> headerMap)) {
      return;
    }
    for (final Map.Entry<?, ?> entry : headerMap.entrySet()) {
      writeSingleHeaderEntry(response, entry);
    }
  }

  /**
   * Writes a single multi-value header entry into HttpServletResponse.
   *
   * @param response HttpServletResponse instance
   * @param entry header map entry
   */
  public static void writeSingleHeaderEntry(
      final HttpServletResponse response, final Map.Entry<?, ?> entry) {
    final String key = String.valueOf(entry.getKey());
    final Object valList = entry.getValue();
    if (!(valList instanceof List<?> list)) {
      return;
    }
    if (list.isEmpty()) {
      return;
    }
    response.setHeader(key, String.valueOf(list.get(CommonConstant.ZERO)));
  }
}

