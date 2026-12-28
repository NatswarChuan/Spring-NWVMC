package io.github.natswarchuan.common.constant;

import java.util.Set;

/**
 * Constants supporting configuration property typo detection and Levenshtein suggestion lookup.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class PropertySuggestionConstant {

  private PropertySuggestionConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Root package prefix identifying nested framework configuration property types. */
  public static final String PROPERTIES_PACKAGE_PREFIX =
      "io.github.natswarchuan.config.properties.";

  /** Dot-suffixed prefix identifying properties under {@code app.framework}. */
  public static final String PREFIX_APP_FRAMEWORK_DOT = "app.framework.";

  /** Dot-suffixed prefix identifying properties under {@code spring-nwvmc}. */
  public static final String PREFIX_SPRING_NWVMC_DOT = "spring-nwvmc.";

  /** Dot-suffixed prefix identifying properties under {@code app.framework.storage}. */
  public static final String PREFIX_APP_STORAGE_DOT = "app.framework.storage.";

  /** Legacy environment variable prefix aliases permitted on storage config properties. */
  public static final String GET_PREFIX_BOOLEAN = "is";

  /** Standard JavaBean getter prefix. */
  public static final String GET_PREFIX = "get";

  /** Method name ignored during reflection property introspection. */
  public static final String METHOD_GET_CLASS = "getClass";

  /** Maximum allowed Levenshtein edit distance to suggest a close match. */
  public static final int MAX_SUGGESTION_DISTANCE = 5;

  /** Maximum introspection recursion depth across nested configuration property objects. */
  public static final int MAX_PROPERTY_INTROSPECTION_DEPTH = 4;

  /** Map and dynamic sub-key prefixes whose child keys are arbitrary user identifiers. */
  public static final Set<String> DYNAMIC_MAP_PREFIXES =
      Set.of("spring-nwvmc.human-policies.");

  /** Reflective Environment method returning MutablePropertySources. */
  public static final String METHOD_GET_PROPERTY_SOURCES = "getPropertySources";

  /** Reflective EnumerablePropertySource method returning property key names. */
  public static final String METHOD_GET_PROPERTY_NAMES = "getPropertyNames";

  /** Regex matching array index bracket suffixes on normalized property keys. */
  public static final String REGEX_ARRAY_INDEX_SUFFIX = "\\[\\d+\\]$";

  /** Regex splitting dotted property keys into path segments. */
  public static final String REGEX_DOT_SPLIT = "\\.";

  /** Regex detecting camelCase word boundaries for kebab-case conversion. */
  public static final String REGEX_CAMEL_BOUNDARY = "([a-z0-9])([A-Z])";

  /** Replacement template inserting hyphens between camelCase tokens. */
  public static final String REPLACEMENT_KEBAB = "$1-$2";

  /** Underscore separator character normalized in relaxed Spring Boot keys. */
  public static final char CHAR_UNDERSCORE = '_';

  /** Hyphen separator character in canonical kebab-case property keys. */
  public static final char CHAR_HYPHEN = '-';
}
