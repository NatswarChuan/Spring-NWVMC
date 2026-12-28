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
import io.github.natswarchuan.subresource.dto.SubResourceTraversalRequestDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalStateDto;
import io.github.natswarchuan.subresource.util.SubResourcePathParserUtil;
import io.github.natswarchuan.subresource.util.SubResourceSecurityGuardUtil;
import io.github.natswarchuan.subresource.util.SubResourceSegmentMatcherUtil;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise navigation engine for arbitrary-depth nested sub-resources.
 *
 * <p>Enables declarative exploration of any relationship depth without limits: {@code GET
 * /api/v1/{entities-1}/{id}/{entities-2}/{subId}/{entities-3}/{subId3}...}. Supports complete
 * dynamic filtering, sorting, and pagination for 1-N and N-N collection associations.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class NestedSubResourceTraversalHelper {

  private final EntityManager entityManager;
  private final DynamicQueryParameterParserHelper queryParserHelper;
  private final SubResourceCollectionFilterHelper collectionFilterHelper;
  private final SubResourceSecurityGuardHelper securityGuardHelper;

  /** Backward-compatible constructor for isolated unit tests without security guard injection. */
  public NestedSubResourceTraversalHelper(
      final EntityManager entityManager,
      final DynamicQueryParameterParserHelper queryParserHelper,
      final SubResourceCollectionFilterHelper collectionFilterHelper) {
    this(entityManager, queryParserHelper, collectionFilterHelper, null);
  }

  /** Primary DI constructor enforcing transactional boundaries, RBAC, tenancy, RLS, and masking. */
  public NestedSubResourceTraversalHelper(
      final EntityManager entityManager,
      final DynamicQueryParameterParserHelper queryParserHelper,
      final SubResourceCollectionFilterHelper collectionFilterHelper,
      final SubResourceSecurityGuardHelper securityGuardHelper) {
    this.entityManager = entityManager;
    this.queryParserHelper = queryParserHelper;
    this.collectionFilterHelper = collectionFilterHelper;
    this.securityGuardHelper = securityGuardHelper;
  }

  /**
   * Traverses and resolves arbitrary-depth nested sub-resources starting from a root entity.
   *
   * @param <E> root entity type
   * @param requestDto traversal request descriptor carrying root entity, ID, request, and params
   * @return {@link SubResourceTraversalResultDto} wrapping resolved data and breadcrumb metadata
   */
  public <E> SubResourceTraversalResultDto traverseSubResources(
      final SubResourceTraversalRequestDto<E> requestDto) {
    Objects.requireNonNull(requestDto.getRootEntityClass());
    Objects.requireNonNull(requestDto.getRootId());
    if (Objects.nonNull(this.securityGuardHelper)) {
      return this.securityGuardHelper.executeInsideTransaction(
          () -> executeTraversalCore(requestDto));
    }
    return executeTraversalCore(requestDto);
  }

  /** Executes core root lookup, security validation, segment traversal, and detached masking. */
  public <E> SubResourceTraversalResultDto executeTraversalCore(
      final SubResourceTraversalRequestDto<E> requestDto) {
    final Class<E> rootEntityClass = requestDto.getRootEntityClass();
    final UUID rootId = requestDto.getRootId();
    log.info(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_NAVIGATE_SUB_RESOURCES, rootEntityClass.getSimpleName());
    final E rootEntity = entityManager.find(rootEntityClass, rootId);
    if (Objects.isNull(rootEntity)) {
      throw new ResourceNotFoundException(rootEntityClass.getSimpleName(), String.valueOf(rootId));
    }
    assertRootEntityGuard(rootEntityClass, rootEntity, String.valueOf(rootId));
    final String rawSubPath = SubResourcePathParserUtil.extractWildcardPath(requestDto.getRequest(), rootId);
    final List<String> segments = SubResourcePathParserUtil.parsePathSegments(rawSubPath);
    if (segments.isEmpty()) {
      final SubResourceTraversalResultDto rootDto =
          SubResourcePathParserUtil.buildDirectRootResult(rootEntityClass, rootId, rootEntity);
      rootDto.setData(applyMaskingIfWired(rootDto.getData()));
      return rootDto;
    }
    SubResourceSecurityGuardUtil.assertDepthWithinLimit(segments.size());
    SubResourceSegmentMatcherUtil.validateNoCyclicSubResource(rootEntityClass, segments, rawSubPath);
    final SubResourceTraversalStateDto state = resolvePathSegments(rootEntity, segments);
    applyCollectionFilteringIfApplicable(state, requestDto.getQueryParams());
    final SubResourceTraversalResultDto metadata = SubResourceTraversalResultDto.builder()
        .rootEntityId(String.valueOf(rootId)).rootEntityName(rootEntityClass.getSimpleName())
        .subResourcePath(rawSubPath).traversalDepth(segments.size())
        .breadcrumbs(SubResourcePathParserUtil.buildBreadcrumbs(rootEntityClass, segments)).build();
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, LogConstant.OP_NAVIGATE_SUB_RESOURCES, rawSubPath);
    return SubResourcePathParserUtil.buildCompletedTraversalResult(metadata, state, applyMaskingIfWired(state.getCurrentTarget()));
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
    if (Objects.nonNull(this.securityGuardHelper)) {
      this.securityGuardHelper.assertCollectionQueryReadable(col, queryDto);
    }
    final PageResponse<?> paged =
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
      assertChildGuardIfWired(matched, segment);
      return SubResourceTraversalStateDto.builder()
          .currentTarget(matched)
          .collection(false)
          .totalElements(CommonConstant.ONE)
          .build();
    }
    final Object resolvedField =
        resolveEntityFieldOrAssociation(state.getCurrentTarget(), segment);
    if (resolvedField instanceof Collection<?> col) {
      return buildCollectionSegmentState(state.getCurrentTarget(), col, segment);
    }
    assertChildGuardIfWired(resolvedField, segment);
    return SubResourceTraversalStateDto.builder()
        .currentTarget(resolvedField)
        .collection(false)
        .totalElements(CommonConstant.ONE)
        .build();
  }

  /** Builds traversal state for a collection segment after active-filtering and ACL checks. */
  public SubResourceTraversalStateDto buildCollectionSegmentState(
      final Object parent, final Collection<?> col, final String segment) {
    final List<Object> activeItems = SubResourceSecurityGuardUtil.filterActiveElements(col);
    SubResourceSecurityGuardUtil.assertCollectionSizeWithinLimit(activeItems.size());
    if (activeItems.isEmpty()) {
      assertEmptyCollectionGuardIfWired(parent, segment);
    }
    assertChildGuardIfWired(activeItems, segment);
    return SubResourceTraversalStateDto.builder()
        .currentTarget(activeItems)
        .collection(true)
        .totalElements(activeItems.size())
        .build();
  }

  /** Evaluates root soft-delete and RBAC/tenancy/RLS guards. */
  public void assertRootEntityGuard(final Class<?> rootClass, final Object rootEntity, final String idText) {
    if (Objects.nonNull(this.securityGuardHelper)) {
      this.securityGuardHelper.assertRootEntityAccess(rootClass, rootEntity, idText);
      return;
    }
    if (SubResourceSecurityGuardUtil.isSoftDeletedEntity(rootEntity)) {
      throw new ResourceNotFoundException(rootClass.getSimpleName(), idText);
    }
  }
  /** Evaluates child entity security when {@link SubResourceSecurityGuardHelper} is active. */
  public void assertChildGuardIfWired(final Object candidate, final String segment) {
    if (Objects.nonNull(this.securityGuardHelper)) {
      this.securityGuardHelper.assertChildAccessIfApplicable(candidate, segment);
    }
  }
  /** Evaluates generic collection element security even when the resolved list is empty. */
  public void assertEmptyCollectionGuardIfWired(final Object parent, final String segment) {
    if (Objects.nonNull(this.securityGuardHelper)) {
      this.securityGuardHelper.assertEmptyCollectionReadable(parent, segment);
    }
  }
  /** Applies detached {@code @FieldSecurity} response masking when security guard is wired. */
  public Object applyMaskingIfWired(final Object payload) {
    if (Objects.isNull(this.securityGuardHelper)) {
      return payload;
    }
    return this.securityGuardHelper.applyDetachedMasking(payload);
  }
  /** Resolves an association field on a single entity while rejecting scalar attributes. */
  public Object resolveEntityFieldOrAssociation(final Object target, final String segment) {
    if (Objects.isNull(target)) {
      throw new SubResourceNotFoundException(CommonConstant.LITERAL_NULL_TARGET, segment);
    }
    final String matchedProperty =
        SubResourceSegmentMatcherUtil.findMatchingPropertyName(target.getClass(), segment);
    if (Objects.isNull(matchedProperty)) {
      throw new SubResourceNotFoundException(target.getClass().getSimpleName(), segment);
    }
    SubResourceSecurityGuardUtil.assertTraversableAssociation(target, matchedProperty);
    return PureJavaBeanAccessorUtil.getPropertyValue(target, matchedProperty);
  }

  /** Resolves a single element inside a collection matching the given identifier string. */
  public Object resolveCollectionItemById(final Object collectionTarget, final String identifier) {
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
