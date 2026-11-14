package io.github.natswarchuan.module.timetravel.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating a reconstructed historical entity snapshot.
 *
 * @author NatswarChuan
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class HistoricalEntitySnapshotDto {

  /**
   * The UUID of the inspected entity.
   */
  private UUID entityId;

  /**
   * The name of the entity (e.g. "Order", "Product").
   */
  private String entityName;

  /**
   * The target point in time (asOf) requested for historical state.
   */
  private Instant asOfTimestamp;

  /**
   * Reconstructed field-value state map at that point in time.
   */
  private Map<String, String> reconstructedFields;

  /**
   * Number of inverse delta diffs rolled back from the current live state.
   */
  private int appliedInverseDiffCount;

  /**
   * Whether the entity existed at the requested point in time.
   */
  private boolean existedAtTimestamp;

  /**
   * Trace correlation ID of the audit inspection.
   */
  private String traceId;
}

