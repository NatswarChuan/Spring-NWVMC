package io.github.natswarchuan.module.event.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying entity lifecycle state transition metadata for event publication.
 *
 * @param <E> entity type
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class StateChangeEventContextDto<E> {

  /** Transitioned entity instance. */
  private final E entity;

  /** Declared entity class. */
  private final Class<E> entityClass;

  /** Previous workflow state label. */
  private final String fromState;

  /** New workflow state label. */
  private final String toState;
}
