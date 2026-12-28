package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.ReflectionTypeResolutionDto;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java reflection utility resolving target {@link JavaType}s, controller entity classes,
 * and Bean Validation execution for {@code AutoBodyMethodArgumentResolver}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class AutoBodyTypeAndValidationUtil {

  private AutoBodyTypeAndValidationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the Jackson {@link JavaType} corresponding to a controller method parameter.
   *
   * @param objectMapper host Jackson ObjectMapper
   * @param parameter method parameter descriptor
   * @param webRequest native web request
   * @return resolved Jackson JavaType
   */
  public static JavaType resolveTargetJavaType(
      final ObjectMapper objectMapper, final Object parameter, final Object webRequest) {
    final Class<?> dtoOverride =
        AutoBodyDtoOverrideUtil.resolveConfiguredDtoOverride(parameter, webRequest);
    final Class<?> entityClass = resolveControllerEntityClass(webRequest);
    Class<?> effectiveTarget = entityClass;
    if (Objects.nonNull(dtoOverride)) {
      effectiveTarget = dtoOverride;
    }
    final Class<?> paramType = Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterType(parameter), Object.class);
    final Type genericParamType = Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveGenericParameterType(parameter), Object.class);

    final ReflectionTypeResolutionDto typeReq =
        ReflectionTypeResolutionDto.builder()
            .objectMapper(objectMapper)
            .entityClass(effectiveTarget)
            .paramType(paramType)
            .genericParamType(genericParamType)
            .build();
    final JavaType parameterized = resolveParameterizedJavaType(typeReq);
    if (Objects.nonNull(parameterized)) {
      return parameterized;
    }
    final JavaType entityBound = resolveEntityBoundJavaType(typeReq);
    if (Objects.nonNull(entityBound)) {
      return entityBound;
    }
    return objectMapper.getTypeFactory().constructType(genericParamType);
  }

  /**
   * Resolves parameterized collection {@link JavaType} if {@code genericParamType} is parameterized.
   *
   * @param req reflective type resolution request
   * @return constructed collection JavaType or {@code null}
   */
  public static JavaType resolveParameterizedJavaType(final ReflectionTypeResolutionDto req) {
    if (!(req.getGenericParamType() instanceof ParameterizedType pt)) {
      return null;
    }
    final Type[] typeArgs = pt.getActualTypeArguments();
    if (typeArgs.length <= CommonConstant.ZERO) {
      return null;
    }
    final Class<?> resolvedElemClass =
        resolveElementClass(typeArgs[CommonConstant.ZERO], req.getEntityClass());
    if (Objects.isNull(resolvedElemClass)) {
      return null;
    }
    return constructCollectionJavaType(
        req.getObjectMapper(), req.getParamType(), resolvedElemClass);
  }

  /**
   * Resolves concrete element class from a type argument or entity fallback.
   *
   * @param elemType generic type argument
   * @param entityClass resolved entity class fallback
   * @return element class or {@code null}
   */
  public static Class<?> resolveElementClass(final Type elemType, final Class<?> entityClass) {
    if (elemType instanceof Class<?> clazz) {
      return clazz;
    }
    return entityClass;
  }

  /**
   * Constructs typed collection {@link JavaType} for List, Set, or Collection parameters.
   *
   * @param objectMapper host ObjectMapper
   * @param paramType raw collection interface
   * @param resolvedElemClass concrete element class
   * @return constructed collection JavaType or {@code null}
   */
  public static JavaType constructCollectionJavaType(
      final ObjectMapper objectMapper,
      final Class<?> paramType,
      final Class<?> resolvedElemClass) {
    if (List.class.isAssignableFrom(paramType)) {
      return objectMapper.getTypeFactory().constructCollectionType(List.class, resolvedElemClass);
    }
    if (Set.class.isAssignableFrom(paramType)) {
      return objectMapper.getTypeFactory().constructCollectionType(Set.class, resolvedElemClass);
    }
    if (Collection.class.isAssignableFrom(paramType)) {
      return objectMapper.getTypeFactory()
          .constructCollectionType(Collection.class, resolvedElemClass);
    }
    return null;
  }

  /**
   * Resolves entity-bound {@link JavaType} when controller parameter uses erased Object or TypeVariable.
   *
   * @param req reflective type resolution request
   * @return constructed entity JavaType or {@code null}
   */
  public static JavaType resolveEntityBoundJavaType(final ReflectionTypeResolutionDto req) {
    if (Objects.isNull(req.getEntityClass())) {
      return null;
    }
    if (Objects.equals(req.getParamType(), Object.class)) {
      return req.getObjectMapper().getTypeFactory().constructType(req.getEntityClass());
    }
    if (req.getGenericParamType() instanceof TypeVariable<?>) {
      return req.getObjectMapper().getTypeFactory().constructType(req.getEntityClass());
    }
    return null;
  }

  /**
   * Discovers the managed entity class from the active controller proxy or handler method.
   *
   * @param webRequest current native web request
   * @return resolved entity class or {@code null}
   */
  public static Class<?> resolveControllerEntityClass(final Object webRequest) {
    final Object handler = WebRequestReflectionUtil.resolveScopedRequestAttribute(
        webRequest, BridgeConstant.ATTR_BEST_MATCHING_HANDLER);
    if (Objects.isNull(handler)) {
      return null;
    }
    try {
      final Method getBeanMethod =
          ReflectionMetadataCacheUtil.resolveMethod(handler.getClass(), CommonConstant.STR_GET_BEAN);
      final Class<?> proxyEntity = resolveEntityFromProxyBean(getBeanMethod, handler);
      if (Objects.nonNull(proxyEntity)) {
        return proxyEntity;
      }
      final Method getBeanTypeMethod = ReflectionMetadataCacheUtil.resolveMethod(
          handler.getClass(), CommonConstant.STR_GET_BEAN_TYPE);
      if (Objects.isNull(getBeanTypeMethod)) {
        return null;
      }
      final Class<?> beanType = (Class<?>) getBeanTypeMethod.invoke(handler);
      return resolveEntityFromGenericInterfaces(beanType);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Resolves entity class if the handler bean is a {@link ControllerProxyInvocationHandler} proxy.
   *
   * @param getBeanMethod cached {@code getBean} method
   * @param handler handler method object
   * @return entity class or {@code null}
   * @throws Exception when invocation fails
   */
  public static Class<?> resolveEntityFromProxyBean(
      final Method getBeanMethod, final Object handler) throws Exception {
    if (Objects.isNull(getBeanMethod)) {
      return null;
    }
    final Object bean = getBeanMethod.invoke(handler);
    if (Objects.isNull(bean)) {
      return null;
    }
    if (!Proxy.isProxyClass(bean.getClass())) {
      return null;
    }
    final Object invocationHandler = Proxy.getInvocationHandler(bean);
    if (invocationHandler instanceof ControllerProxyInvocationHandler<?> proxyHandler) {
      return proxyHandler.getEntityClass();
    }
    return null;
  }

  /**
   * Scans implemented interfaces of a handler bean type for parameterized AutoApiController.
   *
   * @param beanType controller bean class
   * @return extracted entity class or {@code null}
   */
  public static Class<?> resolveEntityFromGenericInterfaces(final Class<?> beanType) {
    if (Objects.isNull(beanType)) {
      return null;
    }
    for (final Type ifaceType : beanType.getGenericInterfaces()) {
      final Class<?> resolved = extractEntityClassFromInterfaceType(ifaceType);
      if (Objects.nonNull(resolved)) {
        return resolved;
      }
    }
    return null;
  }

  /**
   * Extracts generic entity class from a parameterized AutoApiController interface type.
   *
   * @param ifaceType generic interface type
   * @return entity class or {@code null}
   */
  public static Class<?> extractEntityClassFromInterfaceType(final Type ifaceType) {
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
}
