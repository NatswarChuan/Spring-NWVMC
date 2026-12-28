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
      final io.github.natswarchuan.core.customsql.dto.CustomSqlExecutionContextDto ctx) {
    final CustomQuery customQuery = ctx.getCustomQuery();
    final Class<?> providerClass = customQuery.sqlProvider();
    if (Objects.equals(providerClass, Void.class)) {
      return null;
    }
    final String invoked = tryInvokeConfiguredProviderMethod(ctx.getContext(), customQuery, ctx.getParamMap());
    if (Objects.nonNull(invoked)) {
      return invoked;
    }
    final CustomSqlProvider provider = resolveSqlProvider(ctx.getContext(), providerClass);
    if (Objects.isNull(provider)) {
      return null;
    }
    return provider.generateSql(ctx.getMethodName(), ctx.getParamMap());
  }

  /** Invokes {@code customQuery.providerMethod()} only when non-blank. */
  public static String tryInvokeConfiguredProviderMethod(
      final RuntimeContext context,
      final CustomQuery customQuery,
      final Map<String, Object> paramMap) {
    if (customQuery.providerMethod().isBlank()) {
      return null;
    }
    return invokeNamedProviderMethod(
        io.github.natswarchuan.core.customsql.dto.CustomSqlExecutionContextDto.builder()
            .context(context).providerClass(customQuery.sqlProvider())
            .methodName(customQuery.providerMethod()).paramMap(paramMap).build());
  }

  /** Invokes a declared {@code providerMethod} accepting {@code (Map)} or zero arguments. */
  public static String invokeNamedProviderMethod(
      final io.github.natswarchuan.core.customsql.dto.CustomSqlExecutionContextDto ctx) {
    try {
      final Object target = instantiateOrResolveProvider(ctx.getContext(), ctx.getProviderClass());
      if (Objects.isNull(target)) {
        return null;
      }
      final Method withMap =
          ReflectionMetadataCacheUtil.resolveMethod(ctx.getProviderClass(), ctx.getMethodName(), Map.class);
      if (Objects.nonNull(withMap)) {
        return Objects.toString(withMap.invoke(target, ctx.getParamMap()), null);
      }
      final Method noArg = ReflectionMetadataCacheUtil.resolveMethod(ctx.getProviderClass(), ctx.getMethodName());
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
    final Object bean = lookupProviderBeanOrNull(context, providerClass);
    if (Objects.nonNull(bean)) {
      return bean;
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

  /** Attempts to resolve {@code providerClass} from {@link RuntimeContext}, returning null on miss. */
  public static Object lookupProviderBeanOrNull(
      final RuntimeContext context, final Class<?> providerClass) {
    if (Objects.isNull(context)) {
      return null;
    }
    try {
      return context.getBean(providerClass);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_CUSTOM_SQL_PROVIDER_BEAN_NOT_FOUND_I, ex.getMessage(), ex);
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
