package io.github.natswarchuan.module.event;

import io.github.natswarchuan.common.constant.EventConstant;
import lombok.Getter;
import lombok.ToString;

/**
 * Domain event published when the lifecycle state of an entity transitions (State Machine).
 *
 * @param <E> entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@ToString(callSuper = true)
public class EntityStateChangedEvent<E> extends BaseEntityEvent<E> {

  private final String fromState;
  private final String toState;

  /**
   * Initializes an entity state transition domain event.
   *
   * @param entity entity instance
   * @param entityClass entity class
   * @param fromState previous state before transition
   * @param toState target state after transition
   * @param traceId UUIDv7 trace identifier
   */
  public EntityStateChangedEvent(
      final E entity,
      final Class<E> entityClass,
      final String fromState,
      final String toState,
      final String traceId) {
    super(
        entity,
        entityClass,
        EventConstant.EVENT_TYPE_STATE_CHANGED,
        traceId,
        System.currentTimeMillis()
    );
    this.fromState = fromState;
    this.toState = toState;
  }
}

