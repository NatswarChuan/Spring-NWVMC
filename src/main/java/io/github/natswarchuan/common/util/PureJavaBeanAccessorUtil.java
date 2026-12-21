package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.beans.PropertyDescriptor;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java JavaBean introspection and property accessor utility backed by O(1) concurrent metadata
 * caches in {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Completely replaces host {@code BeanWrapper} and {@code PropertyAccessorFactory} using cached
 * {@link PropertyDescriptor} and {@link Field} handles.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class PureJavaBeanAccessorUtil {

  private PureJavaBeanAccessorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Retrieves the value of a property on the target object via cached getter method or direct field
   * access.
   *
   * @param target target object
   * @param propertyName name of the property to read
   * @return property value, or null if unreadable or target is null
   */
  public static Object getPropertyValue(final Object target, final String propertyName) {
    if (Objects.isNull(target)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
    final java.util.function.Function<Object, Object> lambdaGetter =
        (java.util.function.Function<Object, Object>)
            LambdaAccessorUtil.resolveLambdaGetter(target.getClass(), propertyName);
    if (Objects.nonNull(lambdaGetter)) {
      try {
        return lambdaGetter.apply(target);
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_METHOD_HANDLE_GETTER_FAILED_FOR, propertyName, ex.getMessage(), ex);
      }
    }
    final MethodHandle readHandle =
        ReflectionMetadataCacheUtil.resolveReadMethodHandle(target.getClass(), propertyName);
    if (Objects.nonNull(readHandle)) {
      try {
        return readHandle.invoke(target);
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_METHOD_HANDLE_GETTER_FAILED_FOR, propertyName, ex.getMessage(), ex);
      }
    }
    return getDirectFieldValue(target, propertyName);
  }

  /**
   * Sets the value of a property on the target object via cached setter method or direct field
   * assignment.
   *
   * @param target target object
   * @param propertyName name of the property to write
   * @param value new property value
   */
  public static void setPropertyValue(
      final Object target, final String propertyName, final Object value) {
    if (Objects.isNull(target)) {
      return;
    }
    if (Objects.isNull(propertyName)) {
      return;
    }
    @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
    final java.util.function.BiConsumer<Object, Object> lambdaSetter =
        (java.util.function.BiConsumer<Object, Object>)
            LambdaAccessorUtil.resolveLambdaSetter(target.getClass(), propertyName);
    if (Objects.nonNull(lambdaSetter)) {
      try {
        lambdaSetter.accept(target, value);
        return;
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_SETTER_INVOCATION_FAILED_FOR, propertyName, ex.getMessage(), ex);
      }
    }
    final Method writeMethod = resolveWriteMethod(target.getClass(), propertyName);
    final MethodHandle writeHandle = MethodHandleCacheUtil.createUnreflectedMethodHandle(writeMethod);
    if (Objects.nonNull(writeHandle)) {
      try {
        writeHandle.invoke(target, value);
        return;
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_SETTER_INVOCATION_FAILED_FOR, propertyName, ex.getMessage(), ex);
      }
    }
    setDirectFieldValue(target, propertyName, value);
  }

  /**
   * Checks if a property can be read on the given target object or class.
   *
   * @param target target object
   * @param propertyName name of the property
   * @return true if property is readable
   */
  public static boolean isReadableProperty(final Object target, final String propertyName) {
    if (Objects.isNull(target)) {
      return false;
    }
    if (Objects.isNull(propertyName)) {
      return false;
    }
    if (Objects.nonNull(resolveReadMethod(target.getClass(), propertyName))) {
      return true;
    }
    return hasField(target.getClass(), propertyName);
  }

  /**
   * Checks if a property can be written on the given target object.
   *
   * @param target target object
   * @param propertyName name of the property
   * @return true if property is writable
   */
  public static boolean isWritableProperty(final Object target, final String propertyName) {
    if (Objects.isNull(target)) {
      return false;
    }
    if (Objects.isNull(propertyName)) {
      return false;
    }
    if (Objects.nonNull(resolveWriteMethod(target.getClass(), propertyName))) {
      return true;
    }
    return hasField(target.getClass(), propertyName);
  }

  /**
   * Resolves the getter method for a property if available.
   *
   * @param targetClass target class
   * @param propertyName property name
   * @return getter Method or null
   */
  public static Method resolveReadMethod(final Class<?> targetClass, final String propertyName) {
    final PropertyDescriptor descriptor = findPropertyDescriptor(targetClass, propertyName);
    if (Objects.isNull(descriptor)) {
      return null;
    }
    return descriptor.getReadMethod();
  }

  /**
   * Resolves the setter method for a property if available.
   *
   * @param targetClass target class
   * @param propertyName property name
   * @return setter Method or null
   */
  public static Method resolveWriteMethod(final Class<?> targetClass, final String propertyName) {
    final PropertyDescriptor descriptor = findPropertyDescriptor(targetClass, propertyName);
    if (Objects.isNull(descriptor)) {
      return null;
    }
    return descriptor.getWriteMethod();
  }

  /**
   * Finds the {@link PropertyDescriptor} for a specific property name on the class using O(1) L1
   * cache.
   *
   * @param targetClass class to introspect
   * @param propertyName property name
   * @return matching PropertyDescriptor or null if not found
   */
  public static PropertyDescriptor findPropertyDescriptor(
      final Class<?> targetClass, final String propertyName) {
    return ReflectionMetadataCacheUtil.resolvePropertyDescriptor(targetClass, propertyName);
  }

  /**
   * Reads field directly using O(1) cached field handle across the inheritance hierarchy.
   *
   * @param target target object
   * @param fieldName field name
   * @return field value or null
   */
  public static Object getDirectFieldValue(final Object target, final String fieldName) {
    if (Objects.isNull(target)) {
      return null;
    }
    final MethodHandle fieldGetterHandle =
        MethodHandleCacheUtil.resolveFieldGetterHandle(target.getClass(), fieldName);
    if (Objects.nonNull(fieldGetterHandle)) {
      try {
        return fieldGetterHandle.invoke(target);
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_DIRECT_FIELD_READ_FAILED_FOR, fieldName, ex.getMessage(), ex);
      }
    }
    return null;
  }

  /**
   * Sets field directly using O(1) cached field handle across the inheritance hierarchy.
   *
   * @param target target object
   * @param fieldName field name
   * @param value new field value
   */
  public static void setDirectFieldValue(
      final Object target, final String fieldName, final Object value) {
    if (Objects.isNull(target)) {
      return;
    }
    final MethodHandle fieldSetterHandle =
        MethodHandleCacheUtil.resolveFieldSetterHandle(target.getClass(), fieldName);
    if (Objects.nonNull(fieldSetterHandle)) {
      try {
        fieldSetterHandle.invoke(target, value);
      } catch (final Throwable ex) {
        log.debug(CommonConstant.STR_DIRECT_FIELD_WRITE_FAILED_FOR, fieldName, ex.getMessage(), ex);
      }
    }
  }

  /**
   * Checks if class contains a declared field in its hierarchy using O(1) cache.
   *
   * @param targetClass class to inspect
   * @param fieldName field name
   * @return true if field exists
   */
  public static boolean hasField(final Class<?> targetClass, final String fieldName) {
    return Objects.nonNull(findField(targetClass, fieldName));
  }

  /**
   * Locates a field in the class hierarchy in O(1) time using {@link ReflectionMetadataCacheUtil}.
   *
   * @param targetClass class to inspect
   * @param fieldName name of the field
   * @return Field descriptor or null if not found
   */
  public static Field findField(final Class<?> targetClass, final String fieldName) {
    return ReflectionMetadataCacheUtil.resolveFieldByName(targetClass, fieldName);
  }

  /**
   * Reads a property value as String.
   *
   * @param target target object
   * @param propertyName property name
   * @return string value or null
   */
  public static String readStringProperty(final Object target, final String propertyName) {
    final Object val = getPropertyValue(target, propertyName);
    if (Objects.nonNull(val)) {
      return val.toString();
    }
    return null;
  }

  /**
   * Reads a property value as BigDecimal, returning BigDecimal.ZERO if null or unparseable.
   *
   * @param target target object
   * @param propertyName property name
   * @return BigDecimal value
   */
  public static BigDecimal readDecimalProperty(final Object target, final String propertyName) {
    final Object val = getPropertyValue(target, propertyName);
    if (Objects.isNull(val)) {
      return BigDecimal.ZERO;
    }
    if (val instanceof BigDecimal decimal) {
      return decimal;
    }
    if (val instanceof Number number) {
      return BigDecimal.valueOf(number.doubleValue());
    }
    try {
      return new BigDecimal(val.toString().trim());
    } catch (final Exception ex) {
      return BigDecimal.ZERO;
    }
  }
}
