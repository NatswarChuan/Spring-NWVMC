package io.github.natswarchuan.core.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.util.StartupDiagnosticsUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Stage 3 Query DoS guardrail enforcement and startup validation.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class QueryGuardrailEnforcerUtilTest {

  @Test
  @DisplayName("Should reject nested relation paths exceeding configured maxJoinDepth")
  public void testValidateJoinDepth_ExceedsLimit_ThrowsInvalidParameter() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getQueryGuardrails().setMaxJoinDepth(2);

    QueryGuardrailEnforcerUtil.validateJoinDepth("category.parent.name", properties);

    assertThatThrownBy(
            () ->
                QueryGuardrailEnforcerUtil.validateJoinDepth(
                    "category.parent.region.name", properties))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("Should enforce maxFilterCriteria and allowedFilterFields on query parsing")
  public void testParseQueryRequest_EnforcesFilterCountAndAllowlist() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getQueryGuardrails().setMaxFilterCriteria(2);
    properties.getQueryGuardrails().setAllowedFilterFields(List.of("status", "category.name"));
    final DynamicQueryParameterParserHelper parser =
        new DynamicQueryParameterParserHelper(properties);

    final Map<String, String> validParams = new HashMap<>();
    validParams.put("status", "ACTIVE");
    validParams.put("category.name.like", "Tech");
    final DynamicQueryRequestDto parsed = parser.parseQueryRequest(0, 50, validParams);
    assertThat(parsed.getFilters()).hasSize(2);

    final Map<String, String> disallowedParams = new HashMap<>();
    disallowedParams.put("secretToken", "abc");
    assertThatThrownBy(() -> parser.parseQueryRequest(0, 20, disallowedParams))
        .isInstanceOf(InvalidParameterException.class);

    final Map<String, String> excessParams = new HashMap<>();
    excessParams.put("status", "ACTIVE");
    excessParams.put("category.name", "Books");
    excessParams.put("status.ne", "ARCHIVED");
    assertThatThrownBy(() -> parser.parseQueryRequest(0, 20, excessParams))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("Should cap requested page size at configured QueryGuardrailProperties maxPageSize")
  public void testParseQueryRequest_CapsAtConfiguredMaxPageSize() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getQueryGuardrails().setMaxPageSize(50);
    final DynamicQueryParameterParserHelper parser =
        new DynamicQueryParameterParserHelper(properties);

    final DynamicQueryRequestDto result = parser.parseQueryRequest(0, 500, null);
    assertThat(result.getSize()).isEqualTo(50);
  }

  @Test
  @DisplayName("Should enforce allowedSortFields only when client explicitly specifies sort")
  public void testParseQueryRequest_EnforcesAllowedSortFieldsOnExplicitSort() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getQueryGuardrails().setAllowedSortFields(List.of("createdAt", "price"));
    final DynamicQueryParameterParserHelper parser =
        new DynamicQueryParameterParserHelper(properties);

    final Map<String, String> implicitSort = new HashMap<>();
    implicitSort.put("status", "ACTIVE");
    final DynamicQueryRequestDto okResult = parser.parseQueryRequest(0, 20, implicitSort);
    assertThat(okResult.getSortField()).isEqualTo("id");

    final Map<String, String> disallowedSort = new HashMap<>();
    disallowedSort.put("sort", "internalMargin");
    assertThatThrownBy(() -> parser.parseQueryRequest(0, 20, disallowedSort))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("Should fail fast on startup when any QueryGuardrail limit is below 1")
  public void testValidateAndHardenProperties_InvalidGuardrailLimit_Throws() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getQueryGuardrails().setMaxJoinDepth(0);

    assertThatThrownBy(() -> StartupDiagnosticsUtil.validateAndHardenProperties(properties))
        .isInstanceOf(InvalidConfigurationException.class);
  }
}
