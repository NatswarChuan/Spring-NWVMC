package io.github.natswarchuan.core.hook.helper;

import io.github.natswarchuan.common.constant.CommonConstant;


import io.github.natswarchuan.core.hook.EntityLifecycleHook;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * helper class manages and kich hoat the score extended vong doi entity ({@link EntityLifecycleHook}).
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class EntityLifecycleHookRegistryHelper {

  private final List<EntityLifecycleHook<?>> hooks;

  /**
   * initialize with list the {@link EntityLifecycleHook} is tiem automatically from Spring childtext.
   *
   * @param hooks list the hook da is register in Spring childtext
   */
  public EntityLifecycleHookRegistryHelper(
      final List<EntityLifecycleHook<?>> hooks) {
    if (Objects.isNull(hooks)) {
      this.hooks = Collections.emptyList();
    } else {
      this.hooks = Collections.unmodifiableList(hooks);
    }
  }

  /**
   * Kich hoat hook execute truoc when create entity.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param entity entity instance sap tao
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeBeforeCreate(final Class<E> entityClass, final E entity) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).beforeCreate(entity);
      }
    }
  }

  /**
   * Kich hoat hook execute sau when create entity successfully.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param entity entity instance da saves
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeAfterCreate(final Class<E> entityClass, final E entity) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).afterCreate(entity);
      }
    }
  }

  /**
   * Kich hoat hook execute truoc when update entity.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param existing entity current
   * @param updated entity contains data update
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeBeforeUpdate(final Class<E> entityClass, final E existing, final E updated) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).beforeUpdate(existing, updated);
      }
    }
  }

  /**
   * Kich hoat hook execute sau when update entity successfully.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param entity entity instance sau update
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeAfterUpdate(final Class<E> entityClass, final E entity) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).afterUpdate(entity);
      }
    }
  }

  /**
   * Kich hoat hook execute truoc when xoa entity.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param entity entity instance sap xoa
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeBeforeDelete(final Class<E> entityClass, final E entity) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).beforeDelete(entity);
      }
    }
  }

  /**
   * Kich hoat hook execute sau when xoa entity successfully.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param entity entity instance da xoa
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> void executeAfterDelete(final Class<E> entityClass, final E entity) {
    if (Objects.isNull(hooks)) {
      return;
    }
    for (final EntityLifecycleHook<?> hook : hooks) {
      if (Objects.equals(hook.getSupportedEntityClass(), entityClass)) {
        ((EntityLifecycleHook<E>) hook).afterDelete(entity);
      }
    }
  }
}

