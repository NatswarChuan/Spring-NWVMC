package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.SecurityConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import io.github.natswarchuan.module.security.helper.DynamicDatabaseRbacProviderHelper;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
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
      if (BeanDefinitionReflectionBridge.hasUserDefinedSecurityFilterChain(
          applicationContext, chainInterface, false)) {
        log.info(CommonConstant.LOG_USER_CHAIN_BACKOFF);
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
      log.warn(CommonConstant.STR_SECURITY_FILTER_CHAIN_PROXY_WIRING_F, ex.getMessage(), ex);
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

  /** Delegates embedded servlet container filter wiring to {@link SecurityContainerWiringBridge}. */
  public static void wireServletContainerSecurityFilterDelegate(
      final Object applicationContext, final Object newFilterChainProxy, final Object customChain) {
    SecurityContainerWiringBridge.wireServletContainerSecurityFilterDelegate(
        applicationContext, newFilterChainProxy, customChain);
  }

  /** Builds a fallback stateless SecurityFilterChain when the host bean is unavailable. */
  public static Object buildFallbackSecurityFilterChain(final Object applicationContext) {
    final RuntimeContext ctx =
        SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext);
    final SecurityConfig securityConfig = new SecurityConfig(ctx);
    final ObjectMapper mapper =
        PureJavaWebMvcBootstrapBridge.resolveObjectMapper(applicationContext);
    final MessageHelper messageHelper =
        SpringRuntimeBridge.getBean(applicationContext, MessageHelper.class);
    final JwtAuthenticationFilter jwtFilter = resolveJwtAuthenticationFilter(applicationContext);
    return securityConfig.securityFilterChain(
        jwtFilter,
        new CustomAuthenticationEntryPoint(mapper, messageHelper),
        new CustomAccessDeniedHandler(mapper, messageHelper));
  }

  /**
   * Resolves container-managed {@link JwtAuthenticationFilter} or builds an instance wired with
   * live database RBAC and customizer registries.
   *
   * @param applicationContext host ApplicationContext
   * @return configured {@link JwtAuthenticationFilter}
   */
  public static JwtAuthenticationFilter resolveJwtAuthenticationFilter(
      final Object applicationContext) {
    final JwtAuthenticationFilter existing =
        SpringRuntimeBridge.getBean(applicationContext, JwtAuthenticationFilter.class);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    final JwtTokenProviderHelper jwtTokenProviderHelper =
        resolveJwtTokenProviderHelper(applicationContext);
    final DynamicDatabaseRbacProviderHelper rbacProvider =
        SpringRuntimeBridge.getBean(applicationContext, DynamicDatabaseRbacProviderHelper.class);
    final SpringEcosystemCustomizerRegistryHelper customizerRegistry =
        SpringRuntimeBridge.getBean(
            applicationContext, SpringEcosystemCustomizerRegistryHelper.class);
    return new JwtAuthenticationFilter(jwtTokenProviderHelper, rbacProvider, customizerRegistry);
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
      log.debug(CommonConstant.STR_SECURITY_FILTER_CHAIN_REGISTRATION_W, ex.getMessage(), ex);
    }
  }

  /**
   * Non-destructively prepends {@code customChain} to any existing {@code SecurityFilterChain}
   * registrations on a FilterChainProxy instance while preserving host custom chains.
   *
   * @param candidate FilterChainProxy or proxy wrapper
   * @param customChain framework stateless SecurityFilterChain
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
      final List<Object> mergedChains = mergeSecurityFilterChains(rawTarget, chainsField, customChain);
      chainsField.set(rawTarget, mergedChains);
      if (!Objects.equals(candidate, rawTarget)) {
        chainsField.set(candidate, mergedChains);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_UPDATE_FILTER_CHAIN_PROXY, ex.getMessage(), ex);
    }
  }

  /**
   * Builds an immutable combined chain list with {@code customChain} prioritized first while
   * retaining distinct existing host {@code SecurityFilterChain} instances.
   *
   * @param rawTarget unwrapped FilterChainProxy target
   * @param chainsField reflected {@code filterChains} field descriptor
   * @param customChain framework stateless SecurityFilterChain
   * @return immutable list containing framework chain and retained host chains
   * @throws IllegalAccessException if reflective read fails
   */
  public static List<Object> mergeSecurityFilterChains(
      final Object rawTarget, final Field chainsField, final Object customChain)
      throws IllegalAccessException {
    final List<Object> merged = new ArrayList<>();
    merged.add(customChain);
    final Object existingValue = chainsField.get(rawTarget);
    if (existingValue instanceof List<?> existingList) {
      for (final Object chain : existingList) {
        appendRetainedChainIfEligible(merged, chain, customChain);
      }
    }
    return Collections.unmodifiableList(merged);
  }

  /**
   * Appends a host {@code SecurityFilterChain} entry when non-null and distinct from
   * {@code customChain}.
   *
   * @param merged destination mutable list
   * @param chain candidate existing chain instance
   * @param customChain framework stateless chain instance
   */
  public static void appendRetainedChainIfEligible(
      final List<Object> merged, final Object chain, final Object customChain) {
    if (Objects.isNull(chain)) {
      return;
    }
    if (Objects.equals(chain, customChain)) {
      return;
    }
    merged.add(chain);
  }

  /** Delegates MockMvc filter decorator wiring to {@link SecurityContainerWiringBridge}. */
  public static void wireMockMvcEmbeddedFilterChainProxy(
      final Object applicationContext, final Object newFilterChainProxy, final Object customChain) {
    SecurityContainerWiringBridge.wireMockMvcEmbeddedFilterChainProxy(
        applicationContext, newFilterChainProxy, customChain);
  }

  /** Delegates AOP proxy unwrapping to {@link SecurityContainerWiringBridge}. */
  public static Object unwrapAopProxyTarget(final Object candidate) {
    return SecurityContainerWiringBridge.unwrapAopProxyTarget(candidate);
  }

  /** Delegates reflective field value lookup to {@link SecurityContainerWiringBridge}. */
  public static Object extractFieldValue(final Object source, final String fieldName) {
    return SecurityContainerWiringBridge.extractFieldValue(source, fieldName);
  }
}
