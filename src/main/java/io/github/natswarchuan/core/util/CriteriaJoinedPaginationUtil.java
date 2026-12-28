package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.EntityBeanMergeUtil;
import io.github.natswarchuan.core.dto.EntityRuleCheckContextDto;
import io.github.natswarchuan.core.helper.DynamicCriteriaPredicateBuilderHelper;
import io.github.natswarchuan.exception.InvalidParameterException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.Bindable;
import jakarta.persistence.metamodel.PluralAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java two-step ID pagination helper eliminating PostgreSQL {@code DISTINCT + ORDER BY}
 * errors and Hibernate {@code HHH90003004} in-memory pagination when joins are present.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class CriteriaJoinedPaginationUtil {

  private CriteriaJoinedPaginationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns {@code true} when {@code root} carries any explicit join or fetch collection. */
  public static boolean hasAnyJoinOrFetch(final Root<?> root) {
    if (Objects.isNull(root)) {
      return false;
    }
    if (!root.getJoins().isEmpty()) {
      return true;
    }
    return !root.getFetches().isEmpty();
  }

  /** Rejects sorting along plural associations anywhere in the path ancestor chain with 400. */
  public static void assertNotPluralSortPath(final Path<?> sortPath, final String sortField) {
    Path<?> current = sortPath;
    while (Objects.nonNull(current)) {
      assertSinglePathNodeNotPlural(current, sortField);
      current = current.getParentPath();
    }
  }

  /** Rejects a single {@link Path} node whose metamodel attribute is plural or a collection. */
  public static void assertSinglePathNodeNotPlural(final Path<?> node, final String sortField) {
    final Bindable<?> model = node.getModel();
    if (model instanceof PluralAttribute<?, ?, ?>) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_SORT, sortField);
    }
    if (!(model instanceof Attribute<?, ?> attr)) {
      return;
    }
    if (attr.isCollection()) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_SORT, sortField);
    }
  }

  /** Extracts ordered distinct UUID page IDs from a tuple query result list. */
  public static List<UUID> extractOrderedDistinctIds(final List<Tuple> tuples) {
    final List<UUID> ids = new ArrayList<>(tuples.size());
    for (final Tuple tuple : tuples) {
      final Object idVal = tuple.get(CommonConstant.ZERO);
      if (!(idVal instanceof UUID uuid)) {
        continue;
      }
      if (!ids.contains(uuid)) {
        ids.add(uuid);
      }
    }
    return ids;
  }

  /** Reorders eagerly fetched entities to match the deterministic Step-1 UUID page ordering. */
  public static <E> List<E> restoreEntityOrderByIds(
      final List<UUID> orderedIds, final List<E> fetchedEntities) {
    if (orderedIds.isEmpty()) {
      return Collections.emptyList();
    }
    final Map<UUID, E> byId = new LinkedHashMap<>();
    for (final E entity : fetchedEntities) {
      final UUID id = extractEntityIdSafely(entity);
      if (Objects.nonNull(id)) {
        byId.putIfAbsent(id, entity);
      }
    }
    final List<E> ordered = new ArrayList<>(orderedIds.size());
    for (final UUID id : orderedIds) {
      final E matched = byId.get(id);
      if (Objects.nonNull(matched)) {
        ordered.add(matched);
      }
    }
    return ordered;
  }

  /** Reads entity UUID identifier via {@code BaseAuditEntity} contract when available. */
  public static UUID extractEntityIdSafely(final Object entity) {
    if (entity instanceof BaseAuditEntity baseEntity) {
      return baseEntity.getId();
    }
    return null;
  }

  /** Builds a deterministic {@code ORDER BY} pair appending UUID {@code id} tie-breaker. */
  public static List<Order> buildDistinctSortOrders(
      final CriteriaBuilder cb, final Root<?> root, final Order primaryOrder) {
    final List<Order> orders = new ArrayList<>(CommonConstant.TWO);
    orders.add(primaryOrder);
    orders.add(cb.asc(root.get(CommonConstant.FIELD_ID)));
    return orders;
  }

  /** Executes Step-2 eager {@code IN (:ids)} hydration preserving exact Step-1 row order. */
  public static <E> List<E> hydrateByOrderedIds(
      final EntityManager em, final Class<E> entityClass, final List<UUID> orderedIds) {
    return hydrateByOrderedIds(
        em,
        null,
        EntityRuleCheckContextDto.builder().entityClass(entityClass).target(orderedIds).build());
  }

  /**
   * Executes Step-2 eager {@code IN (:ids)} hydration while reapplying singular and {@code
   * ?expand=} join fetches from {@code predicateHelper}.
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E> List<E> hydrateByOrderedIds(
      final EntityManager em,
      final DynamicCriteriaPredicateBuilderHelper predicateHelper,
      final EntityRuleCheckContextDto ctx) {
    final List<UUID> orderedIds = (List<UUID>) ctx.getTarget();
    if (orderedIds.isEmpty()) {
      return Collections.emptyList();
    }
    final Class<E> entityClass = (Class<E>) ctx.getEntityClass();
    final CriteriaBuilder cb = em.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    reapplyEagerFetchesIfRequested(predicateHelper, root, ctx);
    final List<Predicate> where = new ArrayList<>();
    where.add(root.get(CommonConstant.FIELD_ID).in(orderedIds));
    cq.select(root).distinct(true).where(where.toArray(new Predicate[CommonConstant.ZERO]));
    final List<E> rows = em.createQuery(cq).getResultList();
    return restoreEntityOrderByIds(orderedIds, rows);
  }

  /** Reapplies eager join fetches on Step-2 hydration when permitted by query flags. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E> void reapplyEagerFetchesIfRequested(
      final DynamicCriteriaPredicateBuilderHelper predicateHelper,
      final Root<E> root,
      final EntityRuleCheckContextDto ctx) {
    if (Objects.isNull(predicateHelper)) {
      return;
    }
    final DynamicQueryRequestDto queryRequest = (DynamicQueryRequestDto) ctx.getSource();
    if (Objects.isNull(queryRequest)) {
      return;
    }
    if (queryRequest.isSkipEagerJoinFetches()) {
      return;
    }
    predicateHelper.applyEagerJoinFetches(root, (Class<E>) ctx.getEntityClass(), queryRequest);
  }

  /** Returns {@code true} when {@code request} requests pagination on a joined query. */
  public static boolean isOffsetBoundedRequest(
      final boolean applyPagination, final DynamicQueryRequestDto request) {
    if (!applyPagination) {
      return false;
    }
    return Objects.nonNull(request);
  }

  /** Rejects {@code afterCursorId} queries when {@code sort} is not the UUIDv7 {@code id} column. */
  public static void assertKeysetSortIsId(final String sortField) {
    if (Objects.isNull(sortField)) {
      return;
    }
    if (sortField.isBlank()) {
      return;
    }
    if (!CommonConstant.FIELD_ID.equalsIgnoreCase(sortField)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_SORT, sortField);
    }
  }

  /** Applies overflow-safe offset/limit bounds onto a Step-1 ID tuple query. */
  public static void applyTupleResultBounds(
      final TypedQuery<Tuple> tupleQuery, final DynamicQueryRequestDto queryRequest) {
    final int safeSize = EntityBeanMergeUtil.resolveSafePageSize(queryRequest.getSize());
    final long rawOffset =
        (long) Math.max(CommonConstant.ZERO, queryRequest.getPage()) * (long) safeSize;
    tupleQuery.setFirstResult((int) Math.min(rawOffset, Integer.MAX_VALUE));
    tupleQuery.setMaxResults(safeSize);
  }

  /** Runs Step-1 distinct ID+sort tuple pagination then Step-2 hydration restoring row order. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E> List<E> executeTwoStepJoinedPage(
      final EntityManager em,
      final DynamicCriteriaPredicateBuilderHelper predicateHelper,
      final EntityRuleCheckContextDto ctx) {
    final Class<E> entityClass = (Class<E>) ctx.getEntityClass();
    final DynamicQueryRequestDto queryRequest = (DynamicQueryRequestDto) ctx.getSource();
    final CriteriaBuilder cb = em.getCriteriaBuilder();
    final CriteriaQuery<Tuple> idQuery = cb.createTupleQuery();
    final Root<E> idRoot = idQuery.from(entityClass);
    final List<Predicate> idPredicates =
        predicateHelper.buildAllPredicates(cb, idRoot, queryRequest);
    final Order idOrder = predicateHelper.buildSortOrder(cb, idRoot, queryRequest);
    final Expression<?> sortExpr = idOrder.getExpression();
    if (sortExpr instanceof Path<?> sortPath) {
      assertNotPluralSortPath(sortPath, queryRequest.getSortField());
    }
    idQuery.multiselect(idRoot.get(CommonConstant.FIELD_ID), sortExpr)
        .distinct(true)
        .where(idPredicates.toArray(new Predicate[CommonConstant.ZERO]))
        .orderBy(buildDistinctSortOrders(cb, idRoot, idOrder));
    final TypedQuery<Tuple> tupleQuery = em.createQuery(idQuery);
    applyTupleResultBounds(tupleQuery, queryRequest);
    final List<UUID> pageIds = extractOrderedDistinctIds(tupleQuery.getResultList());
    return hydrateByOrderedIds(
        em,
        predicateHelper,
        EntityRuleCheckContextDto.builder()
            .entityClass(entityClass)
            .source(queryRequest)
            .target(pageIds)
            .build());
  }
}
