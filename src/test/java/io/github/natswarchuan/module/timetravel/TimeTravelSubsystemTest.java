package io.github.natswarchuan.module.timetravel;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.dto.TimeTravelReconstructionRequestDto;
import io.github.natswarchuan.module.timetravel.exception.TimeTravelReconstructionException;
import io.github.natswarchuan.module.timetravel.helper.EntityTimeTravelReconstructionHelper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test suite for the Audit Trail Time-Travel & State Reconstruction Subsystem.
 *
 * @author NatswarChuan
 */
class TimeTravelSubsystemTest {

  private EntityTimeTravelReconstructionHelper timeTravelHelper;

  @BeforeEach
  void setUp() {
    timeTravelHelper = new EntityTimeTravelReconstructionHelper();
  }

  @Test
  @DisplayName("Should reconstruct past entity state by rolling back audit diffs")
  void testReconstructHistoricalState() {
    UUID entityId = UuidUtil.generateUuidV7();
    Instant now = Instant.now();
    Instant t0 = now.minus(3, ChronoUnit.HOURS);
    Instant t1 = now.minus(2, ChronoUnit.HOURS);
    Instant t2 = now.minus(1, ChronoUnit.HOURS);

    // Current live state: price is 200, status is DELIVERED
    Map<String, String> liveState = new HashMap<>();
    liveState.put("price", "200.00");
    liveState.put("status", "DELIVERED");

    // Audit logs:
    // At t1: price changed 100 -> 150
    EntityAuditRecordDto audit1 = EntityAuditRecordDto.builder()
        .entityId(entityId.toString())
        .entityType("Order")
        .action("UPDATE")
        .timestamp(t1.toString())
        .fieldDiffs(List.of(
            EntityFieldDiffDto.builder()
                .fieldName("price")
                .oldValue("100.00")
                .newValue("150.00")
                .build()
        ))
        .build();

    // At t2: price changed 150 -> 200, status PENDING -> DELIVERED
    EntityAuditRecordDto audit2 = EntityAuditRecordDto.builder()
        .entityId(entityId.toString())
        .entityType("Order")
        .action("UPDATE")
        .timestamp(t2.toString())
        .fieldDiffs(List.of(
            EntityFieldDiffDto.builder()
                .fieldName("price")
                .oldValue("150.00")
                .newValue("200.00")
                .build(),
            EntityFieldDiffDto.builder()
                .fieldName("status")
                .oldValue("PENDING")
                .newValue("DELIVERED")
                .build()
        ))
        .build();

    List<EntityAuditRecordDto> auditRecords = List.of(audit1, audit2);

    // Time-travel to target time between t1 and t2 (e.g. t1 + 30 mins)
    Instant asOfTarget = t1.plus(30, ChronoUnit.MINUTES);
    HistoricalEntitySnapshotDto snapshot =
        timeTravelHelper.reconstructStateAtTimestamp(
            TimeTravelReconstructionRequestDto.builder()
                .entityId(entityId)
                .entityName("Order")
                .currentState(liveState)
                .auditRecords(auditRecords)
                .asOf(asOfTarget)
                .build());

    Assertions.assertNotNull(snapshot);
    Assertions.assertTrue(snapshot.isExistedAtTimestamp());
    // At t1 + 30m, audit2 hasn't happened yet, so price was rolled back to 150.00 and status to PENDING
    Assertions.assertEquals("150.00", snapshot.getReconstructedFields().get("price"));
    Assertions.assertEquals("PENDING", snapshot.getReconstructedFields().get("status"));
    Assertions.assertEquals(2, snapshot.getAppliedInverseDiffCount());
  }

  @Test
  @DisplayName("Should detect entity did not exist before creation INSERT record")
  void testDetectEntityNotExistedBeforeCreation() {
    UUID entityId = UuidUtil.generateUuidV7();
    Instant now = Instant.now();
    Instant createdTime = now.minus(2, ChronoUnit.HOURS);

    EntityAuditRecordDto insertAudit = EntityAuditRecordDto.builder()
        .entityId(entityId.toString())
        .entityType("Product")
        .action("CREATE")
        .timestamp(createdTime.toString())
        .build();

    Map<String, String> liveState = Map.of("name", "Laptop");

    // Inquire 3 hours ago (before creation)
    Instant beforeCreation = now.minus(3, ChronoUnit.HOURS);
    HistoricalEntitySnapshotDto snapshot =
        timeTravelHelper.reconstructStateAtTimestamp(
            TimeTravelReconstructionRequestDto.builder()
                .entityId(entityId)
                .entityName("Product")
                .currentState(liveState)
                .auditRecords(List.of(insertAudit))
                .asOf(beforeCreation)
                .build());

    Assertions.assertFalse(snapshot.isExistedAtTimestamp());
    Assertions.assertTrue(snapshot.getReconstructedFields().isEmpty());
  }

  @Test
  @DisplayName("Should reject time-travel to a future timestamp")
  void testRejectFutureTimestamp() {
    UUID entityId = UuidUtil.generateUuidV7();
    Instant future = Instant.now().plus(1, ChronoUnit.HOURS);

    Assertions.assertThrows(
        TimeTravelReconstructionException.class,
        () ->
            timeTravelHelper.reconstructStateAtTimestamp(
                TimeTravelReconstructionRequestDto.builder()
                    .entityId(entityId)
                    .entityName("Product")
                    .currentState(Map.of())
                    .auditRecords(List.of())
                    .asOf(future)
                    .build()));
  }
}
