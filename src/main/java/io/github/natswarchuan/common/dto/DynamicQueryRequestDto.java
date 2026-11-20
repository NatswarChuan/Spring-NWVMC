package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * object group by toan bo parameter query list dong (Pagination, Keyset Cursor,
 * Sorting, Full-text Search and Dynamic Relationship Filters).
 *
 * <p>Dam bao method Service receives not qua 3 parameter by standard SonarQube.
 * @author NatswarChuan
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DynamicQueryRequestDto {

  @Builder.Default
  private int page = CommonConstant.DEFAULT_PAGE_NUMBER;

  @Builder.Default
  private int size = CommonConstant.DEFAULT_PAGE_SIZE;

  @Builder.Default
  private String sortField = CommonConstant.FIELD_ID;

  @Builder.Default
  private String sortDirection = CommonConstant.SORT_ASC;

  private String searchKeyword;

  @Builder.Default
  private List<String> searchFields = Collections.emptyList();

  private String afterCursorId;

  @Builder.Default
  private List<FilterCriteriaDto> filters = Collections.emptyList();

  @Builder.Default
  private Map<String, String> rawQueryParams = Collections.emptyMap();

  @Builder.Default
  private List<String> requestedFields = Collections.emptyList();

  @Builder.Default
  private List<String> expandRelations = Collections.emptyList();

  @Builder.Default
  private boolean skipEagerJoinFetches = false;
}

