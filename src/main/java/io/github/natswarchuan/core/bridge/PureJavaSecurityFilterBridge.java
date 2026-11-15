package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.SecurityConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge wiring stateless security filter chains into host servlet containers
 * and test filter decorators without compile-time Spring Security imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaSecurityFilterBridge {

  private PureJavaSecurityFilterBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Replaces the default host SecurityFilterChain inside FilterChainProxy with the stateless
   * framework SecurityFilterChain.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void wireSecurityFilterChainProxy(final Object applicationContext) {
    try {
      final Class<?> filterChainProxyClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_FILTER_CHAIN_PROXY);
      final Class<?> chainInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_FILTER_CHAIN);
      if (Objects.isNull(filterChainProxyClass)) {
        return;
      }
      if (Objects.isNull(chainInterface)) {
        return;
      }
      final Object customChain = resolveOrBuildCustomChain(applicationContext, chainInterface);
      if (!chainInterface.isInstance(customChain)) {
        log.warn(CommonConstant.STR_SECURITY_FILTER_CHAIN_PROXY_WIRING_S);
        return;
      }
      final Constructor<?> proxyCtor =
          ReflectionMetadataCacheUtil.resolveConstructor(filterChainProxyClass, chainInterface);
      final Object newFilterChainProxy = proxyCtor.newInstance(customChain);
      final Object existingProxy = SpringRuntimeBridge.getBean(
          applicationContext, BridgeConstant.BEAN_SPRING_SECURITY_FILTER_CHAIN);
      if (Objects.nonNull(existingProxy)) {
        updateFilterChainProxyChains(existingProxy, customChain);
      }
      wireSecurityRegistrationBeanDelegate(applicationContext, newFilterChainProxy);
      wireServletContainerSecurityFilterDelegate(
          applicationContext, newFilterChainProxy, customChain);
      wireMockMvcEmbeddedFilterChainProxy(applicationContext, newFilterChainProxy, customChain);
      log.info(
          CommonConstant.STR_STATELESS_SECURITY_FILTER_CHAIN_WIRE,
          customChain.getClass().getSimpleName(),
          Objects.nonNull(existingProxy));
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_SECURITY_FILTER_CHAIN_PROXY_WIRING_F, ex.getMessage());
    }
  }

  /**
   * Resolves the registered SecurityFilterChain bean or constructs a stateless fallback.
   *
   * @param applicationContext host ApplicationContext
   * @param chainInterface host SecurityFilterChain interface
   * @return resolved or fallback SecurityFilterChain instance
   */
  public static Object resolveOrBuildCustomChain(
      final Object applicationContext, final Class<?> chainInterface) {
    final Object customChain =
        SpringRuntimeBridge.getBean(applicationContext, BridgeConstant.BEAN_SECURITY_FILTER_CHAIN);
    if (chainInterface.isInstance(customChain)) {
      return customChain;
    }
    return buildFallbackSecurityFilterChain(applicationContext);
  }

  /**
   * Delegates embedded servlet container filter wiring to {@link SecurityContainerWiringBridge}.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void wireServletContainerSecurityFilterDelegate(
      final Object applicationContext,
      final Object newFilterChainProxy,
      final Object customChain) {
    SecurityContainerWiringBridge.wireServletContainerSecurityFilterDelegate(
        applicationContext, newFilterChainProxy, customChain);
  }

  /**
   * Builds a fallback stateless SecurityFilterChain using SecurityConfig if the bean was not yet
   * resolved.
   *
   * @param applicationContext host ApplicationContext
   * @return constructed SecurityFilterChain or {@code null}
   */
  public static Object buildFallbackSecurityFilterChain(final Object applicationContext) {
    final RuntimeContext ctx =
        SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext);
    final SecurityConfig securityConfig = new SecurityConfig(ctx);
    final ObjectMapper mapper =
        PureJavaWebMvcBootstrapBridge.resolveObjectMapper(applicationContext);
    final MessageHelper messageHelper =
        SpringRuntimeBridge.getBean(applicationContext, MessageHelper.class);
    final JwtTokenProviderHelper jwtTokenProviderHelper =
        resolveJwtTokenProviderHelper(applicationContext);
    return securityConfig.securityFilterChain(
        new JwtAuthenticationFilter(jwtTokenProviderHelper),
        new CustomAuthenticationEntryPoint(mapper, messageHelper),
        new CustomAccessDeniedHandler(mapper, messageHelper));
  }

  /**
   * Resolves the container-managed {@link JwtTokenProviderHelper} bean or constructs an instance
   * bound to registered framework properties.
   *
   * @param applicationContext host ApplicationContext
   * @return configured {@link JwtTokenProviderHelper} instance
   */
  public static JwtTokenProviderHelper resolveJwtTokenProviderHelper(
      final Object applicationContext) {
    final JwtTokenProviderHelper existingBean =
        SpringRuntimeBridge.getBean(applicationContext, JwtTokenProviderHelper.class);
    if (Objects.nonNull(existingBean)) {
      return existingBean;
    }
    final ControllerToApiProperties properties =
        SpringRuntimeBridge.getBean(applicationContext, ControllerToApiProperties.class);
    return new JwtTokenProviderHelper(properties);
  }

  /**
   * Injects the stateless FilterChainProxy directly into the host securityFilterChainRegistration
   * bean.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   */
  public static void wireSecurityRegistrationBeanDelegate(
      final Object applicationContext, final Object newFilterChainProxy) {
    try {
      final Object regBean = SpringRuntimeBridge.getBean(
          applicationContext, BridgeConstant.BEAN_SECURITY_FILTER_CHAIN_REGISTRATION);
      if (Objects.isNull(regBean)) {
        return;
      }
      final Method getFilter = ReflectionMetadataCacheUtil.resolveMethod(
          regBean.getClass(), CommonConstant.STR_GET_FILTER);
      if (Objects.isNull(getFilter)) {
        return;
      }
      final Object delegatingFilter = getFilter.invoke(regBean);
      if (Objects.isNull(delegatingFilter)) {
        return;
      }
      final Field delegateField = ReflectionMetadataCacheUtil.resolveFieldByName(
          delegatingFilter.getClass(), CommonConstant.STR_DELEGATE);
      if (Objects.nonNull(delegateField)) {
        delegateField.set(delegatingFilter, newFilterChainProxy);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_SECURITY_FILTER_CHAIN_REGISTRATION_W, ex.getMessage());
    }
  }

  /**
   * Updates the filterChains field on a FilterChainProxy instance and its unwrapped AOP target.
   *
   * @param candidate FilterChainProxy or proxy wrapper
   * @param customChain stateless SecurityFilterChain
   */
  public static void updateFilterChainProxyChains(
      final Object candidate, final Object customChain) {
    if (Objects.isNull(candidate)) {
      return;
    }
    try {
      final Object rawTarget = unwrapAopProxyTarget(candidate);
      final Field chainsField = ReflectionMetadataCacheUtil.resolveFieldByName(
          rawTarget.getClass(), CommonConstant.STR_FILTER_CHAINS);
      if (Objects.isNull(chainsField)) {
        return;
      }
      chainsField.set(rawTarget, List.of(customChain));
      if (!Objects.equals(candidate, rawTarget)) {
        chainsField.set(candidate, List.of(customChain));
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_UPDATE_FILTER_CHAIN_PROXY, ex.getMessage());
    }
  }

  /**
   * Delegates MockMvc filter decorator wiring to {@link SecurityContainerWiringBridge}.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void wireMockMvcEmbeddedFilterChainProxy(
      final Object applicationContext,
      final Object newFilterChainProxy,
      final Object customChain) {
    SecurityContainerWiringBridge.wireMockMvcEmbeddedFilterChainProxy(
        applicationContext, newFilterChainProxy, customChain);
  }

  /**
   * Delegates AOP proxy unwrapping to {@link SecurityContainerWiringBridge}.
   *
   * @param candidate bean instance potentially wrapped by CGLIB or JDK dynamic proxy
   * @return underlying target object or the candidate itself
   */
  public static Object unwrapAopProxyTarget(final Object candidate) {
    return SecurityContainerWiringBridge.unwrapAopProxyTarget(candidate);
  }

  /**
   * Delegates reflective hierarchy field value extraction to {@link SecurityContainerWiringBridge}.
   *
   * @param source target object instance
   * @param fieldName field name to read
   * @return field value or {@code null}
   */
  public static Object extractFieldValue(final Object source, final String fieldName) {
    return SecurityContainerWiringBridge.extractFieldValue(source, fieldName);
  }
}
