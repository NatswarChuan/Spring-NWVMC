package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.TestConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link DynamicSchemaProjectionHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class DynamicSchemaProjectionHelperTest {

  private DynamicSchemaProjectionHelper projectionHelper;
  private ObjectMapper objectMapper;


  @BeforeEach
  public void setUp() {
    objectMapper = new ObjectMapper();
    projectionHelper =
        new DynamicSchemaProjectionHelper(objectMapper, new EntityCloneSnapshotHelper());
  }

  @Test
  @DisplayName("applyProjection: Ignores null or empty inputs gracefully")
  public void applyProjection_NullOrEmptyInputs_NoAction() {
    projectionHelper.applyProjection(null, List.of("title"));
    final ApiResponse<String> response = ApiResponse.success(TestConstant.SAMPLE_CAT_NAME);
    projectionHelper.applyProjection(response, null);
    projectionHelper.applyProjection(response, Collections.emptyList());
    assertThat(response.getData()).isEqualTo(TestConstant.SAMPLE_CAT_NAME);
  }

  @Test
  @DisplayName("filterObjectFields: Retains requested fields and ID, nullifies others")
  public void filterObjectFields_ValidEntity_PreservesRequestedFieldsAndId() {
    final SampleProjectedEntity entity = SampleProjectedEntity.builder()
        .id("ID-12345")
        .title("Visible Title")
        .description("Visible Description")
        .internalNotes("Confidential Internal Note")
        .build();

    final Set<String> allowedFields = Set.of("id", "title");
    projectionHelper.filterObjectFields(entity, allowedFields);

    assertThat(entity.getId()).isEqualTo("ID-12345");
    assertThat(entity.getTitle()).isEqualTo("Visible Title");
    assertThat(entity.getDescription()).isNull();
    assertThat(entity.getInternalNotes()).isNull();
  }

  @Test
  @DisplayName("projectPageResponse: Iterates through content and applies sparse projection")
  public void projectPageResponse_PagedEntityList_AppliesProjectionToAllItems() {
    final SampleProjectedEntity item1 = SampleProjectedEntity.builder()
        .id("ID-1")
        .title("Item 1")
        .description("Desc 1")
        .internalNotes("Note 1")
        .build();
    final SampleProjectedEntity item2 = SampleProjectedEntity.builder()
        .id("ID-2")
        .title("Item 2")
        .description("Desc 2")
        .internalNotes("Note 2")
        .build();

    final PageResponse<SampleProjectedEntity> pageResponse = PageResponse.<SampleProjectedEntity>builder()
        .content(List.of(item1, item2))
        .pageNumber(0)
        .pageSize(10)
        .totalElements(2L)
        .totalPages(1)
        .build();

    projectionHelper.projectPageResponse(pageResponse, Set.of("id", "description"));

    final SampleProjectedEntity projected1 = pageResponse.getContent().get(0);
    assertThat(projected1).isNotSameAs(item1);
    assertThat(projected1.getId()).isEqualTo("ID-1");
    assertThat(projected1.getTitle()).isNull();
    assertThat(projected1.getDescription()).isEqualTo("Desc 1");
    assertThat(projected1.getInternalNotes()).isNull();
    assertThat(item1.getTitle()).isEqualTo("Item 1");

    final SampleProjectedEntity projected2 = pageResponse.getContent().get(1);
    assertThat(projected2).isNotSameAs(item2);
    assertThat(projected2.getId()).isEqualTo("ID-2");
    assertThat(projected2.getTitle()).isNull();
    assertThat(projected2.getDescription()).isEqualTo("Desc 2");
    assertThat(projected2.getInternalNotes()).isNull();
    assertThat(item2.getTitle()).isEqualTo("Item 2");
  }

  @Test
  @DisplayName("applyProjection: Automatically includes ID and projects copies without mutating cached entities")
  public void applyProjection_ApiResponseWithPage_AlwaysRetainsId() {
    final SampleProjectedEntity item = SampleProjectedEntity.builder()
        .id("ITEM-999")
        .title("Main Title")
        .description("Main Description")
        .internalNotes("Secret")
        .build();

    final PageResponse<SampleProjectedEntity> page = PageResponse.<SampleProjectedEntity>builder()
        .content(List.of(item))
        .pageNumber(0)
        .pageSize(5)
        .totalElements(1L)
        .totalPages(1)
        .build();

    final ApiResponse<PageResponse<SampleProjectedEntity>> apiResponse = ApiResponse.success(page);
    projectionHelper.applyProjection(apiResponse, List.of("title"));

    final SampleProjectedEntity projected = apiResponse.getData().getContent().get(0);
    assertThat(projected).isNotSameAs(item);
    assertThat(projected.getId()).isEqualTo("ITEM-999");
    assertThat(projected.getTitle()).isEqualTo("Main Title");
    assertThat(projected.getDescription()).isNull();
    assertThat(projected.getInternalNotes()).isNull();
    assertThat(item.getDescription()).isEqualTo("Main Description");
    assertThat(item.getInternalNotes()).isEqualTo("Secret");
  }

  @Test
  @DisplayName("applyProjection: Supports single entity and List payloads without mutating cached originals")
  public void applyProjection_SingleEntityAndList_NonMutating() {
    final SampleProjectedEntity item = SampleProjectedEntity.builder()
        .id("SINGLE-1")
        .title("Alpha")
        .description("Hidden Desc")
        .internalNotes("Top Secret")
        .build();

    final ApiResponse<SampleProjectedEntity> singleResp = ApiResponse.success(item);
    projectionHelper.applyProjection(singleResp, List.of("title"));
    assertThat(singleResp.getData()).isNotSameAs(item);
    assertThat(singleResp.getData().getTitle()).isEqualTo("Alpha");
    assertThat(singleResp.getData().getDescription()).isNull();
    assertThat(item.getDescription()).isEqualTo("Hidden Desc");

    final ApiResponse<List<SampleProjectedEntity>> listResp = ApiResponse.success(List.of(item));
    projectionHelper.applyProjection(listResp, List.of("description"));
    assertThat(listResp.getData().get(0)).isNotSameAs(item);
    assertThat(listResp.getData().get(0).getDescription()).isEqualTo("Hidden Desc");
    assertThat(listResp.getData().get(0).getTitle()).isNull();
    assertThat(item.getTitle()).isEqualTo("Alpha");
  }
}

