package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties container governing runtime Query DoS guardrails across dynamic
 * search, JPA Criteria relation joins, sorting, and sub-resource collection filtering.
 *
 * <p>Bound cleanly under {@code app.framework.query-guardrails.*} to protect database resources
 * from abusive deep join paths, unbounded filter expressions, and excessive page requests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Setter
@AutoConfigurationBean(prefix = QueryGuardrailConstant.CONFIG_PREFIX_QUERY_GUARDRAILS)
public class QueryGuardrailProperties {

  /** Maximum number of dot-separated relationship joins permitted in dynamic filters or sort keys. */
  private int maxJoinDepth = QueryGuardrailConstant.DEFAULT_MAX_JOIN_DEPTH;

  /** Maximum number of individual filter predicates allowed per dynamic query API request. */
  private int maxFilterCriteria = QueryGuardrailConstant.DEFAULT_MAX_FILTER_CRITERIA;

  /** Maximum page size enforced across dynamic collection pagination requests. */
  private int maxPageSize = QueryGuardrailConstant.DEFAULT_MAX_PAGE_SIZE;

  /** Safety ceiling applied to unpaged collection fetches such as {@code GET /all}. */
  private int maxUnpagedFetchLimit = QueryGuardrailConstant.DEFAULT_MAX_UNPAGED_FETCH_LIMIT;

  /** Controls whether singular associations are eagerly JOIN FETCHed by default when {@code ?expand=} is omitted. */
  private boolean eagerFetchSingularRelations = true;

  /** Optional allowlist of entity field paths permitted for dynamic filtering (empty means all safe paths). */
  private List<String> allowedFilterFields = new ArrayList<>();

  /** Optional allowlist of entity field paths permitted for dynamic sorting (empty means all safe paths). */
  private List<String> allowedSortFields = new ArrayList<>();
}
