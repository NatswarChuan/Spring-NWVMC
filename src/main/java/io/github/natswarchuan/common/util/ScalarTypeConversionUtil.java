package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.Objects;
import java.util.function.Function;

/**
 * Pure Java O(1) converter utility translating raw request string values into strongly-typed
 * scalar Java parameters.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ScalarTypeConversionUtil {

  private ScalarTypeConversionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Converts a raw parameter string into the declared Java parameter type in O(1) lookup time.
   *
   * @param rawValue incoming string value
   * @param targetType declared Java parameter type
   * @param paramName parameter name reported in validation diagnostics
   * @return converted object or {@code null} when raw value is null
   */
  public static Object convertValue(
      final String rawValue, final Class<?> targetType, final String paramName) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    if (Objects.isNull(targetType)) {
      return rawValue;
    }
    final Function<String, Object> converter =
        ReflectionBridgeConstant.SCALAR_CONVERTERS.get(targetType);
    if (Objects.isNull(converter)) {
      return rawValue;
    }
    return applyConverterSafely(converter, rawValue, paramName);
  }

  /**
   * Applies the matched parser function and maps parse failures to {@link InvalidParameterException}.
   *
   * @param converter target parsing function
   * @param rawValue incoming raw value
   * @param paramName parameter name
   * @return parsed scalar value
   */
  public static Object applyConverterSafely(
      final Function<String, Object> converter, final String rawValue, final String paramName) {
    try {
      return converter.apply(rawValue);
    } catch (final RuntimeException ex) {
      throw new InvalidParameterException(
          paramName, ReflectionBridgeConstant.MSG_INVALID_SCALAR_VALUE);
    }
  }
}

