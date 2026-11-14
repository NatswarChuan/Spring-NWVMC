package io.github.natswarchuan.common.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

/**
 * Unit tests verifying {@link PageResponse} serialization, Spring Page mapping, and keyset cursor binding.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class PageResponseTest {

  @Test
  @DisplayName("Should return empty PageResponse when input Spring Page is null")
  void testFromPage_NullPage_ReturnsEmptyPageResponse() {
    final PageResponse<String> response = PageResponse.fromPage(null, null);

    assertThat(response).isNotNull();
    assertThat(response.getContent()).isEmpty();
    assertThat(response.getTotalElements()).isZero();
  }

  @Test
  @DisplayName("Should map Spring PageImpl properties accurately into PageResponse")
  void testFromPage_ValidPage_MapsAllAttributes() {
    final List<String> items = List.of("Item A", "Item B", "Item C");
    final PageRequest pageRequest = PageRequest.of(1, 3);
    final PageImpl<String> springPage = new PageImpl<>(items, pageRequest, 10);

    final PageResponse<String> response = PageResponse.fromPage(springPage, "cursor-uuidv7-abc");

    assertThat(response.getContent()).containsExactly("Item A", "Item B", "Item C");
    assertThat(response.getPageNumber()).isEqualTo(1);
    assertThat(response.getPageSize()).isEqualTo(3);
    assertThat(response.getTotalElements()).isEqualTo(10);
    assertThat(response.getTotalPages()).isEqualTo(4);
    assertThat(response.isHasNext()).isTrue();
    assertThat(response.getNextCursorId()).isEqualTo("cursor-uuidv7-abc");
  }

  @Test
  @DisplayName("Should support toBuilder pattern modifications")
  void testToBuilder_ModifiesAttributesSafely() {
    final PageResponse<String> original = PageResponse.<String>builder()
        .content(List.of("Alpha"))
        .pageNumber(0)
        .pageSize(10)
        .build();

    final PageResponse<String> modified = original.toBuilder()
        .nextCursorId("new-cursor-123")
        .build();

    assertThat(modified.getContent()).containsExactly("Alpha");
    assertThat(modified.getNextCursorId()).isEqualTo("new-cursor-123");
  }
}

