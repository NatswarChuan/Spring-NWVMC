package io.github.natswarchuan.core.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Unit tests for all methods of {@link DynamicEntityCrudServiceImpl}.
 *
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class DynamicEntityCrudServiceImplTest {

  @Mock
  private EntityManager entityManager;

  @Mock
  private DynamicJpaExecutionHelper jpaExecutionHelper;

  @Mock
  private DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;

  @Mock
  private DynamicJpaWorkflowHelper workflowHelper;

  @Mock
  private DynamicJpaBatchAndCloneHelper batchAndCloneHelper;

  @Mock
  private DynamicJpaAnalyticsAndExportHelper analyticsAndExportHelper;

  @Mock
  private EntityBusinessRuleEngineHelper businessRuleEngineHelper;

  @Mock
  private EntityMetadataIntrospectorHelper metadataIntrospectorHelper;

  @Mock
  private io.github.natswarchuan.core.hook.EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper;

  @Mock
  private io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper eventPublisherHelper;

  @InjectMocks
  private DynamicEntityCrudServiceImpl crudService;

  @Test
  @DisplayName("findPage & findKeysetPage: returns PageResponse when dau ando valid")
  public void findPageAndKeysetPage_ValidRequest_ReturnsPageResponse() {
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final PageResponse<Product> expectedPage = PageResponse.<Product>builder()
        .content(List.of())
        .totalElements(CommonConstant.ZERO)
        .build();
    given(jpaExecutionHelper.executePagedQuery(Product.class, requestDto)).willReturn(expectedPage);
    given(jpaExecutionHelper.executeKeysetQuery(Product.class, requestDto))
        .willReturn(expectedPage);

    assertThat(crudService.findPage(Product.class, requestDto)).isSameAs(expectedPage);
    assertThat(crudService.findKeysetPage(Product.class, requestDto)).isSameAs(expectedPage);
  }

  @Test
  @DisplayName("findAllMatching, countMatching, findDistinctValues & findTopRecords: Uy permission chinh xac")
  public void findAllCountDistinctAndTop_ValidRequest_ReturnsExpected() {
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final Product product = Product.builder().sku(CommonConstant.STATUS_ACTIVE).build();
    given(jpaExecutionHelper.fetchMatchingRecords(Product.class, requestDto, false))
        .willReturn(List.of(product));
    given(jpaExecutionHelper.executeCountQuery(Product.class, requestDto))
        .willReturn(TestConstant.LONG_ONE);
    given(analyticsAndExportHelper.executeDistinctValuesQuery(
        Product.class,
        CommonConstant.FIELD_ID,
        requestDto
    )).willReturn(List.of(CommonConstant.STATUS_ACTIVE));
    given(analyticsAndExportHelper.executeTopRecordsQuery(
        Product.class,
        CommonConstant.FIELD_ID,
        requestDto
    )).willReturn(List.of(product));

    assertThat(crudService.findAllMatching(Product.class, requestDto)).hasSize(CommonConstant.ONE);
    assertThat(crudService.countMatching(Product.class, requestDto))
        .isEqualTo(TestConstant.LONG_ONE);
    assertThat(
        crudService.findDistinctValues(Product.class, CommonConstant.FIELD_ID, requestDto)
    ).containsExactly(CommonConstant.STATUS_ACTIVE);
    assertThat(crudService.findTopRecords(Product.class, CommonConstant.FIELD_ID, requestDto))
        .containsExactly(product);
  }

  @Test
  @DisplayName("findById: returns entity when found and throws ResourceNotFoundException when absent")
  public void findById_FoundAndNotFound_BehavesCorrectly() {
    final UUID id = UuidUtil.generateUuidV7();
    final Product product = Product.builder().id(id).sku(CommonConstant.STATUS_ACTIVE).build();
    given(jpaExecutionHelper.findByIdWithEagerRelations(Product.class, id))
        .willReturn(Optional.of(product));

    final Product found = crudService.findById(Product.class, id);
    assertThat(found.getId()).isEqualTo(id);

    final UUID missingId = UuidUtil.generateUuidV7();
    given(jpaExecutionHelper.findByIdWithEagerRelations(Product.class, missingId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() -> crudService.findById(Product.class, missingId))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasFieldOrPropertyWithValue(TestConstant.PROP_HTTP_STATUS, StandardHttpStatus.NOT_FOUND);
  }

  @Test
  @DisplayName("create, upsert, upsertBatch & createBatch: Kich hoat BusinessRuleEngine, saves entity and flush")
  public void createUpsertAndCreateBatch_ValidPayloads_ValidatesAndPersists() {
    final Product payload = Product.builder()
        .sku(CommonConstant.STATUS_ACTIVE)
        .price(BigDecimal.TEN)
        .stockQuantity(CommonConstant.THREE)
        .status(CommonConstant.STATUS_ACTIVE)
        .build();
    given(entityManager.merge(payload)).willReturn(payload);
    given(batchAndCloneHelper.executeUpsert(Product.class, payload)).willReturn(payload);
    given(batchAndCloneHelper.executeUpsertBatch(Product.class, List.of(payload)))
        .willReturn(List.of(payload));

    final Product created = crudService.create(Product.class, payload);
    assertThat(created).isSameAs(payload);
    verify(businessRuleEngineHelper).prepareAndValidateBeforeCreate(Product.class, payload);

    final Product upserted = crudService.upsert(Product.class, payload);
    assertThat(upserted).isSameAs(payload);

    final List<Product> batchUpserted = crudService.upsertBatch(Product.class, List.of(payload));
    assertThat(batchUpserted).containsExactly(payload);

    final List<Product> batchCreated = crudService.createBatch(Product.class, List.of(payload));
    assertThat(batchCreated).hasSize(CommonConstant.ONE);
  }

  @Test
  @DisplayName("update & deleteById: Kich hoat BusinessRuleEngine and xoa entity successfully")
  public void updateAndDeleteById_ExistingId_ExecutesSuccessfully() {
    final UUID id = UuidUtil.generateUuidV7();
    final Product existing = Product.builder().id(id).sku(CommonConstant.STATUS_ACTIVE).build();
    given(jpaExecutionHelper.findByIdWithEagerRelations(Product.class, id))
        .willReturn(Optional.of(existing));
    given(entityManager.merge(existing)).willReturn(existing);

    final Product updated = crudService.update(Product.class, id, existing);
    assertThat(updated).isSameAs(existing);
    verify(businessRuleEngineHelper)
        .prepareAndValidateBeforeUpdate(Product.class, existing, existing);

    crudService.deleteById(Product.class, id);
    verify(enterpriseOperationsHelper).executeSoftOrHardDelete(Product.class, id);
  }

  @Test
  @DisplayName("existsMatching, aggregateNumericField, deleteBatch, restoreById & executeDerivedQuery: Uy permission standard xac")
  public void enterpriseMethods_ValidInputs_DelegateToEnterpriseHelper() {
    final UUID id = UuidUtil.generateUuidV7();
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final AggregateResponseDto expectedAgg = AggregateResponseDto.builder()
        .field(CommonConstant.FIELD_ID)
        .count(TestConstant.LONG_ONE)
        .sum(BigDecimal.TEN)
        .build();
    final Product product = Product.builder().id(id).sku(CommonConstant.STATUS_ACTIVE).build();

    given(enterpriseOperationsHelper.executeExistsQuery(Product.class, requestDto))
        .willReturn(true);
    given(enterpriseOperationsHelper.executeNumericAggregation(
        Product.class,
        CommonConstant.FIELD_ID,
        requestDto
    )).willReturn(expectedAgg);
    given(enterpriseOperationsHelper.executeRestoreById(Product.class, id)).willReturn(product);
    given(enterpriseOperationsHelper.executeDerivedControllerQuery(
        Product.class,
        EnterpriseOperationConstant.PREFIX_FIND_BY,
        CommonConstant.STATUS_ACTIVE
    )).willReturn(product);

    assertThat(crudService.existsMatching(Product.class, requestDto)).isTrue();
    assertThat(
        crudService.aggregateNumericField(Product.class, CommonConstant.FIELD_ID, requestDto)
    ).isSameAs(expectedAgg);
    crudService.deleteBatch(Product.class, List.of(id));
    verify(enterpriseOperationsHelper).executeBatchDelete(Product.class, List.of(id));
    assertThat(crudService.restoreById(Product.class, id)).isSameAs(product);
    final Product derived = crudService.executeDerivedQuery(
        Product.class,
        EnterpriseOperationConstant.PREFIX_FIND_BY,
        CommonConstant.STATUS_ACTIVE
    );
    assertThat(derived).isSameAs(product);
  }

  @Test
  @DisplayName("transitionState, adjustNumericField, updateBatchByFilter, cloneEntity, groupByAnalytics & exportCsv: Uy permission sang the Helper chuyen trach")
  public void workflowAndAnalyticsMethods_ValidInputs_DelegateCorrectly() {
    final UUID id = UuidUtil.generateUuidV7();
    final Product product = Product.builder().id(id).status(CommonConstant.STATUS_ACTIVE).build();
    final DynamicQueryRequestDto queryDto = DynamicQueryRequestDto.builder().build();
    final Map<String, String> params = Map.of(
        CommonConstant.FIELD_ID,
        CommonConstant.STATUS_ACTIVE
    );
    final List<GroupByAnalyticsDto> groupList = List.of(
        GroupByAnalyticsDto.builder()
            .groupKey(CommonConstant.STATUS_ACTIVE)
            .count(TestConstant.LONG_ONE)
            .build()
    );

    given(workflowHelper.executeStateTransition(
        Product.class,
        id,
        CommonConstant.STATUS_ACTIVE
    )).willReturn(product);
    given(workflowHelper.executeNumericAdjustment(Product.class, id, params)).willReturn(product);
    given(batchAndCloneHelper.executeBatchUpdateByFilter(Product.class, queryDto, product))
        .willReturn(List.of(product));
    given(batchAndCloneHelper.executeCloneEntity(Product.class, id)).willReturn(product);
    given(analyticsAndExportHelper.executeGroupByAnalytics(Product.class, queryDto, params))
        .willReturn(groupList);
    given(analyticsAndExportHelper.executeCsvExport(Product.class, queryDto))
        .willReturn(CommonConstant.FIELD_ID);

    assertThat(crudService.transitionState(Product.class, id, CommonConstant.STATUS_ACTIVE))
        .isSameAs(product);
    assertThat(crudService.adjustNumericField(Product.class, id, params)).isSameAs(product);
    assertThat(crudService.updateBatchByFilter(Product.class, queryDto, product))
        .containsExactly(product);
    assertThat(crudService.cloneEntity(Product.class, id)).isSameAs(product);
    assertThat(crudService.groupByAnalytics(Product.class, queryDto, params)).isSameAs(groupList);
    assertThat(crudService.exportCsv(Product.class, queryDto)).isEqualTo(CommonConstant.FIELD_ID);
  }

  @Test
  @DisplayName("getEntityMetadata: returns EntityMetadataDto from IntrospectorHelper")
  public void getEntityMetadata_ValidClass_ReturnsMetadata() {
    final EntityMetadataDto expected = EntityMetadataDto.builder()
        .entityName(Product.class.getSimpleName())
        .build();
    given(metadataIntrospectorHelper.extractEntityMetadata(Product.class)).willReturn(expected);

    assertThat(crudService.getEntityMetadata(Product.class)).isSameAs(expected);
  }
}
