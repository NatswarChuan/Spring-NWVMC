package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless utility masking restricted {@code @FieldSecurity} keys inside raw native SQL
 * {@link Map} result rows returned by {@code @CustomQuery}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-22
 */
public final class CustomSqlMapMaskingUtil {

  private CustomSqlMapMaskingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the domain entity class tied to a {@code @CustomQuery} method's controller by
   * inspecting parameterized super-interfaces (for example {@code AutoApiController<Product>}).
   *
   * @param method invoked {@code @CustomQuery} method
   * @return resolved entity class declared on the owning controller interface, or {@code null}
   */
  public static Class<?> resolveOwningEntityClass(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    final Class<?> declaringClass = method.getDeclaringClass();
    final AutoRestController ann = declaringClass.getAnnotation(AutoRestController.class);
    if (Objects.isNull(ann)) {
      return null;
    }
    for (final Type genericInterface : declaringClass.getGenericInterfaces()) {
      if (!(genericInterface instanceof ParameterizedType parameterizedType)) {
        continue;
      }
      final Type[] typeArguments = parameterizedType.getActualTypeArguments();
      if (typeArguments.length == CommonConstant.ZERO) {
        continue;
      }
      if (typeArguments[CommonConstant.ZERO] instanceof Class<?> entityClass) {
        return entityClass;
      }
    }
    return null;
  }

  /**
   * Nulls out raw map entries whose key matches a field restricted by {@code @FieldSecurity} for
   * the active caller.
   *
   * @param maskingHelper field security masking helper (nullable)
   * @param mapped candidate mapped row object
   * @param entityClass owning entity class (nullable)
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void maskRestrictedMapKeys(
      final FieldSecurityMaskingHelper maskingHelper,
      final Object mapped,
      final Class<?> entityClass) {
    if (Objects.isNull(maskingHelper)) {
      return;
    }
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (!(mapped instanceof Map<?, ?> rawMap)) {
      return;
    }
    final Map<Object, Object> mutable = (Map<Object, Object>) rawMap;
    final List<Object> keysToMask = new ArrayList<>();
    for (final Object key : mutable.keySet()) {
      if (!(key instanceof String keyName)) {
        continue;
      }
      if (maskingHelper.canCallerViewField(entityClass, keyName)) {
        continue;
      }
      keysToMask.add(key);
    }
    for (final Object key : keysToMask) {
      mutable.put(key, null);
    }
  }
}
