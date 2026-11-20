package io.github.natswarchuan.core.resolver;

/**
 * Pure Java SPI contract mirroring Spring MVC {@code HandlerMethodArgumentResolver} without any
 * compile-time framework dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-14
 */
public interface DynamicMethodArgumentResolver {

  /**
   * Evaluates whether the given method parameter handle is supported by this resolver.
   *
   * @param parameter host MethodParameter instance
   * @return {@code true} if this resolver binds the parameter
   */
  boolean supportsParameter(Object parameter);

  /**
   * Resolves the argument value for a supported method parameter from the incoming web request.
   *
   * @param parameter host MethodParameter instance
   * @param webRequest host NativeWebRequest instance
   * @return resolved argument instance or {@code null}
   * @throws Exception if argument binding or validation fails
   */
  Object resolveArgument(Object parameter, Object webRequest) throws Exception;
}
