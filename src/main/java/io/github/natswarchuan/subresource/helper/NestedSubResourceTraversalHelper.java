package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalStateDto;
import io.github.natswarchuan.exception.custom.CyclicSubResourceException;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import io.github.natswarchuan.exception.custom.SubResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;

/**
 * Enterprise navigation engine for arbitrary-depth nested sub-resources.
 *
 * <p>Enables declarative exploration of any relationship depth without limits:
 * {@code GET /api/v1/{entities-1}/{id}/{entities-2}/{subId}/{entities-3}/{subId3}...}
 *
 * <p>Supports complete dynamic filtering, sorting, and pagination for 1-N and N-N collection associations.
 *
 * <p>Preserves strict adherence to zero-defect directives:
 * <ul>
 *   <li>100% public methods, zero private functions.</li>
 *   <li>Zero direct null checks, using {@link Objects}.</li>
 *   <li>Flat guard clauses only, max 1 boolean condition per if.</li>
 *   <li>Builder pattern over setters.</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class NestedSubResourceTraversalHelper {

  private final EntityManager entityManager;
  private final DynamicQueryParameterParserHelper queryParserHelper;
  private final SubResourceCollectionFilterHelper collectionFilterHelper;

  /**
   * Traverses and resolves arbitrary-depth nested sub-resources starting from a root entity.
   *
   * @param <E> root entity type
   * @param rootEntityClass class of the root entity
   * @param rootId UUIDv7 primary key of the root entity
   * @param request current HTTP request to extract wildcard traversal path
   * @param queryParams query parameters for pagination / filtering
   * @return {@link SubResourceTraversalResultDto} wrapping the resolved data and metadata
   */
  public <E> SubResourceTraversalResultDto traverseSubResources(
      final Class<E> rootEntityClass,
      final UUID rootId,
      final HttpServletRequest request,
      final Map<String, String> queryParams) {
    Objects.requireNonNull(rootEntityClass);
    Objects.requireNonNull(rootId);
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        rootEntityClass.getSimpleName()
    );

    final E rootEntity = entityManager.find(rootEntityClass, rootId);
    if (Objects.isNull(rootEntity)) {
      throw new ResourceNotFoundException(rootEntityClass.getSimpleName(), String.valueOf(rootId));
    }

    final String rawSubPath = extractWildcardPath(request, rootId);
    final List<String> segments = parsePathSegments(rawSubPath);
    if (segments.isEmpty()) {
      return buildDirectRootResult(rootEntityClass, rootId, rootEntity);
    }

    validateNoCyclicSubResource(rootEntityClass, segments, rawSubPath);

    final SubResourceTraversalStateDto state = resolvePathSegments(rootEntity, segments);
    applyCollectionFilteringIfApplicable(state, queryParams);

    final SubResourceTraversalResultDto result = buildFinalTraversalDto(
        rootEntityClass,
        rootId,
        rawSubPath,
        segments,
        state
    );

    log.info(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        rawSubPath
    );
    return result;
  }

  /**
   * Applies dynamic filter criteria, sorting, and pagination if target resolved to a collection.
   *
   * @param state intermediate traversal state
   * @param queryParams query parameters map
   */
  public void applyCollectionFilteringIfApplicable(
      final SubResourceTraversalStateDto state,
      final Map<String, String> queryParams) {
    if (!state.isCollection()) {
      return;
    }
    if (!(state.getCurrentTarget() instanceof Collection<?> col)) {
      return;
    }
    final int page = extractIntParam(queryParams, ApiEndpointConstant.PARAM_PAGE, CommonConstant.DEFAULT_PAGE_NUMBER);
    final int size = extractIntParam(queryParams, ApiEndpointConstant.PARAM_SIZE, CommonConstant.DEFAULT_PAGE_SIZE);
    final DynamicQueryRequestDto queryDto = queryParserHelper.parseQueryRequest(page, size, queryParams);
    final PageResponse<Object> paged = collectionFilterHelper.filterAndPaginateCollection(col, queryDto);
    state.setCurrentTarget(paged);
    state.setTotalElements((int) paged.getTotalElements());
  }

  /**
   * Extracts integer parameter from map safely with fallback default value.
   *
   * @param params parameters map
   * @param key parameter key
   * @param defaultVal default fallback value
   * @return parsed integer
   */
  public int extractIntParam(final Map<String, String> params, final String key, final int defaultVal) {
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
   * Extracts wildcard traversal sub-path from Spring MVC request attribute.
   *
   * @param request HTTP servlet request
   * @return extracted sub-path string
   */
  public String extractWildcardPath(final HttpServletRequest request, final UUID rootId) {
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
   * Trims leading and trailing slashes from path.
   *
   * @param path raw path
   * @return trimmed path
   */
  public String trimLeadingAndTrailingSlashes(final String path) {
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
   * Parses slash-delimited segments into a list of normalized tokens.
   *
   * @param rawSubPath raw sub-path
   * @return list of segments
   */
  public List<String> parsePathSegments(final String rawSubPath) {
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
   * Validates that sub-resource path segments do not repeat previously visited resource names.
   * Prevents cyclic recursion (e.g. /categories/1/products/2/categories/3/products/4) and StackOverflowError.
   *
   * @param rootEntityClass class of the root entity
   * @param segments list of path tokens
   * @param rawSubPath complete raw traversal path string for logging and error reporting
   */
  public void validateNoCyclicSubResource(
      final Class<?> rootEntityClass,
      final List<String> segments,
      final String rawSubPath) {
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
   * Checks whether a path token is an identifier (UUID string or all-numeric string).
   *
   * @param segment path token
   * @return true if token represents an identifier rather than a resource relationship name
   */
  public boolean isIdentifierSegment(final String segment) {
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
   * Checks whether a string consists entirely of decimal digits.
   *
   * @param str input string
   * @return true if string is non-empty and contains only digits
   */
  public boolean isAllDigits(final String str) {
    if (Objects.isNull(str)) {
      return false;
    }
    if (str.isEmpty()) {
      return false;
    }
    for (int i = 0; i < str.length(); i++) {
      if (!Character.isDigit(str.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /**
   * Normalizes a resource segment token into a unified lowercase singular token.
   * Strips hyphens, underscores, and plural suffixes ('ies', 'es', 's').
   *
   * @param token raw segment string
   * @return normalized lowercase singular resource name
   */
  public String normalizeResourceToken(final String token) {
    if (Objects.isNull(token)) {
      return CommonConstant.EMPTY_STRING;
    }
    String cleaned = token.replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING)
        .replace(CommonConstant.UNDERSCORE_SEPARATOR, CommonConstant.EMPTY_STRING)
        .trim()
        .toLowerCase();
    if (cleaned.endsWith(CommonConstant.PLURAL_IES_SUFFIX)) {
      return cleaned.substring(CommonConstant.ZERO, cleaned.length() - CommonConstant.THREE) + CommonConstant.SINGULAR_Y_SUFFIX;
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
   * Resolves path segments sequentially against current entity target.
   *
   * @param rootEntity starting root entity
   * @param segments list of path tokens
   * @return final traversal state
   */
  public SubResourceTraversalStateDto resolvePathSegments(final Object rootEntity, final List<String> segments) {
    Object current = rootEntity;
    boolean currentIsCollection = false;
    int currentTotalElements = CommonConstant.ONE;

    for (int i = 0; i < segments.size(); i++) {
      final String segment = segments.get(i);
      if (currentIsCollection) {
        current = resolveCollectionItemById(current, segment);
        currentIsCollection = false;
        currentTotalElements = CommonConstant.ONE;
      } else {
        final Object resolvedField = resolveEntityFieldOrAssociation(current, segment);
        if (resolvedField instanceof Collection<?> col) {
          current = col;
          currentIsCollection = true;
          currentTotalElements = col.size();
        } else {
          current = resolvedField;
          currentIsCollection = false;
          currentTotalElements = CommonConstant.ONE;
        }
      }
    }
    return SubResourceTraversalStateDto.builder()
        .currentTarget(current)
        .collection(currentIsCollection)
        .totalElements(currentTotalElements)
        .build();
  }

  /**
   * Resolves an attribute, relation, or collection on a single entity instance.
   *
   * @param target entity instance
   * @param segment attribute or entity name segment (e.g. "items", "customer", "orders")
   * @return resolved property value
   */
  public Object resolveEntityFieldOrAssociation(final Object target, final String segment) {
    if (Objects.isNull(target)) {
      throw new SubResourceNotFoundException(CommonConstant.LITERAL_NULL_TARGET, segment);
    }
    final String matchedProperty = findMatchingPropertyName(target.getClass(), segment);
    if (Objects.isNull(matchedProperty)) {
      throw new SubResourceNotFoundException(target.getClass().getSimpleName(), segment);
    }
    return PureJavaBeanAccessorHelper.getPropertyValue(target, matchedProperty);
  }

  /**
   * Matches URL segment against declared entity properties case-insensitively or via pluralization.
   *
   * @param targetClass entity class
   * @param segment URI segment (e.g. "order-items", "orderItems", "items")
   * @return matching property name, or null if not found
   */
  public String findMatchingPropertyName(final Class<?> targetClass, final String segment) {
    final String normalizedSegment =
        segment.replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING).toLowerCase();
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
   * @return true if field matches
   */
  public boolean isFieldMatchingSegment(
      final Field field, final String segment, final String normalizedSegment) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    final String name = field.getName();
    if (name.equalsIgnoreCase(segment)) {
      return true;
    }
    final String cleanName = name.toLowerCase();
    if (cleanName.equals(normalizedSegment)) {
      return true;
    }
    if (isSingularMatch(cleanName, normalizedSegment)) {
      return true;
    }
    return isSingularMatch(normalizedSegment, cleanName);
  }

  /**
   * Checks whether stripping a trailing 's' from pluralCandidate matches singularTarget.
   *
   * @param pluralCandidate candidate ending with 's'
   * @param singularTarget target string to compare
   * @return true if singularized candidate equals target
   */
  public boolean isSingularMatch(final String pluralCandidate, final String singularTarget) {
    if (!pluralCandidate.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      return false;
    }
    final String singular =
        pluralCandidate.substring(
            CommonConstant.ZERO, pluralCandidate.length() - CommonConstant.ONE);
    return singular.equals(singularTarget);
  }

  /**
   * Resolves a single item inside a collection matching the given identifier string.
   *
   * @param collectionTarget collection object
   * @param identifier ID string (UUID or code)
   * @return matched item entity
   */
  public Object resolveCollectionItemById(final Object collectionTarget, final String identifier) {
    if (Objects.isNull(collectionTarget)) {
      throw new SubResourceNotFoundException(CommonConstant.LITERAL_NULL_TARGET, identifier);
    }
    final Collection<?> collection = (Collection<?>) collectionTarget;
    for (final Object item : collection) {
      if (isItemMatchingIdentifier(item, identifier)) {
        return item;
      }
    }
    throw new SubResourceNotFoundException(collectionTarget.getClass().getSimpleName(), identifier);
  }

  /**
   * Checks whether target item entity matches the given identifier string.
   *
   * @param item entity instance
   * @param identifier string identifier
   * @return true if matches
   */
  public boolean isItemMatchingIdentifier(final Object item, final String identifier) {
    if (Objects.isNull(item)) {
      return false;
    }
    if (!PureJavaBeanAccessorHelper.isReadableProperty(item, CommonConstant.FIELD_ID)) {
      return false;
    }
    final Object idVal =
        PureJavaBeanAccessorHelper.getPropertyValue(item, CommonConstant.FIELD_ID);
    if (Objects.isNull(idVal)) {
      return false;
    }
    return String.valueOf(idVal).equalsIgnoreCase(identifier);
  }

  /**
   * Builds direct traversal result when sub-resource path is empty.
   *
   * @param rootEntityClass class of root entity
   * @param rootId root entity ID
   * @param rootEntity entity instance
   * @return traversal DTO
   */
  public SubResourceTraversalResultDto buildDirectRootResult(
      final Class<?> rootEntityClass,
      final UUID rootId,
      final Object rootEntity) {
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

  /**
   * Assembles final SubResourceTraversalResultDto with breadcrumb path hierarchy.
   *
   * @param rootEntityClass root class
   * @param rootId root ID
   * @param rawSubPath full sub-path
   * @param segments list of tokens
   * @param state resolved state
   * @return completed traversal DTO
   */
  public SubResourceTraversalResultDto buildFinalTraversalDto(
      final Class<?> rootEntityClass,
      final UUID rootId,
      final String rawSubPath,
      final List<String> segments,
      final SubResourceTraversalStateDto state) {
    final List<String> breadcrumbs = new ArrayList<>();
    breadcrumbs.add(rootEntityClass.getSimpleName());
    breadcrumbs.addAll(segments);

    return SubResourceTraversalResultDto.builder()
        .rootEntityId(String.valueOf(rootId))
        .rootEntityName(rootEntityClass.getSimpleName())
        .subResourcePath(rawSubPath)
        .traversalDepth(segments.size())
        .collection(state.isCollection())
        .totalElements(state.getTotalElements())
        .data(state.getCurrentTarget())
        .breadcrumbs(breadcrumbs)
        .evaluatedAt(Instant.now())
        .build();
  }
}
