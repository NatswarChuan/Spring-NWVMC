package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.response.PageResponse;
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
    final int pageNumber = queryRequest.getPage();
    final int pageSize = queryRequest.getSize();
    int totalPages = 0;
    if (pageSize > 0) {
      totalPages = (int) Math.ceil((double) totalElements / (double) pageSize);
    }
    final String nextCursor = extractLastRecordCursorId(content);
    final boolean hasNext = (pageNumber + 1) < totalPages;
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

  /**
   * Fetches entity records matching dynamic filter criteria, honoring join-skip hints and
   * unpaged fetch safety ceilings.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query request
   * @param applyPagination flag indicating whether to apply pagination limits
   * @return the list of matching entity records
   */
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
    cq.select(root).where(predicates.toArray(new Predicate[CommonConstant.ZERO])).orderBy(order);
    final TypedQuery<E> typedQuery = entityManager.createQuery(cq);
    applyResultBounds(typedQuery, queryRequest, applyPagination);
    return new ArrayList<>(new LinkedHashSet<>(typedQuery.getResultList()));
  }

  /** Validates that keyset pagination uses only cursor-ordered {@code id} sorting. */
  public void validateKeysetSortField(final String sortField) {
    if (Objects.isNull(sortField)) {
      return;
    }
    if (sortField.isBlank()) {
      return;
    }
    if (!Objects.equals(sortField, CommonConstant.FIELD_ID)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_SORT, sortField);
    }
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
      final long rawOffset = (long) queryRequest.getPage() * (long) queryRequest.getSize();
      final long nonNegativeOffset = Math.max(CommonConstant.ZERO_LONG, rawOffset);
      final int safeOffset = (int) Math.min(nonNegativeOffset, Integer.MAX_VALUE);
      typedQuery.setFirstResult(safeOffset);
      typedQuery.setMaxResults(queryRequest.getSize());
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

  /**
   * Extracts the UUIDv7 cursor identifier from the last record in the list.
   *
   * @param <E> the entity type
   * @param records the list of records
   * @return the UUID string of the last record, or {@code null} if empty
   */
  public <E> String extractLastRecordCursorId(final List<E> records) {
    return EntityBeanMergeUtil.extractLastRecordCursorId(records);
  }

  /**
   * Copies non-null properties from a source object into a managed target entity while preserving
   * identity and creation timestamps.
   *
   * @param <E> the entity type
   * @param sourceEntity the source entity containing updated fields
   * @param targetEntity the managed target entity
   */
  public <E> void mergeNonNullProperties(final E sourceEntity, final E targetEntity) {
    EntityBeanMergeUtil.mergeNonNullProperties(sourceEntity, targetEntity);
  }

  /**
   * Resolves {@code @ManyToOne} / {@code @OneToOne} association payloads containing an existing ID
   * with a {@code null} {@code @Version} to managed JPA references via {@link
   * EntityManager#getReference}, preventing false Hibernate {@code TransientPropertyValueException}.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param payload entity payload prior to merge
   */
  public <E> void resolveSingularEntityReferences(final Class<E> entityClass, final E payload) {
    JpaAssociationReferenceUtil.resolveSingularEntityReferences(entityManager, entityClass, payload);
  }
}
