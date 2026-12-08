package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.testapp.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link DynamicJpaEnterpriseOperationsHelper} and {@link DynamicDerivedQueryHelper}.
 *
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class DynamicJpaEnterpriseOperationsHelperTest {

  @Mock
  private EntityManager entityManager;

  @Mock
  private DynamicJpaExecutionHelper jpaExecutionHelper;

  @Mock
  private DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;

  @Mock
  private EntityBusinessRuleEngineHelper businessRuleEngineHelper;

  @Mock
  private Tuple tuple;

  private DynamicDerivedQueryHelper derivedQueryHelper;
  private DynamicJpaEnterpriseOperationsHelper enterpriseHelper;

  @BeforeEach
  public void setUp() {
    derivedQueryHelper = new DynamicDerivedQueryHelper(jpaExecutionHelper);
    enterpriseHelper = new DynamicJpaEnterpriseOperationsHelper(
        entityManager,
        jpaExecutionHelper,
        predicateBuilderHelper,
        businessRuleEngineHelper,
        derivedQueryHelper
    );
  }

  @Test
  @DisplayName("executeExistsQuery: returns true when count > 0 and false when count == 0")
  public void executeExistsQuery_WithCount_ReturnsExpectedBoolean() {
    final DynamicQueryRequestDto queryDto = DynamicQueryRequestDto.builder().build();
    given(jpaExecutionHelper.executeCountQuery(Product.class, queryDto))
        .willReturn(TestConstant.LONG_ONE)
        .willReturn(CommonConstant.ZERO_LONG);

    assertThat(enterpriseHelper.executeExistsQuery(Product.class, queryDto)).isTrue();
    assertThat(enterpriseHelper.executeExistsQuery(Product.class, queryDto)).isFalse();
  }

  @Test
  @DisplayName("validateFieldPathNotBlank: Nem InvalidParameterException when fieldPath null or rong")
  public void validateFieldPathNotBlank_NullOrBlank_ThrowsInvalidParameterException() {
    assertThatThrownBy(() -> enterpriseHelper.validateFieldPathNotBlank(null))
        .isInstanceOf(InvalidParameterException.class);
    assertThatThrownBy(() -> enterpriseHelper.validateFieldPathNotBlank(CommonConstant.EMPTY_STRING))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("buildAggregateDtoFromTuple & normalize helpers: childvert chinh xac ca when has value and when null")
  public void buildAggregateDtoFromTuple_ValidAndNullValues_NormalizesCorrectly() {
    given(tuple.get(CommonConstant.ZERO, Long.class)).willReturn(TestConstant.LONG_TWO);
    given(tuple.get(CommonConstant.ONE, BigDecimal.class)).willReturn(BigDecimal.TEN);
    given(tuple.get(CommonConstant.TWO, Double.class)).willReturn(TestConstant.DOUBLE_FIVE);
    given(tuple.get(CommonConstant.THREE, BigDecimal.class)).willReturn(BigDecimal.ONE);
    given(tuple.get(CommonConstant.FOUR, BigDecimal.class)).willReturn(BigDecimal.TEN);

    final AggregateResponseDto result = enterpriseHelper.buildAggregateDtoFromTuple(
        CommonConstant.FIELD_ID,
        tuple
    );
    assertThat(result.getCount()).isEqualTo(TestConstant.LONG_TWO);
    assertThat(result.getSum()).isEqualByComparingTo(BigDecimal.TEN);
    assertThat(result.getAverage())
        .isEqualByComparingTo(BigDecimal.valueOf(TestConstant.DOUBLE_FIVE));
    assertThat(result.getMin()).isEqualByComparingTo(BigDecimal.ONE);
    assertThat(result.getMax()).isEqualByComparingTo(BigDecimal.TEN);

    assertThat(enterpriseHelper.normalizeLong(null)).isZero();
    assertThat(enterpriseHelper.normalizeBigDecimal(null)).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(enterpriseHelper.convertDoubleToBigDecimal(null))
        .isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  @DisplayName("executeSoftOrHardDelete & executeBatchDelete: annotated with deleted=true for entity extends BaseAuditEntity")
  public void executeSoftOrHardDeleteAndBatchDelete_ExistingAuditEntity_MarksSoftDeleted() {
    final UUID id = UuidUtil.generateUuidV7();
    final Product existing = Product.builder()
        .id(id)
        .sku(CommonConstant.STATUS_ACTIVE)
        .deleted(Boolean.FALSE)
        .build();
    given(jpaExecutionHelper.findByIdWithEagerRelations(Product.class, id))
        .willReturn(Optional.of(existing));

    enterpriseHelper.executeBatchDelete(Product.class, List.of(id));
    assertThat(existing.getDeleted()).isTrue();
    verify(businessRuleEngineHelper).validateBeforeDelete(Product.class, existing);
    verify(entityManager).merge(existing);
    verify(entityManager).flush();

    enterpriseHelper.executeBatchDelete(Product.class, null);
  }

  @Test
  @DisplayName("executeDerivedControllerQuery: supports multi-condition And, operator suffixes, OrderBy, and associations")
  public void executeDerivedControllerQuery_MultiConditionAndOrderBy_ExecutesCorrectly() {
    final Product sample = Product.builder().sku(CommonConstant.STATUS_ACTIVE).build();

    given(jpaExecutionHelper.fetchMatchingRecords(
        eq(Product.class),
        any(DynamicQueryRequestDto.class),
        eq(true)
    )).willReturn(List.of(sample));
    given(jpaExecutionHelper.fetchMatchingRecords(
        eq(Product.class),
        any(DynamicQueryRequestDto.class),
        eq(false)
    )).willReturn(List.of(sample));
    given(jpaExecutionHelper.executeCountQuery(
        eq(Product.class),
        any(DynamicQueryRequestDto.class)
    )).willReturn(TestConstant.LONG_ONE);

    final Product singleResult = enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_FIND_BY_STATUS,
        CommonConstant.STATUS_ACTIVE
    );
    assertThat(singleResult).isSameAs(sample);

    final String[] complexArgs = {BigDecimal.TEN.toPlainString(), CommonConstant.STATUS_ACTIVE};
    final List<Product> listResult = enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_FIND_ALL_COMPLEX,
        complexArgs
    );
    assertThat(listResult).isEqualTo(List.of(sample));

    final DynamicQueryRequestDto multiDto = derivedQueryHelper.buildDerivedQueryDto(
        Product.class,
        TestConstant.EXPR_COMPLEX,
        complexArgs
    );
    assertThat(multiDto.getFilters()).hasSize(CommonConstant.TWO);
    assertThat(multiDto.getFilters().get(CommonConstant.ZERO).getOperator())
        .isEqualTo(FilterOperatorConstant.OP_GTE);
    assertThat(multiDto.getFilters().get(CommonConstant.ONE).getFieldPath())
        .isEqualTo(TestConstant.EXPECTED_CATEGORY_CODE_FIELD);
    assertThat(multiDto.getSortDirection()).isEqualTo(CommonConstant.SORT_DESC);

    final Long countResult = enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_COUNT_BY_STATUS,
        CommonConstant.STATUS_ACTIVE
    );
    assertThat(countResult).isEqualTo(TestConstant.LONG_ONE);

    final Boolean existsResult = enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_EXISTS_BY_STATUS,
        CommonConstant.STATUS_ACTIVE
    );
    assertThat(existsResult).isTrue();

    assertThatThrownBy(() -> enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_UNSUPPORTED,
        CommonConstant.STATUS_ACTIVE
    )).isInstanceOf(ProxyInvocationException.class);
  }

  @Test
  @DisplayName("executeDerivedControllerQuery: throws ResourceNotFoundException when findBy finds no records")
  public void executeDerivedControllerQuery_FindByEmpty_ThrowsResourceNotFoundException() {
    given(jpaExecutionHelper.fetchMatchingRecords(
        eq(Product.class),
        any(DynamicQueryRequestDto.class),
        eq(true)
    )).willReturn(List.of());

    assertThatThrownBy(() -> enterpriseHelper.executeDerivedControllerQuery(
        Product.class,
        TestConstant.METHOD_FIND_BY_STATUS,
        CommonConstant.STATUS_ACTIVE
    )).isInstanceOf(ResourceNotFoundException.class);
  }
}
