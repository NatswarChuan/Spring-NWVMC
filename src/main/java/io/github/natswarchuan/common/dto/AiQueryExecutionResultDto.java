package io.github.natswarchuan.common.dto;

import io.github.natswarchuan.common.response.PageResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the structured interpretation and database execution
 * results generated from a natural language query.
 *
 * @param <T> content payload item type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiQueryExecutionResultDto<T> {

  /**
   * Human-readable explanation of how the natural language prompt was interpreted.
   */
  private String interpretedQuery;

  /**
   * List of dynamic criteria filters generated and executed against the persistence store.
   */
  private List<FilterCriteriaDto> appliedFilters;

  /**
   * Typed paginated database query results matching the generated filter criteria.
   */
  private PageResponse<T> pageData;
}
