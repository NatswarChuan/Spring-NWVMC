package io.github.natswarchuan.core.handler;

/**
 * Pure Java SPI contract mirroring Spring MVC {@code HandlerMethodReturnValueHandler} without any
 * compile-time framework dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-14
 */
public interface DynamicMethodReturnValueHandler {

  /**
   * Evaluates whether the given controller return type handle is handled by this handler.
   *
   * @param returnType host MethodParameter describing the return type
   * @return {@code true} if this handler writes the return value
   */
  boolean supportsReturnType(Object returnType);

  /**
   * Serializes or writes the controller return value directly to the active HTTP response.
   *
   * @param returnValue controller return value
   * @param returnType host MethodParameter describing the return type
   * @param webRequest host NativeWebRequest instance
   * @throws Exception if response serialization or writing fails
   */
  void handleReturnValue(Object returnValue, Object returnType, Object webRequest) throws Exception;
}
