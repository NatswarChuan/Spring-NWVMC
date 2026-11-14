package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityDiffReportDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests verifying entity diff comparison engine capabilities.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class EntityDiffComparisonHelperTest {

  private DynamicEntityCrudService crudService;
  private EntityDiffComparisonHelper diffHelper;

  @BeforeEach
  public void setUp() {
    crudService = Mockito.mock(DynamicEntityCrudService.class);
    diffHelper = new EntityDiffComparisonHelper(crudService);
  }

  @Test
  @DisplayName("Should detect modified, added, and removed field values between two entity instances")
  public void shouldDetectDifferencesAccurately() {
    final UUID sourceId = UUID.fromString("01a1b636-71dd-73f0-ae9e-97f0041405ec");
    final UUID targetId = UUID.fromString("01a1b636-71dd-73f0-ae9e-97f0041405ed");

    final SampleDiffRecord sourceRecord = SampleDiffRecord.builder()
        .code("PRD-01")
        .name("Original Name")
        .price(100.0)
        .description("Has description")
        .build();

    final SampleDiffRecord targetRecord = SampleDiffRecord.builder()
        .code("PRD-01")
        .name("Modified Name")
        .price(150.0)
        .description(null)
        .build();

    Mockito.when(crudService.findById(SampleDiffRecord.class, sourceId)).thenReturn(sourceRecord);
    Mockito.when(crudService.findById(SampleDiffRecord.class, targetId)).thenReturn(targetRecord);

    final EntityDiffReportDto report = diffHelper.compareEntityDiff(SampleDiffRecord.class, sourceId, targetId);

    Assertions.assertNotNull(report);
    Assertions.assertEquals(sourceId, report.getSourceId());
    Assertions.assertEquals(targetId, report.getTargetId());
    Assertions.assertEquals(3, report.getTotalDifferences());

    final List<EntityFieldDiffDto> diffs = report.getDifferences();
    Assertions.assertTrue(diffs.stream().anyMatch(d -> d.getFieldName().equals("name") && d.getChangeType().equals(CommonConstant.DIFF_TYPE_MODIFIED)));
    Assertions.assertTrue(diffs.stream().anyMatch(d -> d.getFieldName().equals("price") && d.getChangeType().equals(CommonConstant.DIFF_TYPE_MODIFIED)));
    Assertions.assertTrue(diffs.stream().anyMatch(d -> d.getFieldName().equals("description") && d.getChangeType().equals(CommonConstant.DIFF_TYPE_REMOVED)));
  }

  @Test
  @DisplayName("Should return zero differences when both entity instances are identical")
  public void shouldReturnZeroDifferencesWhenIdentical() {
    final UUID sourceId = UUID.fromString("01a1b636-71dd-73f0-ae9e-97f0041405ec");
    final UUID targetId = UUID.fromString("01a1b636-71dd-73f0-ae9e-97f0041405ed");

    final SampleDiffRecord identicalRecord = SampleDiffRecord.builder()
        .code("PRD-SAME")
        .name("Same Name")
        .price(200.0)
        .build();

    Mockito.when(crudService.findById(SampleDiffRecord.class, sourceId)).thenReturn(identicalRecord);
    Mockito.when(crudService.findById(SampleDiffRecord.class, targetId)).thenReturn(identicalRecord);

    final EntityDiffReportDto report = diffHelper.compareEntityDiff(SampleDiffRecord.class, sourceId, targetId);

    Assertions.assertNotNull(report);
    Assertions.assertEquals(0, report.getTotalDifferences());
    Assertions.assertTrue(report.getDifferences().isEmpty());
  }

  @lombok.Getter
  @lombok.Builder
  @lombok.NoArgsConstructor
  @lombok.AllArgsConstructor
  public static class SampleDiffRecord {
    private String code;
    private String name;
    private Double price;
    private String description;
  }
}

