package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.annotation.PermissionCode;
import io.github.natswarchuan.core.annotation.RoleCode;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java reflection property, CSV token, and wildcard pattern extraction utility supporting
 * database-driven RBAC metadata inspection.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DatabaseRbacPropertyUtil {

  private DatabaseRbacPropertyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Strips standard JavaBean {@code get} or {@code is} prefixes and lowercases the leading char.
   *
   * @param methodName candidate getter method name
   * @return normalized property name
   */
  public static String derivePropertyNameFromGetter(final String methodName) {
    if (Objects.isNull(methodName)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (methodName.startsWith(DatabaseRbacConstant.GETTER_PREFIX_GET)) {
      return decapitalizeProperty(
          methodName.substring(DatabaseRbacConstant.GETTER_PREFIX_GET.length()));
    }
    if (methodName.startsWith(DatabaseRbacConstant.GETTER_PREFIX_IS)) {
      return decapitalizeProperty(
          methodName.substring(DatabaseRbacConstant.GETTER_PREFIX_IS.length()));
    }
    return methodName;
  }

  /**
   * Lowercases the initial character of a JavaBean property fragment.
   *
   * @param fragment stripped method name fragment
   * @return decapitalized property name
   */
  public static String decapitalizeProperty(final String fragment) {
    if (fragment.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    final char first = Character.toLowerCase(fragment.charAt(CommonConstant.ZERO));
    return first + fragment.substring(CommonConstant.ONE);
  }

  /**
   * Reads a single string attribute from an entity instance using cached bean accessors.
   *
   * @param <T> entity type
   * @param entity target entity instance
   * @param propertyName property name resolved at startup
   * @return trimmed string value or {@code null}
   */
  public static <T> String extractStringProperty(final T entity, final String propertyName) {
    if (Objects.isNull(entity)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    return safeTrimStringValue(PureJavaBeanAccessorUtil.getPropertyValue(entity, propertyName));
  }

  /** Safely converts a strongly-typed non-null property value into a trimmed string or {@code null}. */
  public static <V> String safeTrimStringValue(final V value) {
    if (Objects.isNull(value)) {
      return null;
    }
    final String trimmed = value.toString().trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }

  /**
   * Reads normalized authority or permission tokens from scalar CSV strings, collections, arrays,
   * or nested annotated entities.
   *
   * @param <T> entity type
   * @param entity target entity instance
   * @param propertyName property name carrying role/permission identifiers
   * @return immutable set of extracted non-blank tokens
   */
  public static <T> Set<String> extractTokensProperty(final T entity, final String propertyName) {
    if (Objects.isNull(entity)) {
      return Collections.emptySet();
    }
    if (Objects.isNull(propertyName)) {
      return Collections.emptySet();
    }
    final Set<String> tokens = new LinkedHashSet<>();
    collectValueTokens(PureJavaBeanAccessorUtil.getPropertyValue(entity, propertyName), tokens);
    return Collections.unmodifiableSet(tokens);
  }

  /**
   * Recursively extracts tokens from raw property values, collections, arrays, or nested RBAC
   * entities without requiring Spring imports.
   *
   * @param <V> value type
   * @param rawValue raw property value read from entity
   * @param sink target set accumulating non-blank tokens
   */
  public static <V> void collectValueTokens(final V rawValue, final Set<String> sink) {
    if (Objects.isNull(rawValue)) {
      return;
    }
    if (rawValue instanceof Collection<?> items) {
      for (final Object item : items) {
        collectValueTokens(item, sink);
      }
      return;
    }
    if (rawValue.getClass().isArray()) {
      collectArrayTokens(rawValue, sink);
      return;
    }
    if (rawValue instanceof String strValue) {
      addSplitCsvTokens(strValue, sink);
      return;
    }
    extractNestedEntityToken(rawValue, sink);
  }

  /**
   * Unpacks tokens from a reflection array reference.
   *
   * @param <A> array reference type
   * @param arrayValue array instance
   * @param sink target token set
   */
  public static <A> void collectArrayTokens(final A arrayValue, final Set<String> sink) {
    final int length = Array.getLength(arrayValue);
    for (int index = CommonConstant.ZERO; index < length; index++) {
      collectValueTokens(Array.get(arrayValue, index), sink);
    }
  }

  /**
   * Splits a comma-separated token string and stores trimmed non-empty elements.
   *
   * @param csvText comma-separated string
   * @param sink target token set
   */
  public static void addSplitCsvTokens(final String csvText, final Set<String> sink) {
    for (final String segment : csvText.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = segment.trim();
      if (!trimmed.isEmpty()) {
        sink.add(trimmed);
      }
    }
  }

  /**
   * Extracts code tokens from a related role or permission entity object.
   *
   * @param <E> related entity type
   * @param relatedEntity related entity instance
   * @param sink target token set
   */
  public static <E> void extractNestedEntityToken(final E relatedEntity, final Set<String> sink) {
    final Class<?> cls = relatedEntity.getClass();
    final String roleProp = DatabaseRbacMetadataUtil.findMarkedPropertyName(cls, RoleCode.class);
    if (Objects.nonNull(roleProp)) {
      addSplitCsvTokensOrEmpty(extractStringProperty(relatedEntity, roleProp), sink);
      return;
    }
    final String permProp =
        DatabaseRbacMetadataUtil.findMarkedPropertyName(cls, PermissionCode.class);
    if (Objects.nonNull(permProp)) {
      addSplitCsvTokensOrEmpty(extractStringProperty(relatedEntity, permProp), sink);
      return;
    }
    addSplitCsvTokens(String.valueOf(relatedEntity), sink);
  }

  /**
   * Adds CSV tokens when source string is non-null.
   *
   * @param candidate optional string
   * @param sink target token set
   */
  public static void addSplitCsvTokensOrEmpty(final String candidate, final Set<String> sink) {
    if (Objects.nonNull(candidate)) {
      addSplitCsvTokens(candidate, sink);
    }
  }

  /**
   * Checks whether a pattern token matches a target resource or operation name.
   *
   * @param pattern rule resource/action pattern (supports {@code *})
   * @param actual runtime entity simple name or action name
   * @return {@code true} when wildcard or case-insensitive match succeeds
   */
  public static boolean matchesPattern(final String pattern, final String actual) {
    if (Objects.isNull(pattern)) {
      return false;
    }
    if (Objects.isNull(actual)) {
      return false;
    }
    final String normalizedPattern = pattern.trim().toUpperCase(Locale.ROOT);
    if (DatabaseRbacConstant.WILDCARD_TOKEN.equals(normalizedPattern)) {
      return true;
    }
    return normalizedPattern.equals(actual.trim().toUpperCase(Locale.ROOT));
  }
}

