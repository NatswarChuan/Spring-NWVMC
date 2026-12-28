package io.github.natswarchuan.core.bridge.dto;

import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying dynamic Spring MVC endpoint route binding details.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder(toBuilder = true)
public class MvcEndpointBindingDto {

  /** Host RequestMappingHandlerMapping instance. */
  private final Object handlerMapping;

  /** Target controller bean or dynamic proxy instance. */
  private final Object proxyInstance;

  /** Base URI path of the controller. */
  private final String basePath;

  /** Method-level URI subpath or alias subpath. */
  private final String subPath;

  /** Normalized full URI path. */
  private final String fullPath;

  /** HTTP method verb (GET, POST, PUT, PATCH, DELETE). */
  private final String httpMethod;

  /** Target Java method descriptor. */
  private final Method method;
}
