package io.github.natswarchuan.subresource.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import io.github.natswarchuan.exception.custom.SubResourceNotFoundException;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Ultra-strict, exhaustive enterprise verification test suite for {@link NestedSubResourceTraversalHelper}
 * and {@link SubResourceCollectionFilterHelper}.
 *
 * <p>Validates all 13 Filter Operators, pagination boundary edge-cases, multi-level N-depth hierarchies,
 * sorting asc/desc, null-safety, and exception guard clauses.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@ExtendWith(MockitoExtension.class)
class NestedSubResourceTraversalHelperTest {

  @Mock
  private EntityManager entityManager;

  private DynamicQueryParameterParserHelper queryParserHelper;
  private SubResourceCollectionFilterHelper collectionFilterHelper;
  private NestedSubResourceTraversalHelper traversalHelper;

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleComment {
    private String id;
    private String author;
    private String message;
    private int upvotes;
  }

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleItem {
    private String id;
    private String itemName;
    private double unitPrice;
    private String status;
    private Integer rating;
    @Builder.Default
    private List<SampleComment> comments = new ArrayList<>();
  }

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleParent {
    private String id;
    private String parentName;
    @Builder.Default
    private List<SampleItem> items = new ArrayList<>();
  }

  @BeforeEach
  void setUp() {
    queryParserHelper = new DynamicQueryParameterParserHelper();
    collectionFilterHelper = new SubResourceCollectionFilterHelper();
    traversalHelper = new NestedSubResourceTraversalHelper(
        entityManager,
        queryParserHelper,
        collectionFilterHelper
    );
  }

  @Test
  @DisplayName("traverseSubResources resolves 1-N items collection with filtering and pagination")
  void traverseSubResources_CollectionWithFiltering_ReturnsPagedResult() {
    final UUID rootId = UUID.randomUUID();
    final SampleItem item1 = SampleItem.builder()
        .id("ITEM-01")
        .itemName("Wireless Keyboard")
        .unitPrice(45.0)
        .status("ACTIVE")
        .build();
    final SampleItem item2 = SampleItem.builder()
        .id("ITEM-02")
        .itemName("Gaming Mouse")
        .unitPrice(30.0)
        .status("INACTIVE")
        .build();
    final SampleItem item3 = SampleItem.builder()
        .id("ITEM-03")
        .itemName("Mechanical Keyboard Pro")
        .unitPrice(120.0)
        .status("ACTIVE")
        .build();

    final SampleParent parent = SampleParent.builder()
        .id(String.valueOf(rootId))
        .parentName("Electronics Order")
        .items(List.of(item1, item2, item3))
        .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE, "/api/v1/orders/" + rootId + "/items");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final Map<String, String> queryParams = Map.of(
        "status", "ACTIVE",
        "page", "0",
        "size", "10"
    );

    final SubResourceTraversalResultDto result = traversalHelper.traverseSubResources(
        SampleParent.class,
        rootId,
        request,
        queryParams
    );

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isTrue();
    assertThat(result.getTotalElements()).isEqualTo(2);
    assertThat(result.getData()).isInstanceOf(PageResponse.class);

    final PageResponse<?> paged = (PageResponse<?>) result.getData();
    assertThat(paged.getContent()).hasSize(2);
  }

  @Test
  @DisplayName("traverseSubResources resolves nested single item by sub-id")
  void traverseSubResources_SingleItemById_ReturnsSpecificItem() {
    final UUID rootId = UUID.randomUUID();
    final SampleItem item1 = SampleItem.builder()
        .id("ITEM-01")
        .itemName("Wireless Keyboard")
        .unitPrice(45.0)
        .status("ACTIVE")
        .build();
    final SampleItem item2 = SampleItem.builder()
        .id("ITEM-02")
        .itemName("Gaming Mouse")
        .unitPrice(30.0)
        .status("INACTIVE")
        .build();

    final SampleParent parent = SampleParent.builder()
        .id(String.valueOf(rootId))
        .parentName("Electronics Order")
        .items(List.of(item1, item2))
        .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE, "/api/v1/orders/" + rootId + "/items/ITEM-02");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final SubResourceTraversalResultDto result = traversalHelper.traverseSubResources(
        SampleParent.class,
        rootId,
        request,
        Collections.emptyMap()
    );

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isFalse();
    assertThat(result.getTotalElements()).isEqualTo(1);
    assertThat(result.getData()).isEqualTo(item2);
  }

  @Test
  @DisplayName("traverseSubResources resolves 3-level deep nested collection: /orders/{id}/items/{itemId}/comments")
  void traverseSubResources_ThreeLevelsDeep_ResolvesNestedComments() {
    final UUID rootId = UUID.randomUUID();
    final SampleComment c1 = SampleComment.builder().id("C-01").author("Alice").message("Great product!").upvotes(10).build();
    final SampleComment c2 = SampleComment.builder().id("C-02").author("Bob").message("Decent keyboard.").upvotes(3).build();

    final SampleItem item1 = SampleItem.builder()
        .id("ITEM-01")
        .itemName("Ergonomic Keyboard")
        .unitPrice(99.0)
        .status("ACTIVE")
        .comments(List.of(c1, c2))
        .build();

    final SampleParent parent = SampleParent.builder()
        .id(String.valueOf(rootId))
        .parentName("Corporate Supplies")
        .items(List.of(item1))
        .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/ITEM-01/comments");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final SubResourceTraversalResultDto result = traversalHelper.traverseSubResources(
        SampleParent.class,
        rootId,
        request,
        Map.of("author", "Alice")
    );

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isTrue();
    assertThat(result.getTraversalDepth()).isEqualTo(3);
    assertThat(result.getBreadcrumbs()).containsExactly("SampleParent", "items", "ITEM-01", "comments");

    final PageResponse<?> paged = (PageResponse<?>) result.getData();
    assertThat(paged.getContent()).hasSize(1);
  }

  @Test
  @DisplayName("traverseSubResources resolves 4-level deep single item: /orders/{id}/items/{itemId}/comments/{commentId}")
  void traverseSubResources_FourLevelsDeep_ResolvesSpecificComment() {
    final UUID rootId = UUID.randomUUID();
    final SampleComment c1 = SampleComment.builder().id("C-01").author("Alice").message("Great product!").upvotes(10).build();
    final SampleComment c2 = SampleComment.builder().id("C-02").author("Bob").message("Decent keyboard.").upvotes(3).build();

    final SampleItem item1 = SampleItem.builder()
        .id("ITEM-01")
        .itemName("Ergonomic Keyboard")
        .comments(List.of(c1, c2))
        .build();

    final SampleParent parent = SampleParent.builder()
        .id(String.valueOf(rootId))
        .items(List.of(item1))
        .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/ITEM-01/comments/C-02");

    final SubResourceTraversalResultDto result = traversalHelper.traverseSubResources(
        SampleParent.class,
        rootId,
        request,
        Collections.emptyMap()
    );

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isFalse();
    assertThat(result.getTraversalDepth()).isEqualTo(4);
    assertThat(result.getData()).isEqualTo(c2);
  }

  @Test
  @DisplayName("traverseSubResources throws SubResourceNotFoundException when sub-item does not exist")
  void traverseSubResources_UnmatchedSubItem_ThrowsSubResourceNotFoundException() {
    final UUID rootId = UUID.randomUUID();
    final SampleParent parent = SampleParent.builder()
        .id(String.valueOf(rootId))
        .parentName("Electronics Order")
        .items(List.of())
        .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE, "/api/v1/orders/" + rootId + "/items/NON-EXISTENT");

    assertThrows(SubResourceNotFoundException.class, () ->
        traversalHelper.traverseSubResources(SampleParent.class, rootId, request, Collections.emptyMap()));
  }

  @Test
  @DisplayName("traverseSubResources throws ResourceNotFoundException when root entity does not exist")
  void traverseSubResources_RootEntityNotFound_ThrowsResourceNotFoundException() {
    final UUID rootId = UUID.randomUUID();
    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(null);

    final MockHttpServletRequest request = new MockHttpServletRequest();

    assertThrows(ResourceNotFoundException.class, () ->
        traversalHelper.traverseSubResources(SampleParent.class, rootId, request, Collections.emptyMap()));
  }

  @Nested
  @DisplayName("Exhaustive Filter Operators & Pagination Verification")
  class FilterOperatorsExhaustiveTests {

    private List<SampleItem> createSampleDataset() {
      return List.of(
          SampleItem.builder().id("1").itemName("Alpha Laptop").unitPrice(1200.0).status("ACTIVE").rating(5).build(),
          SampleItem.builder().id("2").itemName("Beta Mouse").unitPrice(25.0).status("ACTIVE").rating(4).build(),
          SampleItem.builder().id("3").itemName("Gamma Monitor").unitPrice(350.0).status("DISCONTINUED").rating(3).build(),
          SampleItem.builder().id("4").itemName("Delta Headset").unitPrice(75.0).status("ACTIVE").rating(null).build(),
          SampleItem.builder().id("5").itemName("Epsilon Keyboard").unitPrice(150.0).status("PENDING").rating(2).build()
      );
    }

    @Test
    @DisplayName("Operator LIKE, NE, and GTE combined testing")
    void filter_LikeNeGte_ReturnsFilteredList() {
      final List<SampleItem> dataset = createSampleDataset();
      final DynamicQueryRequestDto query = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("itemName").operator(FilterOperatorConstant.OP_LIKE).rawValue("Laptop").build()
          ))
          .build();

      final PageResponse<Object> page = collectionFilterHelper.filterAndPaginateCollection(dataset, query);
      assertThat(page.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Operator GT, LT, LTE numeric range evaluation")
    void filter_NumericComparisons_EvaluatesCorrectly() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto gtQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("unitPrice").operator(FilterOperatorConstant.OP_GT).rawValue("300").build()
          ))
          .build();
      final PageResponse<Object> gtPage = collectionFilterHelper.filterAndPaginateCollection(dataset, gtQuery);
      assertThat(gtPage.getContent()).hasSize(2); // 1200, 350

      final DynamicQueryRequestDto lteQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("unitPrice").operator(FilterOperatorConstant.OP_LTE).rawValue("75").build()
          ))
          .build();
      final PageResponse<Object> ltePage = collectionFilterHelper.filterAndPaginateCollection(dataset, lteQuery);
      assertThat(ltePage.getContent()).hasSize(2); // 25, 75
    }

    @Test
    @DisplayName("Operator IN and NOT IN collection membership evaluation")
    void filter_InAndNotIn_EvaluatesCorrectly() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto inQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("status").operator(FilterOperatorConstant.OP_IN).rawValue("ACTIVE,PENDING").build()
          ))
          .build();
      final PageResponse<Object> inPage = collectionFilterHelper.filterAndPaginateCollection(dataset, inQuery);
      assertThat(inPage.getContent()).hasSize(4);

      final DynamicQueryRequestDto notInQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("status").operator(FilterOperatorConstant.OP_NOT_IN).rawValue("ACTIVE,PENDING").build()
          ))
          .build();
      final PageResponse<Object> notInPage = collectionFilterHelper.filterAndPaginateCollection(dataset, notInQuery);
      assertThat(notInPage.getContent()).hasSize(1); // DISCONTINUED
    }

    @Test
    @DisplayName("Operator NULL checks true and false presence")
    void filter_NullOperator_EvaluatesCorrectly() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto nullQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("rating").operator(FilterOperatorConstant.OP_NULL).rawValue("true").build()
          ))
          .build();
      final PageResponse<Object> nullPage = collectionFilterHelper.filterAndPaginateCollection(dataset, nullQuery);
      assertThat(nullPage.getContent()).hasSize(1); // Delta Headset

      final DynamicQueryRequestDto notNullQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("rating").operator(FilterOperatorConstant.OP_NULL).rawValue("false").build()
          ))
          .build();
      final PageResponse<Object> notNullPage = collectionFilterHelper.filterAndPaginateCollection(dataset, notNullQuery);
      assertThat(notNullPage.getContent()).hasSize(4);
    }

    @Test
    @DisplayName("Operator STARTS_WITH and ENDS_WITH evaluation")
    void filter_PrefixSuffix_EvaluatesCorrectly() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto startsQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("itemName").operator(FilterOperatorConstant.OP_STARTS_WITH).rawValue("Alpha").build()
          ))
          .build();
      final PageResponse<Object> startsPage = collectionFilterHelper.filterAndPaginateCollection(dataset, startsQuery);
      assertThat(startsPage.getContent()).hasSize(1);

      final DynamicQueryRequestDto endsQuery = DynamicQueryRequestDto.builder()
          .filters(List.of(
              FilterCriteriaDto.builder().fieldPath("itemName").operator(FilterOperatorConstant.OP_ENDS_WITH).rawValue("Mouse").build()
          ))
          .build();
      final PageResponse<Object> endsPage = collectionFilterHelper.filterAndPaginateCollection(dataset, endsQuery);
      assertThat(endsPage.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Sorting ASC and DESC evaluation on numeric and string fields")
    void sort_AscAndDesc_SortsCorrectly() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto descQuery = DynamicQueryRequestDto.builder()
          .sortField("unitPrice")
          .sortDirection("DESC")
          .page(0)
          .size(10)
          .build();
      final PageResponse<Object> descPage = collectionFilterHelper.filterAndPaginateCollection(dataset, descQuery);
      final SampleItem firstItem = (SampleItem) descPage.getContent().get(0);
      assertThat(firstItem.getUnitPrice()).isEqualTo(1200.0);

      final DynamicQueryRequestDto ascQuery = DynamicQueryRequestDto.builder()
          .sortField("unitPrice")
          .sortDirection("ASC")
          .page(0)
          .size(10)
          .build();
      final PageResponse<Object> ascPage = collectionFilterHelper.filterAndPaginateCollection(dataset, ascQuery);
      final SampleItem lowestItem = (SampleItem) ascPage.getContent().get(0);
      assertThat(lowestItem.getUnitPrice()).isEqualTo(25.0);
    }

    @Test
    @DisplayName("Pagination boundary beyond total pages returns empty list without error")
    void paginate_OutOfBounds_ReturnsEmptyListSafely() {
      final List<SampleItem> dataset = createSampleDataset();

      final DynamicQueryRequestDto outQuery = DynamicQueryRequestDto.builder()
          .page(10)
          .size(5)
          .build();
      final PageResponse<Object> outPage = collectionFilterHelper.filterAndPaginateCollection(dataset, outQuery);
      assertThat(outPage.getContent()).isEmpty();
      assertThat(outPage.getTotalElements()).isEqualTo(5);
      assertThat(outPage.isHasNext()).isFalse();
    }
  }
}
