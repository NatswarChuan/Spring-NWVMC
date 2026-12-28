package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.common.dto.CriteriaOpContextDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.CriteriaQueryDeterministicOrderUtil;
import io.github.natswarchuan.common.util.EntityBeanMergeUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.JpaAssociationReferenceUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper executing dynamic JPA queries and persistence operations via {@link EntityManager}.
 *
 * <p>Guarantees intentional eager-loading to prevent N+1 queries and supports high-throughput
 * keyset pagination using UUIDv7 cursors.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicJpaExecutionHelper {

  private final EntityManager entityManager;
  private final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;

  /**
   * Executes standard offset-based pagination queries with eager fetching of singular associations.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query request containing filter, sort, and pagination parameters
   * @return the {@link PageResponse} containing the paginated content and metadata
   */
  public <E> PageResponse<E> executePagedQuery(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    log.info(
        LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXECUTE_PAGED_QUERY,
        entityClass.getSimpleName(), queryRequest.getPage());
    final List<E> content = fetchMatchingRecords(entityClass, queryRequest, true);
    final long totalElements = executeCountQuery(entityClass, queryRequest);
    final int pageNumber = Math.max(CommonConstant.ZERO, queryRequest.getPage());
    final int pageSize = EntityBeanMergeUtil.resolveSafePageSize(queryRequest.getSize());
    int totalPages = CommonConstant.ZERO;
    if (pageSize > CommonConstant.ZERO) {
      totalPages = (int) Math.ceil((double) totalElements / (double) pageSize);
    }
    final String nextCursor = extractLastRecordCursorId(content);
    final boolean hasNext = (pageNumber + CommonConstant.ONE) < totalPages;
    final PageResponse<E> response = PageResponse.<E>builder()
        .content(content).pageNumber(pageNumber).pageSize(pageSize)
        .totalElements(totalElements).totalPages(totalPages)
        .hasNext(hasNext).nextCursorId(nextCursor).build();
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXECUTE_PAGED_QUERY, entityClass.getSimpleName());
    return response;
  }

  /**
   * Executes high-performance O(1) keyset pagination driven by a UUIDv7 cursor.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query request containing {@code afterCursorId}
   * @return the {@link PageResponse} containing the keyset paginated slice and next cursor
   */
  public <E> PageResponse<E> executeKeysetQuery(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    log.info(
        LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXECUTE_KEYSET_QUERY,
        entityClass.getSimpleName(), queryRequest.getAfterCursorId());
    validateKeysetSortField(queryRequest.getSortField());
    final int requestedSize = EntityBeanMergeUtil.resolveSafePageSize(queryRequest.getSize());
    final String effectiveDirection =
        EntityBeanMergeUtil.resolveKeysetDirection(queryRequest.getSortDirection());
    final DynamicQueryRequestDto probeRequest = queryRequest.toBuilder()
        .page(CommonConstant.ZERO).size(requestedSize + CommonConstant.ONE)
        .sortField(CommonConstant.FIELD_ID)
        .sortDirection(effectiveDirection).build();
    final List<E> fetched = fetchMatchingRecords(entityClass, probeRequest, true);
    final boolean hasNext = fetched.size() > requestedSize;
    final List<E> pageSlice = EntityBeanMergeUtil.sliceToPageSize(fetched, requestedSize, hasNext);
    final PageResponse<E> response = PageResponse.<E>builder()
        .content(pageSlice).pageNumber(CommonConstant.ZERO).pageSize(requestedSize)
        .totalElements(pageSlice.size()).totalPages(CommonConstant.ONE)
        .hasNext(hasNext).nextCursorId(extractLastRecordCursorId(pageSlice)).build();
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXECUTE_KEYSET_QUERY, entityClass.getSimpleName());
    return response;
  }

  /** Flushes pending state and clears the persistence context between keyset export pages. */
  public void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }

  /** Fetches entity records matching dynamic filter criteria with two-step joined pagination. */
  public <E> List<E> fetchMatchingRecords(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final boolean applyPagination) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    if (!queryRequest.isSkipEagerJoinFetches()) {
      predicateBuilderHelper.applyEagerJoinFetches(root, entityClass, queryRequest);
    }
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(cb, root, queryRequest);
    final Order order = predicateBuilderHelper.buildSortOrder(cb, root, queryRequest);
    if (io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.isOffsetBoundedRequest(
        applyPagination, queryRequest)) {
      if (io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.hasAnyJoinOrFetch(root)) {
        return executeTwoStepJoinedPage(entityClass, queryRequest, order);
      }
    }
    CriteriaQueryDeterministicOrderUtil.applyDistinctIfJoined(cq, root);
    cq.select(root).where(predicates.toArray(new Predicate[CommonConstant.ZERO])).orderBy(
        CriteriaQueryDeterministicOrderUtil.buildOrderListWithIdTieBreaker(
            CriteriaOpContextDto.builder()
                .criteriaBuilder(cb).root(root).queryRequest(queryRequest).primaryOrder(order).build()));
    final TypedQuery<E> typedQuery = entityManager.createQuery(cq);
    applyResultBounds(typedQuery, queryRequest, applyPagination);
    return new ArrayList<>(new LinkedHashSet<>(typedQuery.getResultList()));
  }

  /** Runs Step-1 distinct ID+sort tuple pagination then Step-2 hydration restoring row order. */
  public <E> List<E> executeTwoStepJoinedPage(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final Order ignoredOrder) {
    return io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.executeTwoStepJoinedPage(
        entityManager,
        predicateBuilderHelper,
        io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
            .entityClass(entityClass).source(queryRequest).build());
  }

  /** Applies overflow-safe offset/limit bounds onto a Step-1 ID tuple query. */
  public void applyTupleResultBounds(
      final TypedQuery<jakarta.persistence.Tuple> tupleQuery,
      final DynamicQueryRequestDto queryRequest) {
    io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.applyTupleResultBounds(
        tupleQuery, queryRequest);
  }

  /** Validates that keyset pagination uses only cursor-ordered {@code id} sorting. */
  public void validateKeysetSortField(final String sortField) {
    io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.assertKeysetSortIsId(sortField);
  }

  /**
   * Applies overflow-safe offset/limit bounds for paginated queries or safe max ceilings for unpaged fetches.
   *
   * @param <E> entity type
   * @param typedQuery target JPA query
   * @param queryRequest incoming query specification
   * @param applyPagination whether offset pagination is requested
   */
  public <E> void applyResultBounds(
      final TypedQuery<E> typedQuery,
      final DynamicQueryRequestDto queryRequest,
      final boolean applyPagination) {
    if (applyPagination) {
      final int safeSize = EntityBeanMergeUtil.resolveSafePageSize(queryRequest.getSize());
      final long rawOffset =
          (long) Math.max(CommonConstant.ZERO, queryRequest.getPage()) * (long) safeSize;
      final int safeOffset = (int) Math.min(rawOffset, Integer.MAX_VALUE);
      typedQuery.setFirstResult(safeOffset);
      typedQuery.setMaxResults(safeSize);
      return;
    }
    if (queryRequest.getSize() == CommonConstant.ONE) {
      typedQuery.setMaxResults(CommonConstant.ONE);
      return;
    }
    if (queryRequest.getSize() == CommonConstant.TWO) {
      typedQuery.setMaxResults(CommonConstant.TWO);
      return;
    }
    final int configuredLimit = resolveConfiguredUnpagedCeiling();
    typedQuery.setMaxResults(configuredLimit);
  }

  /**
   * Resolves the unpaged fetch safety limit from injected helper configuration.
   *
   * @return positive unpaged row cap
   */
  public int resolveConfiguredUnpagedCeiling() {
    final int resolved = predicateBuilderHelper.resolveMaxUnpagedFetchLimit();
    if (resolved < QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      return QueryGuardrailConstant.DEFAULT_MAX_UNPAGED_FETCH_LIMIT;
    }
    return resolved;
  }

  /**
   * Executes a count query ({@code SELECT COUNT(DISTINCT e)}) for records matching dynamic filters.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query request
   * @return the total number of matching records
   */
  public <E> long executeCountQuery(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
    final Root<E> root = countQuery.from(entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(
        cb,
        root,
        queryRequest
    );
    countQuery.select(cb.countDistinct(root))
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO]));
    final Long count = entityManager.createQuery(countQuery).getSingleResult();
    if (Objects.isNull(count)) {
      return CommonConstant.ZERO;
    }
    return count;
  }

  /**
   * Retrieves an entity by its UUIDv7 primary key with eagerly fetched singular associations.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @return an {@link Optional} containing the entity if found and not deleted
   */
  public <E> Optional<E> findByIdWithEagerRelations(final Class<E> entityClass, final UUID id) {
    return findByIdWithEagerRelations(entityClass, id, Collections.emptyList());
  }

  /** Looks up an entity by primary key including soft-deleted rows via persistence identity. */
  public <E> Optional<E> findRawByIdIncludingSoftDeleted(
      final Class<E> entityClass, final UUID id) {
    return Optional.ofNullable(entityManager.find(entityClass, id));
  }

  /** Retrieves an entity by UUIDv7 primary key honoring optional {@code ?expand=} relations. */
  public <E> Optional<E> findByIdWithEagerRelations(
      final Class<E> entityClass, final UUID id, final List<String> expandRelations) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    final DynamicQueryRequestDto expandRequest =
        DynamicQueryRequestDto.builder().expandRelations(expandRelations).build();
    predicateBuilderHelper.applyEagerJoinFetches(root, entityClass, expandRequest);
    final List<Predicate> predicates = new ArrayList<>();
    predicates.add(cb.equal(root.get(CommonConstant.FIELD_ID), id));
    if (BaseAuditEntity.class.isAssignableFrom(entityClass)) {
      predicates.add(cb.isFalse(root.get(CommonConstant.FIELD_DELETED)));
    }
    cq.select(root)
        .distinct(true)
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO]));
    final List<E> results = entityManager.createQuery(cq).getResultList();
    if (results.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(results.get(CommonConstant.ZERO));
  }

  /** Extracts UUIDv7 cursor string from the trailing list element. */
  public <E> String extractLastRecordCursorId(final List<E> records) {
    return EntityBeanMergeUtil.extractLastRecordCursorId(records);
  }

  /** Merges non-null update properties while guarding immutable identity and audit attributes. */
  public <E> void mergeNonNullProperties(final E sourceEntity, final E targetEntity) {
    EntityBeanMergeUtil.mergeNonNullProperties(sourceEntity, targetEntity);
  }

  /** Resolves singular JPA references with null versions via {@link EntityManager#getReference}. */
  public <E> void resolveSingularEntityReferences(final Class<E> entityClass, final E payload) {
    JpaAssociationReferenceUtil.resolveSingularEntityReferences(entityManager, entityClass, payload);
  }
}
