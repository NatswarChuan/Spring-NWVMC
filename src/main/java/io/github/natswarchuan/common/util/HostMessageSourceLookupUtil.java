package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.dto.RuntimeDispatchContextDto;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Stateless utility performing reflective lookups against an optional host {@code MessageSource}
 * without introducing compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
public final class HostMessageSourceLookupUtil {

  private HostMessageSourceLookupUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the host {@code MessageSource} bean from {@link RuntimeContext} when available.
   *
   * @param runtimeContext framework runtime context adapter
   * @return resolved host {@code MessageSource} or {@code null}
   */
  public static Object findHostMessageSourceBean(final RuntimeContext runtimeContext) {
    if (Objects.isNull(runtimeContext)) {
      return null;
    }
    final Class<?> msgSourceClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MESSAGE_SOURCE);
    if (Objects.isNull(msgSourceClass)) {
      return null;
    }
    try {
      return runtimeContext.getBean(msgSourceClass);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_HOST_MESSAGE_SOURCE_RESOLUTION_FAILE, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Invokes {@code MessageSource#getMessage(String, Object[], String, Locale)} once so Spring's
   * internal {@code MessageFormat} handles escaping without double-formatting.
   *
   * @param ctx reflective dispatch context holding target source, bundle key, args, and locale
   * @return resolved string or {@code null} when missing
   */
  public static String invokeGetMessage(final RuntimeDispatchContextDto ctx) {
    final Object messageSource = ctx.getTarget();
    final String code = ctx.getMessageCode();
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              messageSource.getClass(),
              CommonConstant.STR_GET_MESSAGE,
              String.class,
              Object[].class,
              String.class,
              Locale.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object[] invokeArgs = resolveInvokeArgs(ctx.getMessageArgs());
      final Object result = method.invoke(messageSource, code, invokeArgs, code, ctx.getLocale());
      if (Objects.isNull(result)) {
        return null;
      }
      final String resolved = result.toString();
      if (resolved.equals(code)) {
        return null;
      }
      return resolved;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_HOST_MESSAGE_SOURCE_RESOLUTION_FAILE, ex.getMessage(), ex);
      return null;
    }
  }

  /** Returns {@code args} when non-empty, otherwise {@code null} for zero-arg lookups. */
  public static Object[] resolveInvokeArgs(final String[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length > CommonConstant.ZERO) {
      return args;
    }
    return null;
  }

  /** Builds a bounded cache key combining language tag and message code. */
  public static String buildCacheKey(final Locale locale, final String code) {
    return locale.toLanguageTag() + I18nContextConstant.PIPE_DELIMITER + code;
  }
}
