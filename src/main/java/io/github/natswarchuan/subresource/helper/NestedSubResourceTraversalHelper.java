package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalStateDto;
import io.github.natswarchuan.subresource.util.SubResourcePathParserUtil;
import io.github.natswarchuan.subresource.util.SubResourceSegmentMatcherUtil;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise navigation engine for arbitrary-depth nested sub-resources.
 *
 * <p>Enables declarative exploration of any relationship depth without limits: {@code GET
 * /api/v1/{entities-1}/{id}/{entities-2}/{subId}/{entities-3}/{subId3}...}. Supports complete
 * dynamic filtering, sorting, and pagination for 1-N and N-N collection associations.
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
   * @param queryParams query parameters for pagination and filtering
   * @return {@link SubResourceTraversalResultDto} wrapping resolved data and breadcrumb metadata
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
        rootEntityClass.getSimpleName());

    final E rootEntity = entityManager.find(rootEntityClass, rootId);
    if (Objects.isNull(rootEntity)) {
      throw new ResourceNotFoundException(rootEntityClass.getSimpleName(), String.valueOf(rootId));
    }

    final String rawSubPath = SubResourcePathParserUtil.extractWildcardPath(request, rootId);
    final List<String> segments = SubResourcePathParserUtil.parsePathSegments(rawSubPath);
    if (segments.isEmpty()) {
      return SubResourcePathParserUtil.buildDirectRootResult(rootEntityClass, rootId, rootEntity);
    }

    SubResourceSegmentMatcherUtil.validateNoCyclicSubResource(
        rootEntityClass, segments, rawSubPath);
    final SubResourceTraversalStateDto state = resolvePathSegments(rootEntity, segments);
    applyCollectionFilteringIfApplicable(state, queryParams);

    log.info(
        LogConstant.FINISH_METHOD_WITH_RESULT, LogConstant.OP_NAVIGATE_SUB_RESOURCES, rawSubPath);
    return SubResourceTraversalResultDto.builder()
        .rootEntityId(String.valueOf(rootId))
        .rootEntityName(rootEntityClass.getSimpleName())
        .subResourcePath(rawSubPath)
        .traversalDepth(segments.size())
        .collection(state.isCollection())
        .totalElements(state.getTotalElements())
        .data(state.getCurrentTarget())
        .breadcrumbs(SubResourcePathParserUtil.buildBreadcrumbs(rootEntityClass, segments))
        .evaluatedAt(Instant.now())
        .build();
  }

  /**
   * Applies dynamic filter criteria, sorting, and pagination when target resolves to a collection.
   *
   * @param state intermediate traversal state
   * @param queryParams query parameters map
   */
  public void applyCollectionFilteringIfApplicable(
      final SubResourceTraversalStateDto state, final Map<String, String> queryParams) {
    if (!state.isCollection()) {
      return;
    }
    if (!(state.getCurrentTarget() instanceof Collection<?> col)) {
      return;
    }
    final int page =
        SubResourcePathParserUtil.extractIntParam(
            queryParams, ApiEndpointConstant.PARAM_PAGE, CommonConstant.DEFAULT_PAGE_NUMBER);
    final int size =
        SubResourcePathParserUtil.extractIntParam(
            queryParams, ApiEndpointConstant.PARAM_SIZE, CommonConstant.DEFAULT_PAGE_SIZE);
    final DynamicQueryRequestDto queryDto =
        queryParserHelper.parseQueryRequest(page, size, queryParams);
    final PageResponse<Object> paged =
        collectionFilterHelper.filterAndPaginateCollection(col, queryDto);
    state.setCurrentTarget(paged);
    state.setTotalElements((int) paged.getTotalElements());
  }

  /**
   * Resolves path segments sequentially against the starting root entity.
   *
   * @param rootEntity starting root entity
   * @param segments list of path tokens
   * @return resolved final traversal state
   */
  public SubResourceTraversalStateDto resolvePathSegments(
      final Object rootEntity, final List<String> segments) {
    SubResourceTraversalStateDto state =
        SubResourceTraversalStateDto.builder()
            .currentTarget(rootEntity)
            .collection(false)
            .totalElements(CommonConstant.ONE)
            .build();
    for (final String segment : segments) {
      state = advanceTraversalSegment(state, segment);
    }
    return state;
  }

  /**
   * Advances sub-resource traversal by a single URI segment.
   *
   * @param state current traversal state
   * @param segment next path segment token
   * @return next traversal state
   */
  public SubResourceTraversalStateDto advanceTraversalSegment(
      final SubResourceTraversalStateDto state, final String segment) {
    if (state.isCollection()) {
      final Object matched = resolveCollectionItemById(state.getCurrentTarget(), segment);
      return SubResourceTraversalStateDto.builder()
          .currentTarget(matched)
          .collection(false)
          .totalElements(CommonConstant.ONE)
          .build();
    }
    final Object resolvedField =
        resolveEntityFieldOrAssociation(state.getCurrentTarget(), segment);
    if (resolvedField instanceof Collection<?> col) {
      return SubResourceTraversalStateDto.builder()
          .currentTarget(col)
          .collection(true)
          .totalElements(col.size())
          .build();
    }
    return SubResourceTraversalStateDto.builder()
        .currentTarget(resolvedField)
        .collection(false)
        .totalElements(CommonConstant.ONE)
        .build();
  }

  /**
   * Resolves an attribute, singular association, or collection field on a single entity instance.
   *
   * @param target entity instance
   * @param segment attribute or relation name segment
   * @return resolved property value
   */
  public Object resolveEntityFieldOrAssociation(final Object target, final String segment) {
    if (Objects.isNull(target)) {
      throw new SubResourceNotFoundException(CommonConstant.LITERAL_NULL_TARGET, segment);
    }
    final String matchedProperty =
        SubResourceSegmentMatcherUtil.findMatchingPropertyName(target.getClass(), segment);
    if (Objects.isNull(matchedProperty)) {
      throw new SubResourceNotFoundException(target.getClass().getSimpleName(), segment);
    }
    return PureJavaBeanAccessorUtil.getPropertyValue(target, matchedProperty);
  }

  /**
   * Resolves a single element inside a collection matching the given identifier string.
   *
   * @param collectionTarget collection object
   * @param identifier ID string (UUID or code)
   * @return matched element entity
   */
  public Object resolveCollectionItemById(
      final Object collectionTarget, final String identifier) {
    if (Objects.isNull(collectionTarget)) {
      throw new SubResourceNotFoundException(CommonConstant.LITERAL_NULL_TARGET, identifier);
    }
    final Collection<?> collection = (Collection<?>) collectionTarget;
    for (final Object item : collection) {
      if (SubResourceSegmentMatcherUtil.isItemMatchingIdentifier(item, identifier)) {
        return item;
      }
    }
    throw new SubResourceNotFoundException(
        collectionTarget.getClass().getSimpleName(), identifier);
  }
}
