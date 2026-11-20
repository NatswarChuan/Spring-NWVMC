package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying dynamic URL query parameter parsing, sanitization, and security guard checks.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DynamicQueryParameterParserHelperTest {

  private final DynamicQueryParameterParserHelper parser =
      new DynamicQueryParameterParserHelper(new ControllerToApiProperties());

  @Test
  @DisplayName("Should normalize negative or zero page and size parameters to valid boundaries")
  void testParseQueryRequest_NormalizesPagingParameters() {
    final DynamicQueryRequestDto result = parser.parseQueryRequest(-5, 0, null);

    assertThat(result.getPage()).isZero();
    assertThat(result.getSize()).isEqualTo(20);
    assertThat(result.getFilters()).isEmpty();
  }

  @Test
  @DisplayName("Should parse sort field, sort direction, and search keyword accurately")
  void testParseQueryRequest_ExtractsSortingAndSearch() {
    final Map<String, String> params = new HashMap<>();
    params.put("sort", "createdDate");
    params.put("dir", "desc");
    params.put("search", "enterprise");
    params.put("searchFields", "title,description");
    params.put("fields", "id,title,status");

    final DynamicQueryRequestDto result = parser.parseQueryRequest(1, 50, params);

    assertThat(result.getPage()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(50);
    assertThat(result.getSortField()).isEqualTo("createdDate");
    assertThat(result.getSortDirection()).isEqualTo("desc");
    assertThat(result.getSearchKeyword()).isEqualTo("enterprise");
    assertThat(result.getSearchFields()).containsExactly("title", "description");
    assertThat(result.getRequestedFields()).containsExactly("id", "title", "status");
  }

  @Test
  @DisplayName("Should parse dynamic filter operators (eq, gt, in, like) into FilterCriteriaDto")
  void testParseQueryRequest_ExtractsFilterOperators() {
    final Map<String, String> params = new HashMap<>();
    params.put("status", "ACTIVE");
    params.put("price.gt", "100.50");
    params.put("category.in", "ELECTRONICS,CLOTHING");
    params.put("sku.like", "PROMO");

    final DynamicQueryRequestDto result = parser.parseQueryRequest(0, 20, params);

    assertThat(result.getFilters()).hasSize(4);
    assertThat(result.getFilters()).anyMatch(f -> f.getFieldPath().equals("status") && f.getOperator().equals("eq"));
    assertThat(result.getFilters()).anyMatch(f -> f.getFieldPath().equals("price") && f.getOperator().equals("gt") && f.getRawValue().equals("100.50"));
    assertThat(result.getFilters()).anyMatch(f -> f.getFieldPath().equals("category") && f.getOperator().equals("in"));
    assertThat(result.getFilters()).anyMatch(f -> f.getFieldPath().equals("sku") && f.getOperator().equals("like") && f.getRawValue().equals("PROMO"));
  }

  @Test
  @DisplayName("Should reject malicious SQL injection patterns in query parameter values")
  void testParseQueryRequest_RejectsMaliciousSqlInjection() {
    final Map<String, String> params = new HashMap<>();
    params.put("name", "' OR 1=1; DROP TABLE users; --");

    assertThatThrownBy(() -> parser.parseQueryRequest(0, 20, params))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("Should reject unsafe field paths containing illegal characters")
  void testParseQueryRequest_RejectsUnsafeFieldPath() {
    final Map<String, String> params = new HashMap<>();
    params.put("illegal;field", "value");

    assertThatThrownBy(() -> parser.parseQueryRequest(0, 20, params))
        .isInstanceOf(InvalidParameterException.class);
  }
}
