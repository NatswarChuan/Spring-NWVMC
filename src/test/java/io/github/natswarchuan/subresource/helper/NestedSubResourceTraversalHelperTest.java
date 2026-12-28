package io.github.natswarchuan.subresource.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalRequestDto;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import jakarta.persistence.EntityManager;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Exhaustive enterprise verification test suite for {@link NestedSubResourceTraversalHelper}.
 *
 * <p>Validates multi-level N-depth hierarchies, collection vs single-item traversal, UUIDv7 root
 * resolution, and fail-fast exception guard clauses.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@ExtendWith(MockitoExtension.class)
public class NestedSubResourceTraversalHelperTest {

  @Mock private EntityManager entityManager;

  private DynamicQueryParameterParserHelper queryParserHelper;
  private SubResourceCollectionFilterHelper collectionFilterHelper;
  private NestedSubResourceTraversalHelper traversalHelper;

  /** Initializes fresh helpers prior to each test case. */
  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    queryParserHelper = new DynamicQueryParameterParserHelper(properties);
    collectionFilterHelper = new SubResourceCollectionFilterHelper(properties);
    traversalHelper =
        new NestedSubResourceTraversalHelper(entityManager, queryParserHelper, collectionFilterHelper);
  }

  /** Verifies 1-N items collection traversal with filtering and pagination. */
  @Test
  @DisplayName("traverseSubResources resolves 1-N items collection with filtering and pagination")
  public void traverseSubResources_CollectionWithFiltering_ReturnsPagedResult() {
    final UUID rootId = UuidUtil.generateUuidV7();
    final SampleItem item1 =
        SampleItem.builder().id("ITEM-01").itemName("Wireless Keyboard").unitPrice(45.0).status("ACTIVE").build();
    final SampleItem item2 =
        SampleItem.builder().id("ITEM-02").itemName("Gaming Mouse").unitPrice(30.0).status("INACTIVE").build();
    final SampleItem item3 =
        SampleItem.builder()
            .id("ITEM-03")
            .itemName("Mechanical Keyboard Pro")
            .unitPrice(120.0)
            .status("ACTIVE")
            .build();
    final SampleParent parent =
        SampleParent.builder()
            .id(String.valueOf(rootId))
            .parentName("Electronics Order")
            .items(List.of(item1, item2, item3))
            .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(
        HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE, "/api/v1/orders/" + rootId + "/items");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final Map<String, String> queryParams = Map.of("status", "ACTIVE", "page", "0", "size", "10");
    final SubResourceTraversalResultDto result =
        traversalHelper.traverseSubResources(
            SubResourceTraversalRequestDto.<SampleParent>builder()
                .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(queryParams).build());

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isTrue();
    assertThat(result.getTotalElements()).isEqualTo(2);
    assertThat(result.getData()).isInstanceOf(PageResponse.class);
    final PageResponse<?> paged = (PageResponse<?>) result.getData();
    assertThat(paged.getContent()).hasSize(2);
  }

  /** Verifies 2-level nested single-item lookup by sub-resource identifier. */
  @Test
  @DisplayName("traverseSubResources resolves nested single item by sub-id")
  public void traverseSubResources_SingleItemById_ReturnsSpecificItem() {
    final UUID rootId = UuidUtil.generateUuidV7();
    final SampleItem item1 =
        SampleItem.builder().id("ITEM-01").itemName("Wireless Keyboard").unitPrice(45.0).status("ACTIVE").build();
    final SampleItem item2 =
        SampleItem.builder().id("ITEM-02").itemName("Gaming Mouse").unitPrice(30.0).status("INACTIVE").build();
    final SampleParent parent =
        SampleParent.builder()
            .id(String.valueOf(rootId))
            .parentName("Electronics Order")
            .items(List.of(item1, item2))
            .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(
        HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/ITEM-02");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final SubResourceTraversalResultDto result =
        traversalHelper.traverseSubResources(
            SubResourceTraversalRequestDto.<SampleParent>builder()
                .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(Collections.emptyMap()).build());

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isFalse();
    assertThat(result.getTotalElements()).isEqualTo(1);
    assertThat(result.getData()).isEqualTo(item2);
  }

  /** Verifies 3-level nested collection traversal across order items comments. */
  @Test
  @DisplayName(
      "traverseSubResources resolves 3-level deep nested collection: /orders/{id}/items/{itemId}/comments")
  public void traverseSubResources_ThreeLevelsDeep_ResolvesNestedComments() {
    final UUID rootId = UuidUtil.generateUuidV7();
    final SampleComment c1 =
        SampleComment.builder().id("C-01").author("Alice").message("Great product!").upvotes(10).build();
    final SampleComment c2 =
        SampleComment.builder().id("C-02").author("Bob").message("Decent keyboard.").upvotes(3).build();
    final SampleItem item1 =
        SampleItem.builder()
            .id("ITEM-01")
            .itemName("Ergonomic Keyboard")
            .unitPrice(99.0)
            .status("ACTIVE")
            .comments(List.of(c1, c2))
            .build();
    final SampleParent parent =
        SampleParent.builder()
            .id(String.valueOf(rootId))
            .parentName("Corporate Supplies")
            .items(List.of(item1))
            .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(
        HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/ITEM-01/comments");
    request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/orders/{id}/**");

    final SubResourceTraversalResultDto result =
        traversalHelper.traverseSubResources(
            SubResourceTraversalRequestDto.<SampleParent>builder()
                .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(Map.of("author", "Alice")).build());

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isTrue();
    assertThat(result.getTraversalDepth()).isEqualTo(3);
    assertThat(result.getBreadcrumbs()).containsExactly("SampleParent", "items", "ITEM-01", "comments");
    final PageResponse<?> paged = (PageResponse<?>) result.getData();
    assertThat(paged.getContent()).hasSize(1);
  }

  /** Verifies 4-level deep single item resolution. */
  @Test
  @DisplayName(
      "traverseSubResources resolves 4-level deep single item: /orders/{id}/items/{itemId}/comments/{commentId}")
  public void traverseSubResources_FourLevelsDeep_ResolvesSpecificComment() {
    final UUID rootId = UuidUtil.generateUuidV7();
    final SampleComment c1 =
        SampleComment.builder().id("C-01").author("Alice").message("Great product!").upvotes(10).build();
    final SampleComment c2 =
        SampleComment.builder().id("C-02").author("Bob").message("Decent keyboard.").upvotes(3).build();
    final SampleItem item1 =
        SampleItem.builder()
            .id("ITEM-01")
            .itemName("Ergonomic Keyboard")
            .comments(List.of(c1, c2))
            .build();
    final SampleParent parent =
        SampleParent.builder().id(String.valueOf(rootId)).items(List.of(item1)).build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(
        HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/ITEM-01/comments/C-02");

    final SubResourceTraversalResultDto result =
        traversalHelper.traverseSubResources(
            SubResourceTraversalRequestDto.<SampleParent>builder()
                .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(Collections.emptyMap()).build());

    assertThat(result).isNotNull();
    assertThat(result.isCollection()).isFalse();
    assertThat(result.getTraversalDepth()).isEqualTo(4);
    assertThat(result.getData()).isEqualTo(c2);
  }

  /** Verifies unmatched sub-item identifier throws {@link SubResourceNotFoundException}. */
  @Test
  @DisplayName("traverseSubResources throws SubResourceNotFoundException when sub-item does not exist")
  public void traverseSubResources_UnmatchedSubItem_ThrowsSubResourceNotFoundException() {
    final UUID rootId = UuidUtil.generateUuidV7();
    final SampleParent parent =
        SampleParent.builder()
            .id(String.valueOf(rootId))
            .parentName("Electronics Order")
            .items(List.of())
            .build();

    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(parent);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setAttribute(
        HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
        "/api/v1/orders/" + rootId + "/items/NON-EXISTENT");

    assertThrows(
        SubResourceNotFoundException.class,
        () ->
            traversalHelper.traverseSubResources(
                SubResourceTraversalRequestDto.<SampleParent>builder()
                    .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(Collections.emptyMap()).build()));
  }

  /** Verifies missing root entity throws {@link ResourceNotFoundException}. */
  @Test
  @DisplayName("traverseSubResources throws ResourceNotFoundException when root entity does not exist")
  public void traverseSubResources_RootEntityNotFound_ThrowsResourceNotFoundException() {
    final UUID rootId = UuidUtil.generateUuidV7();
    Mockito.when(entityManager.find(SampleParent.class, rootId)).thenReturn(null);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    assertThrows(
        ResourceNotFoundException.class,
        () ->
            traversalHelper.traverseSubResources(
                SubResourceTraversalRequestDto.<SampleParent>builder()
                    .rootEntityClass(SampleParent.class).rootId(rootId).request(request).queryParams(Collections.emptyMap()).build()));
  }
}
