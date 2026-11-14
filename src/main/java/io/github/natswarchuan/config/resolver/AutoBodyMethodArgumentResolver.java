package io.github.natswarchuan.config.resolver;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.constant.StandardMediaType;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.core.proxy.ControllerProxyInvocationHandler;
import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoBody}.
 *
 * <p>Reads incoming HTTP request body payload as JSON, deserializes into target parameter type
 * via {@link ObjectMapper}, and triggers Bean Validation reflectively.
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@RequiredArgsConstructor
public class AutoBodyMethodArgumentResolver {

  private final ObjectMapper objectMapper;
  private final Object validator;

  /**
   * Checks whether parameter is annotated with @AutoBody.
   *
   * @param parameter parameter metadata descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_BODY)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_BODY)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves JSON request body into typed model object.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native request
   * @param binderFactory binder factory
   * @return deserialized typed object
   * @throws Exception on parsing or validation error
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) throws Exception {
    final HttpServletRequest servletRequest = extractNativeRequest(webRequest);
    if (Objects.isNull(servletRequest)) {
      return null;
    }

    final String bodyString = readRequestBody(servletRequest);
    if (Objects.isNull(bodyString)) {
      return null;
    }
    if (bodyString.trim().isEmpty()) {
      return null;
    }

    final Class<?> paramType = extractParameterType(parameter);
    if (String.class.isAssignableFrom(paramType)) {
      return bodyString;
    }

    final String contentType = servletRequest.getContentType();
    if (Objects.nonNull(contentType)) {
      if (!contentType.toLowerCase().contains("json")) {
        throwMediaTypeNotSupported(contentType);
      }
    }

    final JavaType javaType = resolveTargetJavaType(parameter, webRequest);
    final Object targetObject;
    try {
      targetObject = objectMapper.readValue(bodyString, javaType);
    } catch (final JsonProcessingException ex) {
      throwHttpMessageNotReadable(ex, servletRequest);
      return null;
    }

    validateIfAnnotated(parameter, targetObject);
    return targetObject;
  }

  /**
   * Resolves target JavaType for deserialization.
   *
   * @param parameter method parameter descriptor
   * @param webRequest native web request
   * @return Jackson JavaType
   */
  public JavaType resolveTargetJavaType(final Object parameter, final Object webRequest) {
    final Class<?> entityClass = resolveControllerEntityClass(webRequest);
    final Class<?> paramType = extractParameterType(parameter);
    final Type genericParamType = extractGenericParameterType(parameter);

    if (genericParamType instanceof ParameterizedType pt) {
      final Type[] typeArgs = pt.getActualTypeArguments();
      if (typeArgs.length > CommonConstant.ZERO) {
        final Type elemType = typeArgs[CommonConstant.ZERO];
        final Class<?> resolvedElemClass;
        if (elemType instanceof TypeVariable<?>) {
          resolvedElemClass = entityClass;
        } else if (elemType instanceof Class<?> clazz) {
          resolvedElemClass = clazz;
        } else {
          resolvedElemClass = entityClass;
        }
        if (Objects.nonNull(resolvedElemClass)) {
          if (List.class.isAssignableFrom(paramType)) {
            return objectMapper.getTypeFactory().constructCollectionType(List.class, resolvedElemClass);
          }
          if (Set.class.isAssignableFrom(paramType)) {
            return objectMapper.getTypeFactory().constructCollectionType(Set.class, resolvedElemClass);
          }
          if (Collection.class.isAssignableFrom(paramType)) {
            return objectMapper.getTypeFactory().constructCollectionType(Collection.class, resolvedElemClass);
          }
        }
      }
    }

    if (Objects.nonNull(entityClass)) {
      if (Objects.equals(paramType, Object.class)) {
        return objectMapper.getTypeFactory().constructType(entityClass);
      }
      if (genericParamType instanceof TypeVariable<?>) {
        return objectMapper.getTypeFactory().constructType(entityClass);
      }
    }
    return objectMapper.getTypeFactory().constructType(genericParamType);
  }

  /**
   * Discovers the managed entity class from the active controller proxy or handler method.
   *
   * @param webRequest current native web request
   * @return resolved entity class or null
   */
  public Class<?> resolveControllerEntityClass(final Object webRequest) {
    final Object handler = extractRequestAttribute(webRequest, BridgeConstant.ATTR_BEST_MATCHING_HANDLER);
    if (Objects.isNull(handler)) {
      return null;
    }
    try {
      final Method getBeanMethod = handler.getClass().getMethod("getBean");
      final Object bean = getBeanMethod.invoke(handler);
      if (Objects.nonNull(bean)) {
        if (Proxy.isProxyClass(bean.getClass())) {
          final Object ih = Proxy.getInvocationHandler(bean);
          if (ih instanceof ControllerProxyInvocationHandler<?> proxyHandler) {
            return proxyHandler.getEntityClass();
          }
        }
      }
      final Method getBeanTypeMethod = handler.getClass().getMethod("getBeanType");
      final Class<?> beanType = (Class<?>) getBeanTypeMethod.invoke(handler);
      for (final Type ifaceType : beanType.getGenericInterfaces()) {
        final Class<?> resolved = extractEntityClassFromInterfaceType(ifaceType);
        if (Objects.nonNull(resolved)) {
          return resolved;
        }
      }
    } catch (final Exception ignored) {
      // Ignored
    }
    return null;
  }

  /**
   * Extracts generic entity class from a parameterized AutoApiController interface type.
   *
   * @param ifaceType generic interface type
   * @return entity class or null
   */
  public Class<?> extractEntityClassFromInterfaceType(final Type ifaceType) {
    if (!(ifaceType instanceof ParameterizedType pt)) {
      return null;
    }
    if (!AutoApiController.class.isAssignableFrom((Class<?>) pt.getRawType())) {
      return null;
    }
    final Type[] args = pt.getActualTypeArguments();
    if (args.length <= CommonConstant.ZERO) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof Class<?> entityClazz) {
      return entityClazz;
    }
    return null;
  }

  /**
   * Reads request body stream safely into a UTF-8 string.
   *
   * @param servletRequest HTTP servlet request instance
   * @return request body string or null
   */
  public String readRequestBody(final HttpServletRequest servletRequest) {
    try {
      final InputStream inputStream = servletRequest.getInputStream();
      return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (final Exception ex) {
      log.debug("Failed to read HTTP request body: {}", ex.getMessage());
      return null;
    }
  }

  /**
   * Executes validation if parameter is marked with Valid or Validated.
   *
   * @param parameter target method parameter
   * @param targetObject deserialized object
   * @throws Exception if validation errors occur
   */
  public void validateIfAnnotated(final Object parameter, final Object targetObject) throws Exception {
    if (Objects.isNull(targetObject)) {
      return;
    }
    if (Objects.isNull(this.validator)) {
      return;
    }

    final boolean shouldValidate = isValidationRequested(parameter);
    if (!shouldValidate) {
      return;
    }

    String targetName = extractParameterName(parameter);
    if (Objects.isNull(targetName)) {
      targetName = ResolverConstant.DEFAULT_BINDING_TARGET_NAME;
    }
    if (targetName.isEmpty()) {
      targetName = ResolverConstant.DEFAULT_BINDING_TARGET_NAME;
    }

    final Class<?> bindingResultClass = Class.forName(BridgeConstant.CLASS_BEAN_PROPERTY_BINDING_RESULT);
    final Object bindingResult = bindingResultClass
        .getConstructor(Object.class, String.class)
        .newInstance(targetObject, targetName);
    final Method validateMethod = validator.getClass()
        .getMethod("validate", Object.class, Class.forName(BridgeConstant.CLASS_SPRING_ERRORS));
    validateMethod.invoke(validator, targetObject, bindingResult);

    final Method hasErrors = bindingResult.getClass().getMethod("hasErrors");
    if (Boolean.TRUE.equals(hasErrors.invoke(bindingResult))) {
      final Class<?> exClass = Class.forName(BridgeConstant.CLASS_METHOD_ARGUMENT_NOT_VALID_EX);
      final Class<?> methodParamClass = Class.forName(BridgeConstant.CLASS_METHOD_PARAMETER);
      final Class<?> bindingResultInterface = Class.forName(BridgeConstant.CLASS_BINDING_RESULT);
      throw (Exception) exClass
          .getConstructor(methodParamClass, bindingResultInterface)
          .newInstance(parameter, bindingResult);
    }
  }

  /**
   * Checks if parameter is annotated with Valid or Validated.
   *
   * @param parameter method parameter descriptor
   * @return true if validation annotation is present
   */
  public boolean isValidationRequested(final Object parameter) {
    for (final Annotation annotation : extractParameterAnnotations(parameter)) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, "Valid")) {
        return true;
      }
      if (Objects.equals(simpleName, "Validated")) {
        return true;
      }
    }
    return false;
  }

  /**
   * Reflectively throws HttpMediaTypeNotSupportedException.
   *
   * @param contentType rejected content type
   * @throws Exception constructed exception
   */
  public void throwMediaTypeNotSupported(final String contentType) throws Exception {
    try {
      final Class<?> exClass = Class.forName(BridgeConstant.CLASS_MEDIA_TYPE_NOT_SUPPORTED_EX);
      final Class<?> mediaTypeClass = Class.forName(BridgeConstant.CLASS_MEDIA_TYPE);
      final Method parse = mediaTypeClass.getMethod("parseMediaType", String.class);
      final Object parsed = parse.invoke(null, contentType);
      final Object json = parse.invoke(null, StandardMediaType.APPLICATION_JSON_VALUE);
      throw (Exception) exClass.getConstructor(mediaTypeClass, List.class).newInstance(parsed, List.of(json));
    } catch (final ClassNotFoundException notFound) {
      throw new IllegalArgumentException("Unsupported media type: " + contentType);
    }
  }

  /**
   * Reflectively throws HttpMessageNotReadableException.
   *
   * @param ex JSON processing exception
   * @param servletRequest servlet request
   * @throws Exception constructed exception
   */
  public void throwHttpMessageNotReadable(final JsonProcessingException ex, final HttpServletRequest servletRequest) throws Exception {
    try {
      final Class<?> exClass = Class.forName(BridgeConstant.CLASS_MESSAGE_NOT_READABLE_EX);
      final Class<?> reqClass = Class.forName(BridgeConstant.CLASS_HTTP_INPUT_MESSAGE);
      final Class<?> servletReqClass = Class.forName(BridgeConstant.CLASS_SERVLET_SERVER_HTTP_REQUEST);
      final Object reqObj = servletReqClass.getConstructor(HttpServletRequest.class).newInstance(servletRequest);
      throw (Exception) exClass.getConstructor(String.class, Throwable.class, reqClass).newInstance(ex.getMessage(), ex, reqObj);
    } catch (final ClassNotFoundException notFound) {
      throw new IllegalArgumentException(ex.getMessage(), ex);
    }
  }

  /**
   * Reflectively extracts native HttpServletRequest from NativeWebRequest.
   *
   * @param webRequest native request
   * @return HttpServletRequest or null
   */
  public HttpServletRequest extractNativeRequest(final Object webRequest) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getNativeRequest", Class.class);
      return (HttpServletRequest) method.invoke(webRequest, HttpServletRequest.class);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Reflectively extracts request attribute.
   *
   * @param webRequest native request
   * @param name attribute name
   * @return attribute value
   */
  public Object extractRequestAttribute(final Object webRequest, final String name) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getAttribute", String.class, int.class);
      return method.invoke(webRequest, name, 0);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Reflectively extracts parameter annotations.
   *
   * @param parameter parameter metadata
   * @return array of annotations
   */
  public Annotation[] extractParameterAnnotations(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return new Annotation[0];
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterAnnotations");
      return (Annotation[]) method.invoke(parameter);
    } catch (final Exception ex) {
      return new Annotation[0];
    }
  }

  /**
   * Reflectively extracts parameter type class.
   *
   * @param parameter parameter metadata
   * @return parameter type
   */
  public Class<?> extractParameterType(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return Object.class;
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterType");
      return (Class<?>) method.invoke(parameter);
    } catch (final Exception ex) {
      return Object.class;
    }
  }

  /**
   * Reflectively extracts generic parameter type.
   *
   * @param parameter parameter metadata
   * @return generic type
   */
  public Type extractGenericParameterType(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return Object.class;
    }
    try {
      final Method method = parameter.getClass().getMethod("getGenericParameterType");
      return (Type) method.invoke(parameter);
    } catch (final Exception ex) {
      return Object.class;
    }
  }

  /**
   * Reflectively extracts parameter name.
   *
   * @param parameter parameter metadata
   * @return parameter name string
   */
  public String extractParameterName(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return ResolverConstant.EMPTY_STRING;
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterName");
      final Object name = method.invoke(parameter);
      if (Objects.nonNull(name)) {
        return name.toString();
      }
    } catch (final Exception ex) {
      // Ignored
    }
    return ResolverConstant.EMPTY_STRING;
  }
}
