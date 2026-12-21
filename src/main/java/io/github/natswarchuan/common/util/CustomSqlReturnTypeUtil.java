package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.CustomQuery;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Objects;

/**
 * Pure stateless utility inspecting {@link CustomQuery} generic return types and collection
 * wrappers.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class CustomSqlReturnTypeUtil {

  private CustomSqlReturnTypeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves target DTO class from {@link CustomQuery#resultClass()} or generic return type. */
  public static Class<?> resolveResultClass(
      final CustomQuery customQuery, final Method method) {
    if (!customQuery.resultClass().equals(Void.class)) {
      return customQuery.resultClass();
    }
    final Class<?> unwrapped = unwrapParameterizedReturnType(method.getGenericReturnType());
    if (Objects.nonNull(unwrapped)) {
      return unwrapped;
    }
    return method.getReturnType();
  }

  /** Unwraps nested generic type argument (e.g. {@code ApiResponse<List<Dto>>}) when concrete. */
  public static Class<?> unwrapParameterizedReturnType(final Type returnType) {
    if (!(returnType instanceof ParameterizedType pType)) {
      return null;
    }
    final Type[] args = pType.getActualTypeArguments();
    if (args.length <= CommonConstant.ZERO) {
      return null;
    }
    final Type unwrappedInner = unwrapSingleGenericArgument(args[CommonConstant.ZERO]);
    if (unwrappedInner instanceof Class<?> clazz) {
      return clazz;
    }
    return null;
  }

  /** Unwraps one nested level of {@link ParameterizedType} if present. */
  public static Type unwrapSingleGenericArgument(final Type candidate) {
    if (!(candidate instanceof ParameterizedType innerPType)) {
      return candidate;
    }
    final Type[] innerArgs = innerPType.getActualTypeArguments();
    if (innerArgs.length <= CommonConstant.ZERO) {
      return candidate;
    }
    return innerArgs[CommonConstant.ZERO];
  }

  /** Checks whether the method return type represents a collection. */
  public static boolean isCollectionReturnType(final Method method) {
    if (Collection.class.isAssignableFrom(method.getReturnType())) {
      return true;
    }
    final Type returnType = method.getGenericReturnType();
    if (!(returnType instanceof ParameterizedType pType)) {
      return false;
    }
    if (isRawCollectionType(pType.getRawType())) {
      return true;
    }
    final Type[] args = pType.getActualTypeArguments();
    if (args.length <= CommonConstant.ZERO) {
      return false;
    }
    if (!(args[CommonConstant.ZERO] instanceof ParameterizedType innerPType)) {
      return false;
    }
    return isRawCollectionType(innerPType.getRawType());
  }

  /** Checks whether raw {@link Type} is assignable to {@link Collection}. */
  public static boolean isRawCollectionType(final Type rawType) {
    if (!(rawType instanceof Class<?> rawClass)) {
      return false;
    }
    return Collection.class.isAssignableFrom(rawClass);
  }
}
