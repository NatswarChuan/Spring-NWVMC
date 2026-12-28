package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.BatchCopyConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.dto.DetachedCopyStateDto;
import io.github.natswarchuan.module.security.dto.FieldCopyContextDto;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Detached deep-copy utility for outbound response field masking.
 *
 * <p>Clones entities, DTOs, {@link PageResponse}, lists, sets, and maps into fresh detached objects
 * before {@code @FieldSecurity} redaction runs, guarding bidirectional JPA cycles with an {@link
 * java.util.IdentityHashMap} and checking {@code PersistenceUtil#isLoaded} so unloaded lazy proxies
 * are never initialized and Hibernate dirty-checking never flushes masked strings back to storage.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class FieldDetachedCopyUtil {

  private FieldDetachedCopyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Produces a detached copy of {@code source} safe for in-memory {@code @FieldSecurity} redaction.
   *
   * @param <T> response graph type
   * @param source managed or detached entity/DTO/container
   * @return detached copy preserving loaded attributes
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T createDetachedCopy(final T source) {
    if (Objects.isNull(source)) {
      return null;
    }
    return (T) copyGraphNode(source, new DetachedCopyStateDto());
  }

  /** Recursively clones a graph node while preventing cycles, deep recursion, and lazy init. */
  public static Object copyGraphNode(final Object source, final DetachedCopyStateDto state) {
    if (Objects.isNull(source)) {
      return null;
    }
    if (state.getDepth() >= BatchCopyConstant.MAX_DETACHED_COPY_DEPTH) {
      return null;
    }
    if (isImmutableOrScalar(source)) {
      return source;
    }
    final Object dateClone = cloneJdkDateIfApplicable(source);
    if (Objects.nonNull(dateClone)) {
      return dateClone;
    }
    if (!state.getPersistenceUtil().isLoaded(source)) {
      return null;
    }
    final Object existingCopy = state.getVisited().get(source);
    if (Objects.nonNull(existingCopy)) {
      return existingCopy;
    }
    state.enterNode();
    try {
      return copyCompositeNode(source, state);
    } finally {
      state.exitNode();
    }
  }

  /** Clones mutable JDK {@link Date} subclasses without JPMS-restricted field reflection. */
  public static Object cloneJdkDateIfApplicable(final Object source) {
    if (source instanceof java.sql.Timestamp ts) {
      final java.sql.Timestamp copy = new java.sql.Timestamp(ts.getTime());
      copy.setNanos(ts.getNanos());
      return copy;
    }
    if (source instanceof java.sql.Date sqlDate) {
      return new java.sql.Date(sqlDate.getTime());
    }
    if (source instanceof java.sql.Time sqlTime) {
      return new java.sql.Time(sqlTime.getTime());
    }
    if (source instanceof Date utilDate) {
      return new Date(utilDate.getTime());
    }
    return null;
  }

  /** Dispatches copying for arrays, PageResponse, collections, maps, records, and POJOs. */
  public static Object copyCompositeNode(final Object source, final DetachedCopyStateDto state) {
    if (source.getClass().isArray()) {
      return copyArray(source, state);
    }
    if (source instanceof PageResponse<?> page) {
      return copyPageResponse(page, state);
    }
    if (source instanceof List<?> list) {
      return copyList(list, state);
    }
    if (source instanceof Set<?> set) {
      return copySet(set, state);
    }
    if (source instanceof Map<?, ?> map) {
      return copyMap(map, state);
    }
    if (source.getClass().isRecord()) {
      return source;
    }
    return copyPojoOrEntity(source, state);
  }

  /** Copies arbitrary primitive or object arrays without invoking JDK reflective field access. */
  public static Object copyArray(final Object arraySource, final DetachedCopyStateDto state) {
    final int length = Array.getLength(arraySource);
    final Class<?> componentType = arraySource.getClass().getComponentType();
    final Object cloned = Array.newInstance(componentType, length);
    state.getVisited().put(arraySource, cloned);
    for (int i = CommonConstant.ZERO; i < length; i++) {
      final Object element = Array.get(arraySource, i);
      if (componentType.isPrimitive()) {
        Array.set(cloned, i, element);
      } else {
        Array.set(cloned, i, copyGraphNode(element, state));
      }
    }
    return cloned;
  }

  /** Clones a {@link PageResponse} carrying detached copies of its page content. */
  public static PageResponse<?> copyPageResponse(
      final PageResponse<?> page, final DetachedCopyStateDto state) {
    final List<Object> detachedContent = new ArrayList<>();
    final PageResponse<Object> cloned =
        PageResponse.builder()
            .content(detachedContent)
            .pageNumber(page.getPageNumber())
            .pageSize(page.getPageSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .hasNext(page.isHasNext())
            .nextCursorId(page.getNextCursorId())
            .build();
    state.getVisited().put(page, cloned);
    if (Objects.nonNull(page.getContent())) {
      for (final Object element : page.getContent()) {
        detachedContent.add(copyGraphNode(element, state));
      }
    }
    return cloned;
  }

  /** Copies list elements into a fresh detached {@link ArrayList}. */
  public static List<Object> copyList(
      final Collection<?> source, final DetachedCopyStateDto state) {
    final List<Object> cloned = new ArrayList<>(source.size());
    state.getVisited().put(source, cloned);
    for (final Object item : source) {
      cloned.add(copyGraphNode(item, state));
    }
    return cloned;
  }

  /** Copies set elements into a fresh detached {@link LinkedHashSet}. */
  public static Set<Object> copySet(final Set<?> source, final DetachedCopyStateDto state) {
    final Set<Object> cloned = new LinkedHashSet<>();
    state.getVisited().put(source, cloned);
    for (final Object item : source) {
      cloned.add(copyGraphNode(item, state));
    }
    return cloned;
  }

  /** Copies map entries into a fresh detached {@link LinkedHashMap}. */
  public static Map<Object, Object> copyMap(
      final Map<?, ?> source, final DetachedCopyStateDto state) {
    final Map<Object, Object> cloned = new LinkedHashMap<>();
    state.getVisited().put(source, cloned);
    for (final Map.Entry<?, ?> entry : source.entrySet()) {
      cloned.put(entry.getKey(), copyGraphNode(entry.getValue(), state));
    }
    return cloned;
  }

  /** Clones an entity or DTO using its no-arg constructor while skipping unloaded JPA relations. */
  public static Object copyPojoOrEntity(final Object source, final DetachedCopyStateDto state) {
    final Object unwrapped = JpaProxyUnwrapUtil.unwrapIfProxy(source);
    final Class<?> targetClass = JpaProxyUnwrapUtil.resolveRealEntityClass(unwrapped);
    if (Objects.isNull(targetClass)) {
      return source;
    }
    final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(targetClass);
    if (Objects.isNull(ctor)) {
      return unwrapped;
    }
    try {
      final Object copy = ctor.newInstance();
      state.getVisited().put(source, copy);
      state.getVisited().put(unwrapped, copy);
      for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
        copySingleLoadedField(
            FieldCopyContextDto.builder()
                .field(field)
                .source(unwrapped)
                .copy(copy)
                .copyState(state)
                .build());
      }
      return copy;
    } catch (final Exception ex) {
      log.debug(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      return unwrapped;
    }
  }

  /** Copies one loaded field from source into copy without lazy initialization. */
  public static void copySingleLoadedField(final FieldCopyContextDto ctx) {
    final Field field = ctx.getField();
    if (Modifier.isStatic(field.getModifiers())) {
      return;
    }
    if (Modifier.isFinal(field.getModifiers())) {
      return;
    }
    if (!ctx.getCopyState().getPersistenceUtil().isLoaded(ctx.getSource(), field.getName())) {
      return;
    }
    try {
      field.trySetAccessible();
      final Object rawVal = field.get(ctx.getSource());
      field.set(ctx.getCopy(), copyGraphNode(rawVal, ctx.getCopyState()));
    } catch (final Exception ex) {
      log.debug(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    }
  }

  /** Checks whether a runtime value is an immutable scalar or standard JDK value type. */
  public static boolean isImmutableOrScalar(final Object value) {
    if (value instanceof String) {
      return true;
    }
    if (value instanceof Number) {
      return true;
    }
    if (value instanceof Boolean) {
      return true;
    }
    if (value instanceof UUID) {
      return true;
    }
    if (value instanceof Character) {
      return true;
    }
    if (value instanceof Enum<?>) {
      return true;
    }
    if (value instanceof Temporal) {
      return true;
    }
    return value instanceof Class<?>;
  }
}
