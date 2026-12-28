package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless utility resolving owning entities across multi-hop controller hierarchies and
 * masking restricted {@code @FieldSecurity} keys inside raw native SQL {@link Map} rows across
 * {@code camelCase}, {@code snake_case}, {@code UPPERCASE}, and {@code @Column(name = ...)} names.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class CustomSqlMapMaskingUtil {

  private CustomSqlMapMaskingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves domain entity class tied to a {@code @CustomQuery} method across super-interfaces. */
  public static Class<?> resolveOwningEntityClass(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    return resolveOwningEntityClassFromType(method.getDeclaringClass());
  }

  /** Resolves domain entity class by BFS traversal of generic super-interfaces. */
  public static Class<?> resolveOwningEntityClassFromType(final Class<?> controllerClass) {
    if (Objects.isNull(controllerClass)) {
      return null;
    }
    final AutoRestController ann = controllerClass.getAnnotation(AutoRestController.class);
    if (Objects.isNull(ann)) {
      return null;
    }
    final Deque<Class<?>> queue = new ArrayDeque<>();
    queue.add(controllerClass);
    while (!queue.isEmpty()) {
      final Class<?> current = queue.removeFirst();
      final Class<?> found = inspectInterfacesForEntity(current, queue);
      if (Objects.nonNull(found)) {
        return found;
      }
    }
    return null;
  }

  /** Inspects a class's direct generic interfaces for an entity type argument and enqueues parents. */
  public static Class<?> inspectInterfacesForEntity(
      final Class<?> current, final Deque<Class<?>> queue) {
    for (final Type genericInterface : current.getGenericInterfaces()) {
      final Class<?> direct = extractParameterizedEntityClass(genericInterface);
      if (Objects.nonNull(direct)) {
        return direct;
      }
      if (genericInterface instanceof Class<?> parentIface) {
        queue.addLast(parentIface);
      }
    }
    return null;
  }

  /** Extracts first concrete class type argument from a {@link ParameterizedType}. */
  public static Class<?> extractParameterizedEntityClass(final Type candidate) {
    if (!(candidate instanceof ParameterizedType parameterizedType)) {
      return null;
    }
    final Type[] typeArguments = parameterizedType.getActualTypeArguments();
    if (typeArguments.length == CommonConstant.ZERO) {
      return null;
    }
    if (typeArguments[CommonConstant.ZERO] instanceof Class<?> entityClass) {
      return entityClass;
    }
    return null;
  }

  /** Nulls out raw map entries whose column/alias maps to a restricted {@code @FieldSecurity} field. */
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
    final Map<String, String> aliasToField = buildCanonicalFieldIndex(entityClass);
    final Map<Object, Object> mutable = (Map<Object, Object>) rawMap;
    final List<Object> keysToMask = new ArrayList<>();
    for (final Object key : mutable.keySet()) {
      if (!(key instanceof String keyName)) {
        continue;
      }
      final String canonicalField = resolveEntityFieldName(aliasToField, keyName);
      if (maskingHelper.canCallerViewField(entityClass, canonicalField)) {
        continue;
      }
      keysToMask.add(key);
    }
    for (final Object key : keysToMask) {
      mutable.put(key, null);
    }
  }

  /** Builds a lowercase/canonical lookup map from field names and {@code @Column(name)} aliases. */
  public static Map<String, String> buildCanonicalFieldIndex(final Class<?> entityClass) {
    final Map<String, String> index = new HashMap<>();
    Class<?> cursor = entityClass;
    while (Objects.nonNull(cursor)) {
      if (Objects.equals(cursor, Object.class)) {
        break;
      }
      registerDeclaredFieldAliases(cursor, index);
      cursor = cursor.getSuperclass();
    }
    return index;
  }

  /** Registers declared field names and {@link Column#name()} aliases into canonical lookup map. */
  public static void registerDeclaredFieldAliases(
      final Class<?> clazz, final Map<String, String> index) {
    for (final Field field : clazz.getDeclaredFields()) {
      final String fieldName = field.getName();
      index.put(normalizeSqlIdentifier(fieldName), fieldName);
      final Column column = field.getAnnotation(Column.class);
      if (Objects.isNull(column)) {
        continue;
      }
      if (column.name().isBlank()) {
        continue;
      }
      index.put(normalizeSqlIdentifier(column.name()), fieldName);
    }
  }

  /** Resolves the Java entity field name matching a raw SQL column/alias key. */
  public static String resolveEntityFieldName(
      final Map<String, String> aliasIndex, final String rawKey) {
    final String normalized = normalizeSqlIdentifier(rawKey);
    final String matched = aliasIndex.get(normalized);
    if (Objects.nonNull(matched)) {
      return matched;
    }
    return rawKey;
  }

  /** Lowercases and strips underscores/hyphens so {@code supplier_cost} matches {@code supplierCost}. */
  public static String normalizeSqlIdentifier(final String raw) {
    final String lower = raw.toLowerCase(Locale.ROOT);
    final char underscore = CommonConstant.UNDERSCORE_SEPARATOR.charAt(CommonConstant.ZERO);
    final char hyphen = CommonConstant.HYPHEN_SEPARATOR.charAt(CommonConstant.ZERO);
    final StringBuilder sb = new StringBuilder(lower.length());
    for (int i = CommonConstant.ZERO; i < lower.length(); i++) {
      final char ch = lower.charAt(i);
      if (ch == underscore) {
        continue;
      }
      if (ch == hyphen) {
        continue;
      }
      sb.append(ch);
    }
    return sb.toString();
  }
}
