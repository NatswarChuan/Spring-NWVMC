package io.github.natswarchuan.common.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating entity snapshots and metadata for reflective audit diff creation.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class AuditDiffRequestDto {

  /** Prior entity snapshot object. */
  private final Object oldEntity;

  /** Updated entity snapshot object. */
  private final Object newEntity;

  /** Mutation action verb ({@code CREATE}, {@code UPDATE}, {@code DELETE}, {@code TRANSITION}). */
  private final String action;

  /** Authenticated actor identity. */
  private final String performedBy;

  /** Target entity identifier string. */
  private final String entityId;
}
