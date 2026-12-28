package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.dto.AuditDiffRequestDto;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying field-level diff calculation and audit record synthesis.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class AuditTrailDiffHelperTest {

  private final AuditTrailDiffHelper helper = new AuditTrailDiffHelper();


  @Test
  @DisplayName("Should detect mutations on modified fields and ignore identical fields")
  void testComputeFieldDiffs_CapturesMutations() {
    final SampleAuditableEntity oldEntity = new SampleAuditableEntity("Original Title", "DRAFT", 100.0);
    final SampleAuditableEntity newEntity = new SampleAuditableEntity("Updated Title", "ACTIVE", 100.0);

    final List<EntityFieldDiffDto> diffs = helper.computeFieldDiffs(oldEntity, newEntity);

    assertThat(diffs).hasSize(2);
    assertThat(diffs).anyMatch(d -> d.getFieldName().equals("title")
        && d.getOldValue().equals("Original Title")
        && d.getNewValue().equals("Updated Title"));
    assertThat(diffs).anyMatch(d -> d.getFieldName().equals("status")
        && d.getOldValue().equals("DRAFT")
        && d.getNewValue().equals("ACTIVE"));
  }

  @Test
  @DisplayName("Should build full EntityAuditRecordDto with metadata")
  void testCreateAuditRecord_BuildsStructuredRecord() {
    final SampleAuditableEntity oldEntity = new SampleAuditableEntity("Title", "DRAFT", 50.0);
    final SampleAuditableEntity newEntity = new SampleAuditableEntity("Title", "ACTIVE", 50.0);

    final EntityAuditRecordDto record =
        helper.createAuditRecord(
            AuditDiffRequestDto.builder()
                .oldEntity(oldEntity)
                .newEntity(newEntity)
                .action("UPDATE")
                .performedBy("compliance-officer")
                .entityId("019302cb-8153-705a-8b1b-789a12345678")
                .build());

    assertThat(record.getEntityType()).isEqualTo("SampleAuditableEntity");
    assertThat(record.getAction()).isEqualTo("UPDATE");
    assertThat(record.getPerformedBy()).isEqualTo("compliance-officer");
    assertThat(record.getFieldDiffs()).hasSize(1);
    assertThat(record.getFieldDiffs().get(0).getFieldName()).isEqualTo("status");
  }
}

