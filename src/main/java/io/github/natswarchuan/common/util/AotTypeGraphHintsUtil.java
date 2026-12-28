package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.springframework.aot.hint.RuntimeHints;

/**
 * Pure stateless helper utility traversing Java generic type graphs and registering cycle-safe
 * GraalVM / Spring AOT reflection hints for DTOs, arrays, wildcards, and type bounds.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class AotTypeGraphHintsUtil {

  private AotTypeGraphHintsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Recursively registers concrete classes, nested DTO fields, arrays, and bounds. */
  public static void registerTypeGraph(final RuntimeHints hints, final Type type) {
    registerTypeGraphVisited(hints, type, new HashSet<>());
  }

  /** Cycle-safe recursive traversal registering concrete classes, nested fields, and bounds. */
  public static void registerTypeGraphVisited(
      final RuntimeHints hints, final Type type, final Set<Type> visited) {
    if (Objects.isNull(type)) {
      return;
    }
    if (!visited.add(type)) {
      return;
    }
    if (type instanceof Class<?> concreteClass) {
      registerClassAndNestedFields(hints, concreteClass, visited);
      return;
    }
    if (type instanceof ParameterizedType parameterized) {
      registerTypeGraphVisited(hints, parameterized.getRawType(), visited);
      for (final Type typeArg : parameterized.getActualTypeArguments()) {
        registerTypeGraphVisited(hints, typeArg, visited);
      }
      return;
    }
    registerComplexTypeBounds(hints, type, visited);
  }

  /** Handles {@link WildcardType}, {@link TypeVariable}, and {@link GenericArrayType} bounds. */
  public static void registerComplexTypeBounds(
      final RuntimeHints hints, final Type type, final Set<Type> visited) {
    if (type instanceof WildcardType wildcard) {
      for (final Type upper : wildcard.getUpperBounds()) {
        registerTypeGraphVisited(hints, upper, visited);
      }
      for (final Type lower : wildcard.getLowerBounds()) {
        registerTypeGraphVisited(hints, lower, visited);
      }
      return;
    }
    if (type instanceof TypeVariable<?> typeVar) {
      for (final Type bound : typeVar.getBounds()) {
        registerTypeGraphVisited(hints, bound, visited);
      }
      return;
    }
    if (type instanceof GenericArrayType genericArray) {
      registerTypeGraphVisited(hints, genericArray.getGenericComponentType(), visited);
    }
  }

  /** Registers a concrete class, its array component type, superclass, and non-JDK DTO fields. */
  public static void registerClassAndNestedFields(
      final RuntimeHints hints, final Class<?> concreteClass, final Set<Type> visited) {
    if (concreteClass.isArray()) {
      registerTypeGraphVisited(hints, concreteClass.getComponentType(), visited);
      return;
    }
    registerFullReflectionHint(hints, concreteClass);
    if (!AotDiscoveryScanUtil.isInspectableUserType(concreteClass)) {
      return;
    }
    registerTypeGraphVisited(hints, concreteClass.getGenericSuperclass(), visited);
    for (final Type iface : concreteClass.getGenericInterfaces()) {
      registerTypeGraphVisited(hints, iface, visited);
    }
    for (final Field field : concreteClass.getDeclaredFields()) {
      registerTypeGraphVisited(hints, field.getGenericType(), visited);
    }
    for (final Class<?> declaredClass : concreteClass.getDeclaredClasses()) {
      registerTypeGraphVisited(hints, declaredClass, visited);
    }
  }

  /** Registers full constructor, method, and field reflection hints when eligible. */
  public static void registerFullReflectionHint(
      final RuntimeHints hints, final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return;
    }
    if (targetClass.isPrimitive()) {
      return;
    }
    if (targetClass.getName().startsWith(AotConstant.PREFIX_JAVA_PACKAGE)) {
      return;
    }
    hints.reflection().registerType(targetClass, AotConstant.FULL_REFLECTION_CATEGORIES);
  }
}
