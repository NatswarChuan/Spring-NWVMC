package io.github.natswarchuan.config.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.resolver.HeaderLocaleResolver;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Proxy;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility adapting {@link HeaderLocaleResolver} into a dynamic Spring
 * {@code LocaleResolver} proxy without compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class HeaderLocaleProxyUtil {

  private HeaderLocaleProxyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Creates a dynamic proxy adapting {@code resolver} into Spring's {@code LocaleResolver}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T createProxy(final HeaderLocaleResolver resolver) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_CREATE_LOCALE_PROXY);
    try {
      final Class<?> targetInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_LOCALE_RESOLVER);
      if (Objects.isNull(targetInterface)) {
        return null;
      }
      return (T)
          Proxy.newProxyInstance(
              targetInterface.getClassLoader(),
              new Class<?>[] {targetInterface},
              (proxy, method, args) -> dispatchProxyMethod(resolver, proxy, method, args));
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_CREATE_SPRING_LOCALE_RESOL, ex.getMessage(), ex);
      return null;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_CREATE_LOCALE_PROXY);
    }
  }

  /** Dispatches dynamic proxy method calls onto {@link HeaderLocaleResolver}. */
  public static Object dispatchProxyMethod(
      final HeaderLocaleResolver resolver,
      final Object proxy,
      final java.lang.reflect.Method method,
      final Object[] args)
      throws Exception {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, HeaderLocaleResolver.class.getSimpleName(), methodName);
    }
    if (CommonConstant.STR_RESOLVE_LOCALE.equals(methodName)) {
      if (Objects.isNull(args)) {
        return resolver.resolveLocale(null);
      }
      if (args.length < CommonConstant.ONE) {
        return resolver.resolveLocale(null);
      }
      return resolver.resolveLocale((HttpServletRequest) args[CommonConstant.ZERO]);
    }
    if (CommonConstant.STR_SET_LOCALE.equals(methodName)) {
      if (Objects.isNull(args)) {
        return null;
      }
      if (args.length < CommonConstant.THREE) {
        return null;
      }
      resolver.setLocale(
          (HttpServletRequest) args[CommonConstant.ZERO],
          (HttpServletResponse) args[CommonConstant.ONE],
          (Locale) args[CommonConstant.TWO]);
      return null;
    }
    return method.invoke(resolver, args);
  }
}
