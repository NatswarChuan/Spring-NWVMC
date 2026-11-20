package io.github.natswarchuan.subresource.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Exhaustive unit test suite for {@link SubResourceCollectionFilterHelper}.
 *
 * <p>Validates in-memory collection filtering operators, ascending/descending sorting, and
 * out-of-bounds pagination boundaries.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SubResourceCollectionFilterHelperTest {

  private SubResourceCollectionFilterHelper collectionFilterHelper;

  /** Initializes fresh collection filter helper prior to each test case. */
  @BeforeEach
  public void setUp() {
    collectionFilterHelper = new SubResourceCollectionFilterHelper(new ControllerToApiProperties());
  }

  /**
   * Builds deterministic sample inventory dataset for filtering, sorting, and pagination tests.
   *
   * @return immutable sample item list
   */
  public List<SampleItem> createSampleDataset() {
    return List.of(
        SampleItem.builder()
            .id("1")
            .itemName("Alpha Laptop")
            .unitPrice(1200.0)
            .status("ACTIVE")
            .rating(5)
            .build(),
        SampleItem.builder()
            .id("2")
            .itemName("Beta Mouse")
            .unitPrice(25.0)
            .status("ACTIVE")
            .rating(4)
            .build(),
        SampleItem.builder()
            .id("3")
            .itemName("Gamma Monitor")
            .unitPrice(350.0)
            .status("DISCONTINUED")
            .rating(3)
            .build(),
        SampleItem.builder()
            .id("4")
            .itemName("Delta Headset")
            .unitPrice(75.0)
            .status("ACTIVE")
            .rating(null)
            .build(),
        SampleItem.builder()
            .id("5")
            .itemName("Epsilon Keyboard")
            .unitPrice(150.0)
            .status("PENDING")
            .rating(2)
            .build());
  }

  /** Verifies LIKE operator matches expected substring items. */
  @Test
  @DisplayName("Operator LIKE matches expected substring entries")
  public void filter_LikeOperator_ReturnsFilteredList() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto query =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("itemName")
                        .operator(FilterOperatorConstant.OP_LIKE)
                        .rawValue("Laptop")
                        .build()))
            .build();

    final PageResponse<SampleItem> page =
        collectionFilterHelper.filterAndPaginateCollection(dataset, query);
    assertThat(page.getContent()).hasSize(1);
  }

  /** Verifies GT and LTE numeric comparison filtering. */
  @Test
  @DisplayName("Operator GT and LTE numeric range evaluation")
  public void filter_NumericComparisons_EvaluatesCorrectly() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto gtQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("unitPrice")
                        .operator(FilterOperatorConstant.OP_GT)
                        .rawValue("300")
                        .build()))
            .build();
    final PageResponse<SampleItem> gtPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, gtQuery);
    assertThat(gtPage.getContent()).hasSize(2);

    final DynamicQueryRequestDto lteQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("unitPrice")
                        .operator(FilterOperatorConstant.OP_LTE)
                        .rawValue("75")
                        .build()))
            .build();
    final PageResponse<SampleItem> ltePage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, lteQuery);
    assertThat(ltePage.getContent()).hasSize(2);
  }

  /** Verifies IN and NOT_IN collection membership operators. */
  @Test
  @DisplayName("Operator IN and NOT IN collection membership evaluation")
  public void filter_InAndNotIn_EvaluatesCorrectly() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto inQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("status")
                        .operator(FilterOperatorConstant.OP_IN)
                        .rawValue("ACTIVE,PENDING")
                        .build()))
            .build();
    final PageResponse<SampleItem> inPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, inQuery);
    assertThat(inPage.getContent()).hasSize(4);

    final DynamicQueryRequestDto notInQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("status")
                        .operator(FilterOperatorConstant.OP_NOT_IN)
                        .rawValue("ACTIVE,PENDING")
                        .build()))
            .build();
    final PageResponse<SampleItem> notInPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, notInQuery);
    assertThat(notInPage.getContent()).hasSize(1);
  }

  /** Verifies NULL true/false evaluation on nullable numeric attributes. */
  @Test
  @DisplayName("Operator NULL checks true and false presence")
  public void filter_NullOperator_EvaluatesCorrectly() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto nullQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("rating")
                        .operator(FilterOperatorConstant.OP_NULL)
                        .rawValue("true")
                        .build()))
            .build();
    final PageResponse<SampleItem> nullPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, nullQuery);
    assertThat(nullPage.getContent()).hasSize(1);

    final DynamicQueryRequestDto notNullQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("rating")
                        .operator(FilterOperatorConstant.OP_NULL)
                        .rawValue("false")
                        .build()))
            .build();
    final PageResponse<SampleItem> notNullPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, notNullQuery);
    assertThat(notNullPage.getContent()).hasSize(4);
  }

  /** Verifies STARTS_WITH and ENDS_WITH string prefix/suffix matching. */
  @Test
  @DisplayName("Operator STARTS_WITH and ENDS_WITH evaluation")
  public void filter_PrefixSuffix_EvaluatesCorrectly() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto startsQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("itemName")
                        .operator(FilterOperatorConstant.OP_STARTS_WITH)
                        .rawValue("Alpha")
                        .build()))
            .build();
    final PageResponse<SampleItem> startsPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, startsQuery);
    assertThat(startsPage.getContent()).hasSize(1);

    final DynamicQueryRequestDto endsQuery =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath("itemName")
                        .operator(FilterOperatorConstant.OP_ENDS_WITH)
                        .rawValue("Mouse")
                        .build()))
            .build();
    final PageResponse<SampleItem> endsPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, endsQuery);
    assertThat(endsPage.getContent()).hasSize(1);
  }

  /** Verifies ASC and DESC sorting on numeric price values. */
  @Test
  @DisplayName("Sorting ASC and DESC evaluation on numeric and string fields")
  public void sort_AscAndDesc_SortsCorrectly() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto descQuery =
        DynamicQueryRequestDto.builder()
            .sortField("unitPrice")
            .sortDirection("DESC")
            .page(0)
            .size(10)
            .build();
    final PageResponse<SampleItem> descPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, descQuery);
    assertThat(descPage.getContent().get(0).getUnitPrice()).isEqualTo(1200.0);

    final DynamicQueryRequestDto ascQuery =
        DynamicQueryRequestDto.builder()
            .sortField("unitPrice")
            .sortDirection("ASC")
            .page(0)
            .size(10)
            .build();
    final PageResponse<SampleItem> ascPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, ascQuery);
    assertThat(ascPage.getContent().get(0).getUnitPrice()).isEqualTo(25.0);
  }

  /** Verifies out-of-range page request returns empty content safely. */
  @Test
  @DisplayName("Pagination boundary beyond total pages returns empty list without error")
  public void paginate_OutOfBounds_ReturnsEmptyListSafely() {
    final List<SampleItem> dataset = createSampleDataset();
    final DynamicQueryRequestDto outQuery =
        DynamicQueryRequestDto.builder().page(10).size(5).build();
    final PageResponse<SampleItem> outPage =
        collectionFilterHelper.filterAndPaginateCollection(dataset, outQuery);
    assertThat(outPage.getContent()).isEmpty();
    assertThat(outPage.getTotalElements()).isEqualTo(5);
    assertThat(outPage.isHasNext()).isFalse();
  }
}
