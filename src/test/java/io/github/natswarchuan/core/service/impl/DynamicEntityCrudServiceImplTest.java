package io.github.natswarchuan.core.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.core.dto.DynamicBatchDeleteContextDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaPatchHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.core.hook.helper.EntityLifecycleHookRegistryHelper;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for core CRUD methods of {@link DynamicEntityCrudServiceImpl}.
 *
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class DynamicEntityCrudServiceImplTest {

  @Mock private EntityManager entityManager;

  @Mock private DynamicJpaExecutionHelper jpaExecutionHelper;

  @Mock private DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;

  @Mock private DynamicJpaBatchAndCloneHelper batchAndCloneHelper;

  @Mock private EntityBusinessRuleEngineHelper businessRuleEngineHelper;

  @Mock private EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper;

  @Mock private EntityEventPublisherHelper eventPublisherHelper;

  @Mock private DynamicJpaPatchHelper jpaPatchHelper;

  @InjectMocks private DynamicEntityCrudServiceImpl crudService;

  @Test
  @DisplayName("findPage & findKeysetPage: returns PageResponse when valid")
  public void findPageAndKeysetPage_ValidRequest_ReturnsPageResponse() {
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final PageResponse<Product> expectedPage =
        PageResponse.<Product>builder()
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
  @DisplayName("findAllMatching & countMatching: delegates to DynamicJpaExecutionHelper")
  public void findAllAndCount_ValidRequest_ReturnsExpected() {
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final Product product = Product.builder().sku(CommonConstant.STATUS_ACTIVE).build();
    given(jpaExecutionHelper.fetchMatchingRecords(Product.class, requestDto, false))
        .willReturn(List.of(product));
    given(jpaExecutionHelper.executeCountQuery(Product.class, requestDto))
        .willReturn(TestConstant.LONG_ONE);

    assertThat(crudService.findAllMatching(Product.class, requestDto)).hasSize(CommonConstant.ONE);
    assertThat(crudService.countMatching(Product.class, requestDto))
        .isEqualTo(TestConstant.LONG_ONE);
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
  @DisplayName("create, upsert, upsertBatch & createBatch: validates and persists")
  public void createUpsertAndCreateBatch_ValidPayloads_ValidatesAndPersists() {
    final Product payload =
        Product.builder()
            .sku(CommonConstant.STATUS_ACTIVE)
            .price(BigDecimal.TEN)
            .stockQuantity(CommonConstant.THREE)
            .status(CommonConstant.STATUS_ACTIVE)
            .build();
    given(batchAndCloneHelper.executeUpsert(Product.class, payload)).willReturn(payload);
    given(batchAndCloneHelper.executeUpsertBatch(Product.class, List.of(payload)))
        .willReturn(List.of(payload));

    final Product created = crudService.create(Product.class, payload);
    assertThat(created).isSameAs(payload);
    verify(businessRuleEngineHelper).prepareAndValidateBeforeCreate(Product.class, payload);
    verify(entityManager).persist(payload);

    final Product upserted = crudService.upsert(Product.class, payload);
    assertThat(upserted).isSameAs(payload);

    final List<Product> batchUpserted = crudService.upsertBatch(Product.class, List.of(payload));
    assertThat(batchUpserted).containsExactly(payload);

    final Product batchItem =
        Product.builder()
            .sku(CommonConstant.STATUS_ACTIVE)
            .price(BigDecimal.ONE)
            .stockQuantity(CommonConstant.ONE)
            .status(CommonConstant.STATUS_ACTIVE)
            .build();
    final List<Product> batchCreated = crudService.createBatch(Product.class, List.of(batchItem));
    assertThat(batchCreated).hasSize(CommonConstant.ONE);
    verify(entityManager).persist(batchItem);
  }

  @Test
  @DisplayName("update & deleteById: validates and removes entity")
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
  @DisplayName("existsMatching, deleteBatch & restoreById: delegates to enterprise helper")
  public void existsDeleteBatchAndRestoreById_ValidInputs_DelegateCorrectly() {
    final UUID id = UuidUtil.generateUuidV7();
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final Product product = Product.builder().id(id).sku(CommonConstant.STATUS_ACTIVE).build();

    given(enterpriseOperationsHelper.executeExistsQuery(Product.class, requestDto))
        .willReturn(true);
    given(enterpriseOperationsHelper.executeRestoreById(Product.class, id)).willReturn(product);

    assertThat(crudService.existsMatching(Product.class, requestDto)).isTrue();
    crudService.deleteBatch(Product.class, List.of(id));
    verify(enterpriseOperationsHelper)
        .executeBatchDeleteWithHooks(
            eq(Product.class), eq(List.of(id)), any(DynamicBatchDeleteContextDto.class));
    assertThat(crudService.restoreById(Product.class, id)).isSameAs(product);
  }
}
