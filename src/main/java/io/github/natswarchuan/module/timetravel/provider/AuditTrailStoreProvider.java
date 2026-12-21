package io.github.natswarchuan.module.timetravel.provider;

import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Pluggable SPI for storing and querying chronological entity audit trail records used by
 * {@link io.github.natswarchuan.module.timetravel.controller.TimeTravelDynamicApiController}.
 *
 * <p>Uses {@code interface} with {@code default} methods (zero {@code abstract class}). Host
 * applications can register a custom JPA/Redis/ClickHouse {@code @AutoComponent} bean implementing
 * this contract.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public interface AuditTrailStoreProvider {

  /** Persists a captured audit trail record. */
  default void recordAudit(final EntityAuditRecordDto record) {
    // Default no-op implementation for read-only stubs
  }

  /** Returns chronological audit trail records captured for the given entity name and ID. */
  default List<EntityAuditRecordDto> findAuditRecords(
      final String entityName, final UUID entityId) {
    return Collections.emptyList();
  }
}
