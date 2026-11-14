package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;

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
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_PAGED_QUERY,
        entityClass.getSimpleName(),
        queryRequest.getPage()
    );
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
        .content(content)
        .pageNumber(pageNumber)
        .pageSize(pageSize)
        .totalElements(totalElements)
        .totalPages(totalPages)
        .hasNext(hasNext)
        .nextCursorId(nextCursor)
        .build();
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_PAGED_QUERY,
        entityClass.getSimpleName()
    );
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
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_KEYSET_QUERY,
        entityClass.getSimpleName(),
        queryRequest.getAfterCursorId()
    );
    final DynamicQueryRequestDto keysetRequest = queryRequest.toBuilder()
        .page(CommonConstant.ZERO)
        .sortField(CommonConstant.FIELD_ID)
        .sortDirection(CommonConstant.SORT_ASC)
        .build();
    final List<E> records = fetchMatchingRecords(entityClass, keysetRequest, true);
    final String nextCursor = extractLastRecordCursorId(records);
    final boolean hasNext = records.size() >= keysetRequest.getSize();
    final PageResponse<E> response = PageResponse.<E>builder()
        .content(records)
        .pageNumber(CommonConstant.ZERO)
        .pageSize(keysetRequest.getSize())
        .totalElements(records.size())
        .totalPages(CommonConstant.ONE)
        .hasNext(hasNext)
        .nextCursorId(nextCursor)
        .build();
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_KEYSET_QUERY,
        entityClass.getSimpleName()
    );
    return response;
  }

  /**
   * Fetches entity records matching dynamic filter criteria using {@code LEFT JOIN FETCH}.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query request
   * @param applyPagination flag indicating whether to apply pagination limits
   * @return the list of eagerly fetched entity records
   */
  public <E> List<E> fetchMatchingRecords(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest,
      final boolean applyPagination) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    predicateBuilderHelper.applyEagerJoinFetches(root, entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(
        cb,
        root,
        queryRequest
    );
    final Order order = predicateBuilderHelper.buildSortOrder(cb, root, queryRequest);
    cq.select(root)
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO]))
        .orderBy(order);
    final TypedQuery<E> typedQuery = entityManager.createQuery(cq);
    if (applyPagination) {
      final int offset = queryRequest.getPage() * queryRequest.getSize();
      typedQuery.setFirstResult(offset);
      typedQuery.setMaxResults(queryRequest.getSize());
    }
    return new ArrayList<>(new LinkedHashSet<>(typedQuery.getResultList()));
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
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    predicateBuilderHelper.applyEagerJoinFetches(root, entityClass);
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
    if (Objects.isNull(records)) {
      return null;
    }
    if (records.isEmpty()) {
      return null;
    }
    final E lastElement = records.get(records.size() - CommonConstant.ONE);
    if (lastElement instanceof BaseAuditEntity auditEntity) {
      return extractUuidString(auditEntity.getId());
    }
    return null;
  }

  /**
   * Converts a {@link UUID} object to a string safely handling nulls.
   *
   * @param uuid the UUID object
   * @return the UUID string representation, or {@code null}
   */
  public String extractUuidString(final UUID uuid) {
    if (Objects.isNull(uuid)) {
      return null;
    }
    return uuid.toString();
  }

  /**
   * Copies non-null properties from a source object into a managed target entity while preserving identity and creation timestamps.
   *
   * @param <E> the entity type
   * @param sourceEntity the source entity containing updated fields
   * @param targetEntity the managed target entity
   */
  public <E> void mergeNonNullProperties(final E sourceEntity, final E targetEntity) {
    if (Objects.isNull(sourceEntity)) {
      return;
    }
    if (Objects.isNull(targetEntity)) {
      return;
    }
    for (final PropertyDescriptor descriptor :
        ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(sourceEntity.getClass())) {
      copySinglePropertyIfEligible(descriptor.getName(), sourceEntity, targetEntity);
    }
  }

  /**
   * Checks and copies a single non-null property from source to target.
   *
   * @param propName the JavaBean property name
   * @param source the source object
   * @param target the target object
   */
  public void copySinglePropertyIfEligible(
      final String propName,
      final Object source,
      final Object target) {
    if (isImmutableSystemProperty(propName)) {
      return;
    }
    if (!PureJavaBeanAccessorHelper.isReadableProperty(source, propName)) {
      return;
    }
    if (!PureJavaBeanAccessorHelper.isWritableProperty(target, propName)) {
      return;
    }
    final Object val = PureJavaBeanAccessorHelper.getPropertyValue(source, propName);
    if (Objects.nonNull(val)) {
      PureJavaBeanAccessorHelper.setPropertyValue(target, propName, val);
    }
  }

  /**
   * Checks whether a property name represents an immutable system attribute.
   *
   * @param propertyName the attribute name
   * @return {@code true} if the property is class, id, deleted, or createdAt
   */
  public boolean isImmutableSystemProperty(final String propertyName) {
    if (Objects.equals(propertyName, CommonConstant.PROPERTY_CLASS)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_ID)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_DELETED)) {
      return true;
    }
    return Objects.equals(propertyName, CommonConstant.FIELD_CREATED_AT);
  }
}
