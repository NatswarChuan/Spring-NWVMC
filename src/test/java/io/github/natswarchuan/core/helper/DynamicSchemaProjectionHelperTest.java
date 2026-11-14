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

  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class SampleProjectedEntity {
    public String id;
    public String title;
    public String description;
    public String internalNotes;
  }

  @BeforeEach
  public void setUp() {
    objectMapper = new ObjectMapper();
    projectionHelper = new DynamicSchemaProjectionHelper(objectMapper);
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

    assertThat(item1.getId()).isEqualTo("ID-1");
    assertThat(item1.getTitle()).isNull();
    assertThat(item1.getDescription()).isEqualTo("Desc 1");
    assertThat(item1.getInternalNotes()).isNull();

    assertThat(item2.getId()).isEqualTo("ID-2");
    assertThat(item2.getTitle()).isNull();
    assertThat(item2.getDescription()).isEqualTo("Desc 2");
    assertThat(item2.getInternalNotes()).isNull();
  }

  @Test
  @DisplayName("applyProjection: Automatically includes ID in allowed fields")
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

    assertThat(item.getId()).isEqualTo("ITEM-999");
    assertThat(item.getTitle()).isEqualTo("Main Title");
    assertThat(item.getDescription()).isNull();
    assertThat(item.getInternalNotes()).isNull();
  }
}

