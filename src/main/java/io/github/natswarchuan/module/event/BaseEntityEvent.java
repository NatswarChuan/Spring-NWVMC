package io.github.natswarchuan.module.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

/**
 * class co so for toan bo the domain event (Domain Events) phat ra from layer entity.
 *
 * @param <E> source entity type
 * @author NatswarChuan
 */
@Getter
@ToString
@RequiredArgsConstructor
public class BaseEntityEvent<E> {

  private final E entity;
  private final Class<E> entityClass;
  private final String eventType;
  private final String traceId;
  private final long timestamp;
}

