package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.customsql.provider.CustomSqlProvider;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility resolving and invoking {@code @CustomQuery} SQL provider beans and named
 * {@code providerMethod()} factories.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class CustomSqlProviderInvokerUtil {

  private CustomSqlProviderInvokerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Invokes {@code providerMethod()} when declared or {@link CustomSqlProvider#generateSql}. */
  public static String resolveDynamicProviderSql(
      final RuntimeContext context,
      final CustomQuery customQuery,
      final String queryName,
      final Map<String, Object> paramMap) {
    final Class<?> providerClass = customQuery.sqlProvider();
    if (Objects.equals(providerClass, Void.class)) {
      return null;
    }
    if (!customQuery.providerMethod().isBlank()) {
      final String invoked =
          invokeNamedProviderMethod(context, providerClass, customQuery.providerMethod(), paramMap);
      if (Objects.nonNull(invoked)) {
        return invoked;
      }
    }
    final CustomSqlProvider provider = resolveSqlProvider(context, providerClass);
    if (Objects.isNull(provider)) {
      return null;
    }
    return provider.generateSql(queryName, paramMap);
  }

  /** Invokes a declared {@code providerMethod} accepting {@code (Map)} or zero arguments. */
  public static String invokeNamedProviderMethod(
      final RuntimeContext context,
      final Class<?> providerClass,
      final String methodName,
      final Map<String, Object> paramMap) {
    try {
      final Object target = instantiateOrResolveProvider(context, providerClass);
      if (Objects.isNull(target)) {
        return null;
      }
      final Method withMap =
          ReflectionMetadataCacheUtil.resolveMethod(providerClass, methodName, Map.class);
      if (Objects.nonNull(withMap)) {
        return Objects.toString(withMap.invoke(target, paramMap), null);
      }
      final Method noArg = ReflectionMetadataCacheUtil.resolveMethod(providerClass, methodName);
      if (Objects.nonNull(noArg)) {
        return Objects.toString(noArg.invoke(target), null);
      }
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_UNABLE_TO_INSTANTIATE_CUSTOM_SQL_PRO, ex.getMessage(), ex);
    }
    return null;
  }

  /** Resolves provider bean from {@link RuntimeContext} or instantiates via default constructor. */
  public static Object instantiateOrResolveProvider(
      final RuntimeContext context, final Class<?> providerClass) {
    if (Objects.nonNull(context)) {
      try {
        final Object bean = context.getBean(providerClass);
        if (Objects.nonNull(bean)) {
          return bean;
        }
      } catch (final Exception ex) {
        log.warn(CommonConstant.STR_CUSTOM_SQL_PROVIDER_BEAN_NOT_FOUND_I, ex.getMessage(), ex);
      }
    }
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(providerClass);
      if (Objects.isNull(ctor)) {
        return null;
      }
      return ctor.newInstance();
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Resolves an instance of {@link CustomSqlProvider} from runtime context or cached ctor. */
  public static CustomSqlProvider resolveSqlProvider(
      final RuntimeContext context, final Class<?> providerClass) {
    if (!CustomSqlProvider.class.isAssignableFrom(providerClass)) {
      return null;
    }
    final Object candidate = instantiateOrResolveProvider(context, providerClass);
    if (candidate instanceof CustomSqlProvider sqlProvider) {
      return sqlProvider;
    }
    return null;
  }
}
