package io.github.natswarchuan.subresource.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure stateless URI extraction, segment tokenization, and breadcrumb DTO utility for nested
 * sub-resource traversal.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class SubResourcePathParserUtil {

  private SubResourcePathParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts integer parameter from query parameter map safely with fallback default.
   *
   * @param params parameters map
   * @param key parameter key
   * @param defaultVal fallback default value
   * @return parsed integer or default
   */
  public static int extractIntParam(
      final Map<String, String> params, final String key, final int defaultVal) {
    if (Objects.isNull(params)) {
      return defaultVal;
    }
    final String val = params.get(key);
    if (Objects.isNull(val)) {
      return defaultVal;
    }
    try {
      return Integer.parseInt(val.trim());
    } catch (final NumberFormatException ex) {
      return defaultVal;
    }
  }

  /**
   * Extracts wildcard sub-path following the root entity ID attribute from HTTP request metadata.
   *
   * @param request HTTP servlet request
   * @param rootId root entity identifier
   * @return extracted sub-path string
   */
  public static String extractWildcardPath(final HttpServletRequest request, final UUID rootId) {
    if (Objects.isNull(request)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Object pathAttr = request.getAttribute(ApiEndpointConstant.ATTR_PATH_WITHIN_HANDLER_MAPPING);
    if (Objects.isNull(pathAttr)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String fullPath = String.valueOf(pathAttr);
    final String rootIdStr = String.valueOf(rootId);
    final int idIndex = fullPath.indexOf(rootIdStr);
    if (idIndex >= CommonConstant.ZERO) {
      final String afterId = fullPath.substring(idIndex + rootIdStr.length());
      return trimLeadingAndTrailingSlashes(afterId);
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Trims leading and trailing slash delimiters from a path string.
   *
   * @param path raw path string
   * @return normalized path without outer slashes
   */
  public static String trimLeadingAndTrailingSlashes(final String path) {
    if (Objects.isNull(path)) {
      return CommonConstant.EMPTY_STRING;
    }
    String result = path.trim();
    if (result.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      result = result.substring(CommonConstant.ONE);
    }
    if (result.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      result = result.substring(CommonConstant.ZERO, result.length() - CommonConstant.ONE);
    }
    return result;
  }

  /**
   * Splits slash-delimited raw path into non-empty normalized path segments.
   *
   * @param rawSubPath raw sub-path string
   * @return immutable or populated segment list
   */
  public static List<String> parsePathSegments(final String rawSubPath) {
    if (Objects.isNull(rawSubPath)) {
      return List.of();
    }
    if (rawSubPath.isBlank()) {
      return List.of();
    }
    final String[] parts = rawSubPath.split(CommonConstant.SLASH_SEPARATOR);
    final List<String> segments = new ArrayList<>();
    for (final String part : parts) {
      final String trimmed = part.trim();
      if (!trimmed.isEmpty()) {
        segments.add(trimmed);
      }
    }
    return segments;
  }

  /**
   * Builds direct traversal result when sub-resource path contains no segments.
   *
   * @param rootEntityClass class of root entity
   * @param rootId root entity ID
   * @param rootEntity resolved entity instance
   * @return traversal result DTO
   */
  public static SubResourceTraversalResultDto buildDirectRootResult(
      final Class<?> rootEntityClass, final UUID rootId, final Object rootEntity) {
    return SubResourceTraversalResultDto.builder()
        .rootEntityId(String.valueOf(rootId))
        .rootEntityName(rootEntityClass.getSimpleName())
        .subResourcePath(CommonConstant.EMPTY_STRING)
        .traversalDepth(CommonConstant.ZERO)
        .collection(false)
        .totalElements(CommonConstant.ONE)
        .data(rootEntity)
        .breadcrumbs(List.of(rootEntityClass.getSimpleName()))
        .evaluatedAt(Instant.now())
        .build();
  }

  /** Builds a completed traversal DTO after resolving nested path segments and masking. */
  public static SubResourceTraversalResultDto buildCompletedTraversalResult(
      final SubResourceTraversalResultDto baseMetadata,
      final io.github.natswarchuan.subresource.dto.SubResourceTraversalStateDto state,
      final Object maskedData) {
    return baseMetadata.toBuilder()
        .collection(state.isCollection())
        .totalElements(state.getTotalElements())
        .data(maskedData)
        .evaluatedAt(Instant.now())
        .build();
  }

  /**
   * Assembles breadcrumb trace hierarchy prepending root entity name before segments.
   *
   * @param rootEntityClass root entity class
   * @param segments traversed URI segments
   * @return breadcrumb path list
   */
  public static List<String> buildBreadcrumbs(
      final Class<?> rootEntityClass, final List<String> segments) {
    final List<String> breadcrumbs = new ArrayList<>();
    breadcrumbs.add(rootEntityClass.getSimpleName());
    breadcrumbs.addAll(segments);
    return breadcrumbs;
  }
}

