package io.github.natswarchuan.module.security.event;

import io.github.natswarchuan.module.event.BaseEntityEvent;

/**
 * Domain event published whenever a database RBAC entity mutation triggers authority cache
 * invalidation.
 *
 * @param <E> mutated RBAC entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class DatabaseRbacChangedEvent<E> extends BaseEntityEvent<E> {

  /**
   * Constructs a database RBAC mutation notification event.
   *
   * @param entity mutated RBAC entity instance
   * @param entityClass target RBAC entity class
   * @param eventType event type descriptor
   * @param traceId correlated UUIDv7 trace identifier
   * @param timestamp event creation timestamp
   */
  public DatabaseRbacChangedEvent(
      final E entity,
      final Class<E> entityClass,
      final String eventType,
      final String traceId,
      final long timestamp) {
    super(entity, entityClass, eventType, traceId, timestamp);
  }
}
