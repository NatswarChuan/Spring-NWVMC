package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PropertySuggestionConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility inspecting host property sources for unrecognized {@code app.framework.*} keys
 * and logging loud {@code WARN} diagnostics with closest Levenshtein suggestions.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class PropertyKeySuggestionUtil {

  private PropertyKeySuggestionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Scans enumerable property sources on {@code environment} for unknown {@code app.framework.*}
   * keys without aborting startup.
   *
   * @param environment host Spring Environment object (nullable)
   */
  public static void warnOnUnknownFrameworkProperties(final Object environment) {
    if (Objects.isNull(environment)) {
      return;
    }
    try {
      final Set<String> knownKeys = collectKnownFrameworkPropertyKeys();
      final Method getSources =
          ReflectionMetadataCacheUtil.resolveMethod(
              environment.getClass(), PropertySuggestionConstant.METHOD_GET_PROPERTY_SOURCES);
      if (Objects.isNull(getSources)) {
        return;
      }
      final Object sourcesObj = getSources.invoke(environment);
      if (!(sourcesObj instanceof Iterable<?> sources)) {
        return;
      }
      for (final Object source : sources) {
        inspectSinglePropertySource(source, knownKeys);
      }
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_REFLECTIVE_BINDER_FALLBACK_FOR,
          CommonConstant.CONFIG_PREFIX_FRAMEWORK,
          ex.getMessage(),
          ex);
    }
  }

  /**
   * Inspects all property names in one {@code EnumerablePropertySource} instance.
   *
   * @param source candidate property source
   * @param knownKeys canonical set of valid kebab-case keys
   */
  public static void inspectSinglePropertySource(
      final Object source, final Set<String> knownKeys) {
    if (Objects.isNull(source)) {
      return;
    }
    final Method getNames =
        ReflectionMetadataCacheUtil.resolveMethod(
            source.getClass(), PropertySuggestionConstant.METHOD_GET_PROPERTY_NAMES);
    if (Objects.isNull(getNames)) {
      return;
    }
    try {
      final Object namesObj = getNames.invoke(source);
      if (namesObj instanceof String[] names) {
        for (final String rawKey : names) {
          checkCandidatePropertyKey(rawKey, knownKeys);
        }
      }
    } catch (final Exception ignored) {
      // Property source does not support key enumeration
    }
  }

  /**
   * Checks a single property key under {@code app.framework.} and logs a suggestion warning when
   * unrecognized.
   *
   * @param rawKey property key from environment
   * @param knownKeys valid canonical kebab-case property keys
   */
  public static void checkCandidatePropertyKey(
      final String rawKey, final Set<String> knownKeys) {
    if (Objects.isNull(rawKey)) {
      return;
    }
    final String normalized = normalizePropertyKey(rawKey);
    if (!isTrackedFrameworkPrefix(normalized)) {
      return;
    }
    if (knownKeys.contains(normalized)) {
      return;
    }
    if (isDynamicCollectionOrMapKey(normalized, knownKeys)) {
      return;
    }
    final String closest =
        StringDistanceUtil.findClosestMatch(
            normalized, knownKeys, PropertySuggestionConstant.MAX_SUGGESTION_DISTANCE);
    if (Objects.nonNull(closest)) {
      log.warn(CommonConstant.LOG_UNKNOWN_PROPERTY_SUGGESTION, rawKey, closest);
      return;
    }
    log.warn(CommonConstant.LOG_UNKNOWN_PROPERTY_NO_SUGGESTION, rawKey);
  }

  /** Returns {@code true} for keys under {@code app.framework.} or {@code spring-nwvmc.}. */
  public static boolean isTrackedFrameworkPrefix(final String normalized) {
    if (normalized.startsWith(PropertySuggestionConstant.PREFIX_APP_FRAMEWORK_DOT)) {
      return true;
    }
    return normalized.startsWith(PropertySuggestionConstant.PREFIX_SPRING_NWVMC_DOT);
  }

  /**
   * Returns {@code true} when a key indexes into a declared list or dynamic map prefix.
   *
   * @param normalized canonical kebab-case property key
   * @param knownKeys known canonical keys
   * @return {@code true} when key addresses a dynamic collection/map entry
   */
  public static boolean isDynamicCollectionOrMapKey(
      final String normalized, final Set<String> knownKeys) {
    final String strippedIndex =
        normalized.replaceAll(
            PropertySuggestionConstant.REGEX_ARRAY_INDEX_SUFFIX, CommonConstant.EMPTY_STRING);
    if (knownKeys.contains(strippedIndex)) {
      return true;
    }
    for (final String prefix : PropertySuggestionConstant.DYNAMIC_MAP_PREFIXES) {
      if (normalized.startsWith(prefix)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Introspects {@link ControllerToApiProperties} and {@link FileStorageProperties} recursively to
   * compute all valid kebab-case keys.
   *
   * @return set of valid framework property keys
   */
  public static Set<String> collectKnownFrameworkPropertyKeys() {
    final Set<String> keys = new LinkedHashSet<>();
    keys.addAll(
        collectClassProperties(
            ControllerToApiProperties.class,
            CommonConstant.CONFIG_PREFIX_FRAMEWORK,
            PropertySuggestionConstant.MAX_PROPERTY_INTROSPECTION_DEPTH));
    keys.addAll(
        collectClassProperties(
            FileStorageProperties.class,
            StorageConstant.CONFIG_PREFIX_STORAGE,
            PropertySuggestionConstant.MAX_PROPERTY_INTROSPECTION_DEPTH));
    return keys;
  }

  /**
   * Recursively collects JavaBean getter property paths up to {@code remainingDepth} levels.
   *
   * @param type properties class
   * @param prefix current dotted prefix
   * @param remainingDepth remaining nesting depth budget
   * @return discovered dotted kebab-case property keys
   */
  public static Set<String> collectClassProperties(
      final Class<?> type, final String prefix, final int remainingDepth) {
    if (Objects.isNull(type)) {
      return Collections.emptySet();
    }
    if (remainingDepth < CommonConstant.ZERO) {
      return Collections.emptySet();
    }
    final Set<String> keys = new LinkedHashSet<>();
    for (final Method method : type.getMethods()) {
      keys.addAll(registerPropertyFromMethod(method, prefix, remainingDepth));
    }
    return keys;
  }

  /**
   * Extracts a single property path and any nested properties from one JavaBean getter method.
   *
   * @param method candidate method
   * @param prefix parent dotted prefix
   * @param remainingDepth remaining recursion depth
   * @return discovered keys for this getter
   */
  public static Set<String> registerPropertyFromMethod(
      final Method method, final String prefix, final int remainingDepth) {
    if (method.getParameterCount() != CommonConstant.ZERO) {
      return Collections.emptySet();
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, PropertySuggestionConstant.METHOD_GET_CLASS)) {
      return Collections.emptySet();
    }
    final String propertyRaw = extractPropertyRawName(methodName, method.getReturnType());
    if (Objects.isNull(propertyRaw)) {
      return Collections.emptySet();
    }
    final String fullKey = prefix + CommonConstant.DOT_SEPARATOR + toKebabCase(propertyRaw);
    final Set<String> result = new LinkedHashSet<>();
    result.add(fullKey);
    final Class<?> returnType = method.getReturnType();
    if (returnType.getName().startsWith(PropertySuggestionConstant.PROPERTIES_PACKAGE_PREFIX)) {
      result.addAll(
          collectClassProperties(returnType, fullKey, remainingDepth - CommonConstant.ONE));
    }
    return result;
  }

  /**
   * Extracts raw camelCase property name from a {@code get*} or boolean {@code is*} method.
   *
   * @param methodName Java method name
   * @param returnType method return class
   * @return raw property name or {@code null}
   */
  public static String extractPropertyRawName(
      final String methodName, final Class<?> returnType) {
    if (methodName.startsWith(PropertySuggestionConstant.GET_PREFIX)) {
      return substringAfterPrefix(methodName, PropertySuggestionConstant.GET_PREFIX.length());
    }
    if (!methodName.startsWith(PropertySuggestionConstant.GET_PREFIX_BOOLEAN)) {
      return null;
    }
    if (!Objects.equals(returnType, boolean.class)) {
      return null;
    }
    return substringAfterPrefix(
        methodName, PropertySuggestionConstant.GET_PREFIX_BOOLEAN.length());
  }

  /** Returns substring after {@code prefixLen} when longer than prefix, else {@code null}. */
  public static String substringAfterPrefix(final String text, final int prefixLen) {
    if (text.length() <= prefixLen) {
      return null;
    }
    return text.substring(prefixLen);
  }

  /**
   * Normalizes relaxed property binding syntax (underscores, camelCase) into lowercase kebab-case.
   *
   * @param rawKey raw environment key
   * @return normalized dotted kebab-case key
   */
  public static String normalizePropertyKey(final String rawKey) {
    final String[] segments = rawKey.split(PropertySuggestionConstant.REGEX_DOT_SPLIT);
    final StringBuilder builder = new StringBuilder();
    for (int i = CommonConstant.ZERO; i < segments.length; i++) {
      if (i > CommonConstant.ZERO) {
        builder.append(CommonConstant.DOT_SEPARATOR);
      }
      final String hyphenated =
          segments[i].replace(
              PropertySuggestionConstant.CHAR_UNDERSCORE,
              PropertySuggestionConstant.CHAR_HYPHEN);
      builder.append(toKebabCase(hyphenated));
    }
    return builder.toString().toLowerCase(Locale.ROOT);
  }

  /** Converts a camelCase identifier into lowercase kebab-case. */
  public static String toKebabCase(final String value) {
    return value.replaceAll(PropertySuggestionConstant.REGEX_CAMEL_BOUNDARY, PropertySuggestionConstant.REPLACEMENT_KEBAB)
        .toLowerCase(Locale.ROOT);
  }
}
