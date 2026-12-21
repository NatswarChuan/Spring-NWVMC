package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.ProxyInvocationException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java helper responsible for creating detached, shallow clones of entity instances before
 * in-memory mutations such as data masking or audit trail snapshotting, accelerated by {@link
 * ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class EntityCloneSnapshotHelper {

  /**
   * Creates a detached shallow copy of the given entity object with identical field values.
   *
   * @param <E> entity type
   * @param source source object
   * @return cloned detached copy of the source object, or {@code null} if source is null
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> E createDetachedShallowCopy(final E source) {
    if (Objects.isNull(source)) {
      return null;
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_CLONE_SNAPSHOT);
    final E unwrapped = (E) JpaProxyUnwrapUtil.unwrapIfProxy(source);
    final Class<E> entityClass = (Class<E>) JpaProxyUnwrapUtil.resolveRealEntityClass(unwrapped);
    if (Objects.isNull(entityClass)) {
      return unwrapped;
    }
    final E copy = instantiateEmptyInstance(entityClass);
    copyAllDeclaredFields(entityClass, unwrapped, copy);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_CLONE_SNAPSHOT);
    return copy;
  }

  /**
   * Instantiates a new empty instance of the target class via O(1) cached reflection default
   * constructor.
   *
   * @param <E> entity type
   * @param targetClass class to instantiate
   * @return new instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> E instantiateEmptyInstance(final Class<E> targetClass) {
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(targetClass);
      if (Objects.isNull(ctor)) {
        throw new ProxyInvocationException(
            targetClass.getSimpleName(), CommonConstant.METHOD_CLONE_ENTITY);
      }
      return (E) ctor.newInstance();
    } catch (final ReflectiveOperationException ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      throw new ProxyInvocationException(
          targetClass.getSimpleName(), CommonConstant.METHOD_CLONE_ENTITY);
    }
  }

  /**
   * Copies declared non-static properties from source to destination using O(1) cached field
   * hierarchy metadata.
   *
   * @param <E> entity type
   * @param entityClass target type
   * @param source source object
   * @param destination destination object
   */
  public <E> void copyAllDeclaredFields(
      final Class<E> entityClass, final E source, final E destination) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      final String propName = field.getName();
      if (!JpaProxyUnwrapUtil.isLoaded(source, propName)) {
        continue;
      }
      if (!PureJavaBeanAccessorUtil.isReadableProperty(source, propName)) {
        continue;
      }
      if (!PureJavaBeanAccessorUtil.isWritableProperty(destination, propName)) {
        continue;
      }
      PureJavaBeanAccessorUtil.setPropertyValue(
          destination, propName, PureJavaBeanAccessorUtil.getPropertyValue(source, propName));
    }
  }
}
