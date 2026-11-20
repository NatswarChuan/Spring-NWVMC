package io.github.natswarchuan.core.proxy.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.SampleDiffRecord;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.schema.util.SampleZodEntity;
import io.github.natswarchuan.roadmap.SampleReadOnlyCapabilityController;
import io.github.natswarchuan.roadmap.constant.RoadmapUnitTestConstant;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link ControllerDtoContractUtil} inbound coercion, Jakarta Bean
 * Validation, outbound {@code readDto} projection, and scalar/non-entity response preservation.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public class ControllerDtoContractUtilTest {

  @AfterEach
  public void clearContext() {
    ControllerDtoContractUtil.clearControllerInterface();
  }

  @Test
  @DisplayName("Inbound createDto and updateDto coerce valid DTOs and reject invalid violations")
  public void coerceCreateAndUpdatePayloads_ValidateAndCoerce() {
    ControllerDtoContractUtil.bindControllerInterface(SampleReadOnlyCapabilityController.class);
    final SampleZodEntity validDto = buildSampleZodDto(RoadmapUnitTestConstant.SAMPLE_VALID_EMAIL);
    final Product coerced =
        ControllerDtoContractUtil.coerceCreatePayload(validDto, Product.class, null);
    final Product updated =
        ControllerDtoContractUtil.coerceUpdatePayload(
            Map.of(
                RoadmapUnitTestConstant.KEY_CODE,
                RoadmapUnitTestConstant.SAMPLE_PRODUCT_SKU,
                RoadmapUnitTestConstant.KEY_EMAIL,
                RoadmapUnitTestConstant.SAMPLE_VALID_EMAIL,
                RoadmapUnitTestConstant.KEY_PRIORITY,
                Integer.toString(RoadmapUnitTestConstant.PRIORITY_FIVE)),
            Product.class,
            null);
    assertThat(coerced).isNotNull();
    assertThat(updated).isNotNull();

    final SampleZodEntity invalidDto = buildSampleZodDto(RoadmapUnitTestConstant.SAMPLE_INVALID_EMAIL);
    assertThatThrownBy(
            () -> ControllerDtoContractUtil.validateDtoPayload(invalidDto, null))
        .isInstanceOf(ConstraintViolationException.class);
  }

  @Test
  @DisplayName("Outbound readDto projects entities/pages/lists while preserving scalars and telemetry DTOs")
  public void applyReadDtoIfPresent_MapsEntitiesAndSkipsNonEntityPayloads() {
    ControllerDtoContractUtil.bindControllerInterface(SampleReadOnlyCapabilityController.class);
    final Product entity =
        Product.builder()
            .id(UuidUtil.generateUuidV7())
            .sku(RoadmapUnitTestConstant.SAMPLE_PRODUCT_SKU)
            .name(RoadmapUnitTestConstant.SAMPLE_DTO_NAME)
            .price(new BigDecimal(RoadmapUnitTestConstant.SAMPLE_PRICE_99))
            .build();

    final ApiResponse<Product> singleResp = ApiResponse.success(entity);
    ControllerDtoContractUtil.applyReadDtoIfPresent(singleResp, null);
    assertThat((Object) singleResp.getData()).isInstanceOf(SampleDiffRecord.class);
    final SampleDiffRecord mappedSingle = (SampleDiffRecord) (Object) singleResp.getData();
    assertThat(mappedSingle.getName()).isEqualTo(RoadmapUnitTestConstant.SAMPLE_DTO_NAME);

    final PageResponse<Product> page = PageResponse.<Product>builder().content(List.of(entity)).build();
    final ApiResponse<PageResponse<Product>> pageResp = ApiResponse.success(page);
    ControllerDtoContractUtil.applyReadDtoIfPresent(pageResp, null);
    assertThat(pageResp.getData().getContent()).hasSize(CommonConstant.ONE);
    assertThat((Object) pageResp.getData().getContent().get(CommonConstant.ZERO))
        .isInstanceOf(SampleDiffRecord.class);

    final ApiResponse<List<Product>> listResp = ApiResponse.success(List.of(entity));
    ControllerDtoContractUtil.applyReadDtoIfPresent(listResp, null);
    assertThat((Object) listResp.getData().get(CommonConstant.ZERO))
        .isInstanceOf(SampleDiffRecord.class);

    final ApiResponse<Long> countResp = ApiResponse.success(RoadmapUnitTestConstant.COUNT_FORTY_TWO);
    ControllerDtoContractUtil.applyReadDtoIfPresent(countResp, null);
    assertThat(countResp.getData()).isEqualTo(RoadmapUnitTestConstant.COUNT_FORTY_TWO);

    final ApiResponse<Boolean> existsResp = ApiResponse.success(Boolean.TRUE);
    ControllerDtoContractUtil.applyReadDtoIfPresent(existsResp, null);
    assertThat(existsResp.getData()).isTrue();

    final ApiResponse<List<String>> distinctResp =
        ApiResponse.success(List.of(RoadmapUnitTestConstant.DISTINCT_SCALAR_VAL));
    ControllerDtoContractUtil.applyReadDtoIfPresent(distinctResp, null);
    assertThat(distinctResp.getData()).containsExactly(RoadmapUnitTestConstant.DISTINCT_SCALAR_VAL);

    final AggregateResponseDto aggregateDto = AggregateResponseDto.builder().build();
    final ApiResponse<AggregateResponseDto> aggResp = ApiResponse.success(aggregateDto);
    ControllerDtoContractUtil.applyReadDtoIfPresent(aggResp, null);
    assertThat(aggResp.getData()).isSameAs(aggregateDto);
  }

  @Test
  @DisplayName("resolveMapper returns injected ObjectMapper or ISO-8601 fallback safely")
  public void resolveMapper_HandlesNullAndInjectedDependencies() {
    assertThat(ControllerDtoContractUtil.resolveMapper(null)).isNotNull();
    final ProxyInvocationDependenciesHelper deps = mock(ProxyInvocationDependenciesHelper.class);
    final DynamicSchemaProjectionHelper projectionHelper = mock(DynamicSchemaProjectionHelper.class);
    final ObjectMapper customMapper = new ObjectMapper();
    when(deps.getSchemaProjectionHelper()).thenReturn(projectionHelper);
    when(projectionHelper.getObjectMapper()).thenReturn(customMapper);
    assertThat(ControllerDtoContractUtil.resolveMapper(deps)).isSameAs(customMapper);
  }

  /**
   * Builds a {@link SampleZodEntity} test payload with the supplied email value.
   *
   * @param email target email value
   * @return populated DTO fixture
   */
  public SampleZodEntity buildSampleZodDto(final String email) {
    final SampleZodEntity dto = new SampleZodEntity();
    dto.setCode(RoadmapUnitTestConstant.SAMPLE_PRODUCT_SKU);
    dto.setEmail(email);
    dto.setPriority(RoadmapUnitTestConstant.PRIORITY_FIVE);
    dto.setAmount(new BigDecimal(RoadmapUnitTestConstant.SAMPLE_PRICE_99));
    return dto;
  }
}
