package io.github.natswarchuan.module.event;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Domain event emitted when an entity undergoes a transactional state mutation
 * (creation, modification, field diff, or deletion) captured by the audit trail aspect.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Builder
public class EntityAuditTrailEvent {

  /** Name of the mutated entity type. */
  private final String entityName;

  /** Primary key identifier of the mutated entity. */
  private final UUID entityId;

  /** Action performed (e.g. CREATE, UPDATE, DELETE). */
  private final String action;

  /** Username of the principal performing the action. */
  private final String changedBy;

  /** Map of field names to string change representations (oldVal -> newVal). */
  private final Map<String, String> changedFields;

  /** Timestamp when mutation occurred. */
  private final LocalDateTime timestamp;
}

