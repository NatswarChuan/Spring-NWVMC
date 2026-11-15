package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.CustomQuery;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility extracting named custom SQL parameters, normalizing SQL result column maps
 * from snake/uppercase to camelCase, and resolving method return types.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class CustomSqlResultMappingUtil {

  private CustomSqlResultMappingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts method parameters into a named map using parameter binding annotations or parameter
   * names.
   *
   * @param method target method
   * @param args runtime argument values
   * @return parameter name-to-value map
   */
  public static Map<String, Object> extractMethodParameters(
      final Method method, final Object[] args) {
    final Map<String, Object> paramMap = new HashMap<>();
    if (Objects.isNull(args)) {
      return paramMap;
    }
    if (args.length == CommonConstant.ZERO) {
      return paramMap;
    }
    final Parameter[] parameters = method.getParameters();
    for (int i = CommonConstant.ZERO; i < parameters.length; i = i + CommonConstant.ONE) {
      paramMap.put(resolveParameterBindingName(parameters[i]), args[i]);
    }
    return paramMap;
  }

  /**
   * Resolves parameter binding name from binding annotations or reflection name.
   *
   * @param param method parameter
   * @return resolved parameter name
   */
  public static String resolveParameterBindingName(final Parameter param) {
    for (final Annotation ann : param.getAnnotations()) {
      final String candidate = extractNameFromBindingAnnotation(ann);
      if (Objects.nonNull(candidate)) {
        return candidate;
      }
    }
    return param.getName();
  }

  /**
   * Extracts non-empty parameter name from recognized binding annotations.
   *
   * @param ann annotation instance
   * @return resolved name or {@code null}
   */
  public static String extractNameFromBindingAnnotation(final Annotation ann) {
    if (!isParameterBindingAnnotation(ann.annotationType().getSimpleName())) {
      return null;
    }
    final String explicitValue = AnnotationReflectionUtil.getStringAttribute(
        ann, CommonConstant.STR_VALUE, CommonConstant.EMPTY_STRING);
    if (!explicitValue.isEmpty()) {
      return explicitValue;
    }
    final String explicitName = AnnotationReflectionUtil.getStringAttribute(
        ann, CommonConstant.STR_NAME, CommonConstant.EMPTY_STRING);
    if (!explicitName.isEmpty()) {
      return explicitName;
    }
    return null;
  }

  /**
   * Checks whether an annotation simple name represents a parameter binding annotation.
   *
   * @param simpleName annotation simple name
   * @return true if parameter binding annotation
   */
  public static boolean isParameterBindingAnnotation(final String simpleName) {
    if (simpleName.contains(CommonConstant.STR_PATH_VARIABLE)) {
      return true;
    }
    if (simpleName.contains(CommonConstant.STR_REQUEST_PARAM)) {
      return true;
    }
    if (simpleName.contains(CommonConstant.STR_AUTO_VARIABLE)) {
      return true;
    }
    return simpleName.contains(CommonConstant.STR_AUTO_PARAM);
  }

  /**
   * Maps a single query row to the requested strongly-typed target class.
   *
   * @param objectMapper Jackson mapper
   * @param row raw row object
   * @param targetClass target DTO/Entity class
   * @return mapped target instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static Object mapRowToTargetClass(
      final ObjectMapper objectMapper, final Object row, final Class<?> targetClass) {
    if (Objects.isNull(row)) {
      return null;
    }
    if (targetClass.isInstance(row)) {
      return row;
    }
    if (targetClass.equals(Object.class)) {
      return row;
    }
    if (targetClass.equals(Map.class)) {
      return row;
    }
    if (row instanceof Map<?, ?> rawMap) {
      final Map<String, Object> normalizedMap = normalizeMapKeys((Map<String, Object>) rawMap);
      return objectMapper.convertValue(normalizedMap, targetClass);
    }
    return objectMapper.convertValue(row, targetClass);
  }

  /**
   * Normalizes map keys from SQL column snake_case or uppercase to camelCase for DTO mapping.
   *
   * @param rawMap raw database column map
   * @return camelCase normalized map
   */
  public static Map<String, Object> normalizeMapKeys(final Map<String, Object> rawMap) {
    final Map<String, Object> normalized = new HashMap<>();
    for (final Map.Entry<String, Object> entry : rawMap.entrySet()) {
      final String camelKey = toCamelCase(entry.getKey());
      normalized.put(camelKey, entry.getValue());
      normalized.put(entry.getKey().toLowerCase(), entry.getValue());
    }
    return normalized;
  }

  /**
   * Converts a database column identifier to camelCase.
   *
   * @param text snake_case or uppercase identifier
   * @return camelCase string
   */
  public static String toCamelCase(final String text) {
    if (Objects.isNull(text)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (text.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    final StringBuilder sb = new StringBuilder();
    boolean nextUpper = false;
    final String lower = text.toLowerCase();
    for (int i = CommonConstant.ZERO; i < lower.length(); i = i + CommonConstant.ONE) {
      final char c = lower.charAt(i);
      if (isWordSeparatorChar(c)) {
        nextUpper = true;
      } else {
        appendCamelChar(sb, c, nextUpper);
        nextUpper = false;
      }
    }
    return sb.toString();
  }

  /** Checks whether character is underscore or hyphen separator. */
  public static boolean isWordSeparatorChar(final char c) {
    if (c == '_') {
      return true;
    }
    return c == '-';
  }

  /** Appends a character to builder, uppercasing when flagged. */
  public static void appendCamelChar(
      final StringBuilder sb, final char c, final boolean uppercase) {
    if (uppercase) {
      sb.append(Character.toUpperCase(c));
      return;
    }
    sb.append(c);
  }

  /**
   * Resolves target DTO class from {@link CustomQuery#resultClass()} or generic method return type.
   *
   * @param customQuery annotation descriptor
   * @param method method descriptor
   * @return target result class
   */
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

  /**
   * Checks whether the method return type represents a collection.
   *
   * @param method method descriptor
   * @return {@code true} if returning a collection/list
   */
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

