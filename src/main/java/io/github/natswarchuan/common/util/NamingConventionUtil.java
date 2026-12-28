package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.util.Locale;
import java.util.Objects;

/**
 * Utility for parsing naming conventions of dynamic controllers and JPA entities.
 *
 * <p>Extracts base entity names from controller interface names (e.g.,
 * {@code ProductController} -> {@code Product}) and converts entity names into
 * plural kebab-case RESTful URI paths (e.g., {@code OrderItem} -> {@code /api/v1/order-items},
 * {@code Category} -> {@code /api/v1/categories}).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class NamingConventionUtil {

  private NamingConventionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts the base entity name from a controller class or interface simple name.
   *
   * @param controllerSimpleName short controller class name (e.g., {@code ProductController})
   * @return base entity name (e.g., {@code Product})
   */
  public static String extractEntityBaseName(final String controllerSimpleName) {
    if (Objects.isNull(controllerSimpleName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmed = controllerSimpleName.trim();
    if (trimmed.endsWith(CommonConstant.CONTROLLER_SUFFIX)) {
      final int endIndex = trimmed.length() - CommonConstant.CONTROLLER_SUFFIX.length();
      return trimmed.substring(CommonConstant.ZERO, endIndex);
    }
    return trimmed;
  }

  /**
   * Normalizes an entity class simple name by stripping the optional {@code Entity} suffix.
   *
   * @param entitySimpleName entity class simple name (e.g., {@code ProductEntity} or {@code Product})
   * @return normalized entity root name (e.g., {@code Product})
   */
  public static String normalizeEntitySimpleName(final String entitySimpleName) {
    if (Objects.isNull(entitySimpleName)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmed = entitySimpleName.trim();
    if (trimmed.endsWith(CommonConstant.ENTITY_SUFFIX)) {
      final int endIndex = trimmed.length() - CommonConstant.ENTITY_SUFFIX.length();
      return trimmed.substring(CommonConstant.ZERO, endIndex);
    }
    return trimmed;
  }

  /**
   * Converts a CamelCase identifier into lowercase kebab-case format.
   *
   * @param camelCase string in CamelCase format (e.g., {@code OrderItem})
   * @return kebab-case formatted string (e.g., {@code order-item})
   */
  public static String toKebabCase(final String camelCase) {
    if (Objects.isNull(camelCase)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmed = camelCase.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    final String cached = ReflectionCacheConstant.KEBAB_CASE_CACHE.get(trimmed);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final StringBuilder builder = new StringBuilder(trimmed.length() + 4);
    for (int i = CommonConstant.ZERO; i < trimmed.length(); i++) {
      final char currentChar = trimmed.charAt(i);
      if (Character.isUpperCase(currentChar)) {
        appendHyphenIfNecessary(builder, i);
        builder.append(Character.toLowerCase(currentChar));
      } else {
        builder.append(currentChar);
      }
    }
    final String computed = builder.toString();
    if (ReflectionCacheConstant.KEBAB_CASE_CACHE.size()
        < io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_KEBAB_CASE_CACHE_SIZE) {
      ReflectionCacheConstant.KEBAB_CASE_CACHE.putIfAbsent(trimmed, computed);
    }
    return computed;
  }

  /**
   * Appends a hyphen to the builder if the current character index is greater than zero.
   *
   * @param builder destination StringBuilder instance
   * @param charIndex current character position index
   */
  public static void appendHyphenIfNecessary(final StringBuilder builder, final int charIndex) {
    if (charIndex > CommonConstant.ZERO) {
      builder.append(CommonConstant.HYPHEN_SEPARATOR);
    }
  }

  /**
   * Converts an English singular noun into its plural form according to RESTful conventions.
   *
   * @param singularWord singular English word (e.g., {@code category}, {@code product}, {@code box})
   * @return pluralized word (e.g., {@code categories}, {@code products}, {@code boxes})
   */
  public static String pluralize(final String singularWord) {
    if (Objects.isNull(singularWord)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String lower = singularWord.trim().toLowerCase(Locale.ROOT);
    if (lower.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    if (endsWithConsonantY(lower)) {
      return lower.substring(CommonConstant.ZERO, lower.length() - CommonConstant.ONE)
          + CommonConstant.PLURAL_IES_SUFFIX;
    }
    if (requiresEsSuffix(lower)) {
      return lower + CommonConstant.PLURAL_ES_SUFFIX;
    }
    return lower + CommonConstant.PLURAL_S_SUFFIX;
  }

  /**
   * Checks whether a word ends with a consonant followed by 'y' (e.g., category -> categories).
   *
   * @param word word to inspect
   * @return {@code true} if word ends with a consonant + y, {@code false} otherwise
   */
  public static boolean endsWithConsonantY(final String word) {
    if (word.length() < CommonConstant.TWO) {
      return false;
    }
    if (!word.endsWith(CommonConstant.SINGULAR_Y_SUFFIX)) {
      return false;
    }
    final char beforeY = word.charAt(word.length() - CommonConstant.TWO);
    return !isVowel(beforeY);
  }

  /**
   * Verifies whether a character is an English vowel (a, e, i, o, u).
   *
   * @param ch character to inspect
   * @return {@code true} if the character is a vowel, {@code false} otherwise
   */
  public static boolean isVowel(final char ch) {
    return CommonConstant.LOWERCASE_VOWELS.indexOf(Character.toLowerCase(ch)) >= CommonConstant.ZERO;
  }

  /**
   * Determines whether an English word requires an 'es' suffix when pluralized.
   *
   * @param word word to inspect
   * @return {@code true} if the word ends with s, x, z, ch, or sh, {@code false} otherwise
   */
  public static boolean requiresEsSuffix(final String word) {
    if (word.endsWith(CommonConstant.SUFFIX_CH)) {
      return true;
    }
    if (word.endsWith(CommonConstant.SUFFIX_SH)) {
      return true;
    }
    if (word.endsWith(CommonConstant.SUFFIX_X)) {
      return true;
    }
    if (word.endsWith(CommonConstant.SUFFIX_S)) {
      return true;
    }
    return word.endsWith(CommonConstant.SUFFIX_Z);
  }

  /**
   * Converts an entity simple name to a plural kebab-case REST endpoint path.
   *
   * @param name entity simple class name
   * @return plural kebab-case path
   */
  public static String toPluralKebabCase(final String name) {
    return buildRestEndpointPath(name);
  }

  /**
   * Synthesizes a standardized RESTful API base path from an entity or controller name using the
   * default {@link ApiEndpointConstant#API_V1_BASE} prefix.
   *
   * @param name controller name or entity simple name (e.g., {@code ProductController} or {@code Product})
   * @return standardized RESTful path (e.g., {@code /api/v1/products})
   */
  public static String buildRestEndpointPath(final String name) {
    return buildRestEndpointPath(name, ApiEndpointConstant.API_V1_BASE);
  }

  /**
   * Synthesizes a normalized RESTful API base path from an entity/controller name and configured
   * global {@code base-path-prefix}.
   *
   * @param name controller name or entity simple name
   * @param configuredPrefix configured API path prefix (e.g. {@code /api/v2}, {@code api/v2/})
   * @return standardized RESTful path (e.g., {@code /api/v2/products})
   */
  public static String buildRestEndpointPath(final String name, final String configuredPrefix) {
    final String normalizedPrefix = normalizeBasePathPrefix(configuredPrefix);
    if (Objects.isNull(name)) {
      return normalizedPrefix + CommonConstant.SLASH_SEPARATOR;
    }
    final String cacheKey = normalizedPrefix + ReflectionCacheConstant.CACHE_KEY_DELIMITER + name;
    final String cached = ReflectionCacheConstant.REST_ENDPOINT_PATH_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final String baseName = extractEntityBaseName(normalizeEntitySimpleName(name));
    final String kebab = toKebabCase(baseName);
    final String plural = pluralize(kebab);
    final String fullPath = normalizedPrefix + CommonConstant.SLASH_SEPARATOR + plural;
    ReflectionCacheConstant.REST_ENDPOINT_PATH_CACHE.putIfAbsent(cacheKey, fullPath);
    return fullPath;
  }

  /**
   * Normalizes a configurable API base-path prefix so leading slash is present and trailing slash
   * segments are stripped safely. Root {@code "/"} normalizes to empty string for clean joining.
   *
   * @param configuredPrefix raw prefix from configuration or annotations
   * @return normalized URI prefix
   */
  public static String normalizeBasePathPrefix(final String configuredPrefix) {
    if (Objects.isNull(configuredPrefix)) {
      return ApiEndpointConstant.API_V1_BASE;
    }
    final String trimmed = configuredPrefix.trim();
    if (trimmed.isEmpty()) {
      return ApiEndpointConstant.API_V1_BASE;
    }
    if (Objects.equals(trimmed, CommonConstant.SLASH_SEPARATOR)) {
      return CommonConstant.EMPTY_STRING;
    }
    String normalized = trimmed;
    if (!normalized.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      normalized = CommonConstant.SLASH_SEPARATOR + normalized;
    }
    while (normalized.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      if (normalized.length() <= CommonConstant.ONE) {
        return CommonConstant.EMPTY_STRING;
      }
      normalized = normalized.substring(CommonConstant.ZERO, normalized.length() - CommonConstant.ONE);
    }
    return normalized;
  }

  /**
   * Decapitalizes a Java identifier following standard JavaBeans/Spring bean naming rules.
   *
   * @param value input identifier string (e.g., {@code ProductController})
   * @return decapitalized identifier (e.g., {@code productController}), or empty string if null
   */
  public static String decapitalize(final String value) {
    if (Objects.isNull(value)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    return java.beans.Introspector.decapitalize(trimmed);
  }
}
