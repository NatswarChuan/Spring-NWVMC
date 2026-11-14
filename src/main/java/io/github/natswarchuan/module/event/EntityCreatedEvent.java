package io.github.natswarchuan.module.event;

import io.github.natswarchuan.common.constant.EventConstant;
import lombok.Getter;
import lombok.ToString;

/**
 * Domain event published when an entity is created successfully.
 *
 * @param <E> entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@ToString(callSuper = true)
public class EntityCreatedEvent<E> extends BaseEntityEvent<E> {

  /**
   * Initializes an entity creation domain event.
   *
   * @param entity newly created entity instance
   * @param entityClass entity class
   * @param traceId UUIDv7 trace identifier
   */
  public EntityCreatedEvent(final E entity, final Class<E> entityClass, final String traceId) {
    super(
        entity,
        entityClass,
        EventConstant.EVENT_TYPE_CREATED,
        traceId,
        System.currentTimeMillis()
    );
  }
}

