package io.github.natswarchuan.subresource.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.exception.CyclicSubResourceException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility matching sub-resource URI tokens against entity fields, identifiers, and
 * detecting cyclic sub-resource navigation chains.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SubResourceSegmentMatcherUtil {

  private SubResourceSegmentMatcherUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates that sub-resource path segments do not repeat previously visited resource types.
   *
   * @param rootEntityClass root entity class
   * @param segments parsed sub-path segments
   * @param rawSubPath raw traversal path for diagnostic reporting
   */
  public static void validateNoCyclicSubResource(
      final Class<?> rootEntityClass, final List<String> segments, final String rawSubPath) {
    final Set<String> visitedResources = new HashSet<>();
    visitedResources.add(normalizeResourceToken(rootEntityClass.getSimpleName()));

    for (final String segment : segments) {
      if (isIdentifierSegment(segment)) {
        continue;
      }
      final String normalized = normalizeResourceToken(segment);
      if (visitedResources.contains(normalized)) {
        log.warn(LogConstant.LOG_WARN_CYCLIC_SUB_RESOURCE, segment, rawSubPath);
        throw new CyclicSubResourceException(segment, rawSubPath);
      }
      visitedResources.add(normalized);
    }
  }

  /**
   * Checks whether a path token represents a UUID or all-numeric record identifier.
   *
   * @param segment path token
   * @return {@code true} if segment represents an identifier rather than a relation name
   */
  public static boolean isIdentifierSegment(final String segment) {
    if (Objects.isNull(segment)) {
      return false;
    }
    final String trimmed = segment.trim();
    if (trimmed.isEmpty()) {
      return false;
    }
    if (UuidUtil.isValidUuid(trimmed)) {
      return true;
    }
    return isAllDigits(trimmed);
  }

  /**
   * Checks whether a non-empty string consists exclusively of ASCII decimal digits.
   *
   * @param str input string
   * @return {@code true} if all characters are digits
   */
  public static boolean isAllDigits(final String str) {
    if (Objects.isNull(str)) {
      return false;
    }
    if (str.isEmpty()) {
      return false;
    }
    for (int i = CommonConstant.ZERO; i < str.length(); i++) {
      if (!Character.isDigit(str.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /**
   * Normalizes a resource segment token into a unified lowercase singular identifier.
   *
   * @param token raw URI segment token
   * @return normalized singular token
   */
  public static String normalizeResourceToken(final String token) {
    if (Objects.isNull(token)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String cleaned =
        token
            .replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING)
            .replace(CommonConstant.UNDERSCORE_SEPARATOR, CommonConstant.EMPTY_STRING)
            .trim()
            .toLowerCase(java.util.Locale.ROOT);
    if (cleaned.endsWith(CommonConstant.PLURAL_IES_SUFFIX)) {
      return cleaned.substring(CommonConstant.ZERO, cleaned.length() - CommonConstant.THREE)
          + CommonConstant.SINGULAR_Y_SUFFIX;
    }
    if (cleaned.endsWith(CommonConstant.PLURAL_ES_SUFFIX)) {
      return cleaned.substring(CommonConstant.ZERO, cleaned.length() - CommonConstant.TWO);
    }
    if (cleaned.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      return cleaned.substring(CommonConstant.ZERO, cleaned.length() - CommonConstant.ONE);
    }
    return cleaned;
  }

  /**
   * Matches a URI segment against declared entity properties case-insensitively or via
   * pluralization rules.
   *
   * @param targetClass entity class
   * @param segment URI segment
   * @return matching property name or {@code null} if not found
   */
  public static String findMatchingPropertyName(
      final Class<?> targetClass, final String segment) {
    final String normalizedSegment =
        segment.replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING).toLowerCase(java.util.Locale.ROOT);
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      if (isFieldMatchingSegment(field, segment, normalizedSegment)) {
        return field.getName();
      }
    }
    return null;
  }

  /**
   * Checks whether a single reflected field matches the URI segment or its singular/plural form.
   *
   * @param field candidate field
   * @param segment raw URI segment
   * @param normalizedSegment lowercase hyphen-stripped segment
   * @return {@code true} if field matches
   */
  public static boolean isFieldMatchingSegment(
      final Field field, final String segment, final String normalizedSegment) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    final String name = field.getName();
    if (name.equalsIgnoreCase(segment)) {
      return true;
    }
    final String cleanName = name.toLowerCase(java.util.Locale.ROOT);
    if (cleanName.equals(normalizedSegment)) {
      return true;
    }
    if (isSingularMatch(cleanName, normalizedSegment)) {
      return true;
    }
    return isSingularMatch(normalizedSegment, cleanName);
  }

  /**
   * Checks whether stripping a trailing {@code s} from a plural candidate matches a singular token.
   *
   * @param pluralCandidate candidate ending with {@code s}
   * @param singularTarget target comparison string
   * @return {@code true} if singularized candidate equals target
   */
  public static boolean isSingularMatch(
      final String pluralCandidate, final String singularTarget) {
    if (!pluralCandidate.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      return false;
    }
    final String singular =
        pluralCandidate.substring(
            CommonConstant.ZERO, pluralCandidate.length() - CommonConstant.ONE);
    return singular.equals(singularTarget);
  }

  /**
   * Checks whether target collection element matches the requested identifier string.
   *
   * @param item entity instance
   * @param identifier string identifier
   * @return {@code true} if item ID matches
   */
  public static boolean isItemMatchingIdentifier(final Object item, final String identifier) {
    if (Objects.isNull(item)) {
      return false;
    }
    if (!PureJavaBeanAccessorUtil.isReadableProperty(item, CommonConstant.FIELD_ID)) {
      return false;
    }
    final Object idVal =
        PureJavaBeanAccessorUtil.getPropertyValue(item, CommonConstant.FIELD_ID);
    if (Objects.isNull(idVal)) {
      return false;
    }
    return String.valueOf(idVal).equalsIgnoreCase(identifier);
  }
}

