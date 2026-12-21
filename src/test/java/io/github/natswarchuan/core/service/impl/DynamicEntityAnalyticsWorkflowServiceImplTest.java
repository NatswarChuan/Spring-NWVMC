package io.github.natswarchuan.core.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.helper.EntityMetadataVisibilityHelper;
import io.github.natswarchuan.testapp.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for analytics, metadata, export, derived query, and workflow operations of {@link
 * DynamicEntityAnalyticsWorkflowServiceImpl}.
 *
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class DynamicEntityAnalyticsWorkflowServiceImplTest {

  @Mock private DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;

  @Mock private DynamicJpaWorkflowHelper workflowHelper;

  @Mock private DynamicJpaBatchAndCloneHelper batchAndCloneHelper;

  @Mock private DynamicJpaAnalyticsAndExportHelper analyticsAndExportHelper;

  @Mock private EntityMetadataIntrospectorHelper metadataIntrospectorHelper;

  @Mock private EntityMetadataVisibilityHelper metadataVisibilityHelper;

  @InjectMocks private DynamicEntityAnalyticsWorkflowServiceImpl analyticsWorkflowService;

  @Test
  @DisplayName("aggregateNumericField, findDistinctValues, findTopRecords & executeDerivedQuery")
  public void analyticsAndDerivedQueries_ValidInputs_DelegateCorrectly() {
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final Product product = Product.builder().sku(CommonConstant.STATUS_ACTIVE).build();
    final AggregateResponseDto expectedAgg =
        AggregateResponseDto.builder()
            .field(CommonConstant.FIELD_ID)
            .count(TestConstant.LONG_ONE)
            .sum(BigDecimal.TEN)
            .build();

    given(
            enterpriseOperationsHelper.executeNumericAggregation(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .willReturn(expectedAgg);
    given(
            analyticsAndExportHelper.executeDistinctValuesQuery(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .willReturn(List.of(CommonConstant.STATUS_ACTIVE));
    given(
            analyticsAndExportHelper.executeTopRecordsQuery(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .willReturn(List.of(product));
    given(
            enterpriseOperationsHelper.executeDerivedControllerQuery(
                Product.class, EnterpriseOperationConstant.PREFIX_FIND_BY, CommonConstant.STATUS_ACTIVE))
        .willReturn(product);

    assertThat(
            analyticsWorkflowService.aggregateNumericField(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .isSameAs(expectedAgg);
    assertThat(
            analyticsWorkflowService.findDistinctValues(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .containsExactly(CommonConstant.STATUS_ACTIVE);
    assertThat(
            analyticsWorkflowService.findTopRecords(
                Product.class, CommonConstant.FIELD_ID, requestDto))
        .containsExactly(product);
    final Product derived =
        analyticsWorkflowService.executeDerivedQuery(
            Product.class,
            EnterpriseOperationConstant.PREFIX_FIND_BY,
            CommonConstant.STATUS_ACTIVE);
    assertThat(derived).isSameAs(product);
  }

  @Test
  @DisplayName("transitionState, adjustNumericField, updateBatchByFilter, clone, groupBy & export")
  public void workflowAndExportMethods_ValidInputs_DelegateCorrectly() {
    final UUID id = UuidUtil.generateUuidV7();
    final Product product = Product.builder().id(id).status(CommonConstant.STATUS_ACTIVE).build();
    final DynamicQueryRequestDto queryDto = DynamicQueryRequestDto.builder().build();
    final Map<String, String> params =
        Map.of(CommonConstant.FIELD_ID, CommonConstant.STATUS_ACTIVE);
    final List<GroupByAnalyticsDto> groupList =
        List.of(
            GroupByAnalyticsDto.builder()
                .groupKey(CommonConstant.STATUS_ACTIVE)
                .count(TestConstant.LONG_ONE)
                .build());

    given(workflowHelper.executeStateTransition(Product.class, id, CommonConstant.STATUS_ACTIVE))
        .willReturn(product);
    given(workflowHelper.executeNumericAdjustment(Product.class, id, params)).willReturn(product);
    given(batchAndCloneHelper.executeBatchUpdateByFilter(Product.class, queryDto, product))
        .willReturn(List.of(product));
    given(batchAndCloneHelper.executeCloneEntity(Product.class, id)).willReturn(product);
    given(analyticsAndExportHelper.executeGroupByAnalytics(Product.class, queryDto, params))
        .willReturn(groupList);
    given(analyticsAndExportHelper.executeCsvExport(Product.class, queryDto))
        .willReturn(CommonConstant.FIELD_ID);

    assertThat(
            analyticsWorkflowService.transitionState(
                Product.class, id, CommonConstant.STATUS_ACTIVE))
        .isSameAs(product);
    assertThat(analyticsWorkflowService.adjustNumericField(Product.class, id, params))
        .isSameAs(product);
    assertThat(analyticsWorkflowService.updateBatchByFilter(Product.class, queryDto, product))
        .containsExactly(product);
    assertThat(analyticsWorkflowService.cloneEntity(Product.class, id)).isSameAs(product);
    assertThat(analyticsWorkflowService.groupByAnalytics(Product.class, queryDto, params))
        .isSameAs(groupList);
    assertThat(analyticsWorkflowService.exportCsv(Product.class, queryDto))
        .isEqualTo(CommonConstant.FIELD_ID);
  }

  @Test
  @DisplayName("getEntityMetadata: returns caller-filtered EntityMetadataDto post-cache")
  public void getEntityMetadata_ValidClass_ReturnsMetadata() {
    final EntityMetadataDto expected =
        EntityMetadataDto.builder().entityName(Product.class.getSimpleName()).build();
    given(metadataIntrospectorHelper.extractEntityMetadata(Product.class)).willReturn(expected);
    given(metadataVisibilityHelper.filterMetadataForCaller(Product.class, expected))
        .willReturn(expected);

    assertThat(analyticsWorkflowService.getEntityMetadata(Product.class)).isSameAs(expected);
  }
}

