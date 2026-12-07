package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.TestConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link NamingConventionUtil}.
 *
 * @author NatswarChuan
 */
public class NamingConventionUtilTest {

  @Test
  @DisplayName("extractEntityBaseName: correctly extracts entity base name from controller name")
  public void extractEntityBaseName_ValidAndNullInputs_ReturnsExpected() {
    assertThat(NamingConventionUtil.extractEntityBaseName(TestConstant.PRODUCT_CONTROLLER))
        .isEqualTo(TestConstant.PRODUCT_BASE);
    assertThat(NamingConventionUtil.extractEntityBaseName(TestConstant.PRODUCT_BASE))
        .isEqualTo(TestConstant.PRODUCT_BASE);
    assertThat(NamingConventionUtil.extractEntityBaseName(null))
        .isEmpty();
  }

  @Test
  @DisplayName("normalizeEntitySimpleName: removes entity suffix accurately")
  public void normalizeEntitySimpleName_ValidAndNullInputs_ReturnsExpected() {
    assertThat(NamingConventionUtil.normalizeEntitySimpleName(TestConstant.PRODUCT_ENTITY))
        .isEqualTo(TestConstant.PRODUCT_BASE);
    assertThat(NamingConventionUtil.normalizeEntitySimpleName(TestConstant.PRODUCT_BASE))
        .isEqualTo(TestConstant.PRODUCT_BASE);
    assertThat(NamingConventionUtil.normalizeEntitySimpleName(null))
        .isEmpty();
  }

  @Test
  @DisplayName("toKebabCase & pluralize: converts CamelCase and English pluralization accurately")
  public void buildRestEndpointPath_VariousControllerNames_ReturnsPluralKebabPaths() {
    assertThat(NamingConventionUtil.buildRestEndpointPath(TestConstant.PRODUCT_CONTROLLER))
        .isEqualTo(TestConstant.PRODUCTS_ENDPOINT);
    assertThat(NamingConventionUtil.buildRestEndpointPath(TestConstant.CATEGORY_CONTROLLER))
        .isEqualTo(TestConstant.CATEGORIES_ENDPOINT);
    assertThat(NamingConventionUtil.buildRestEndpointPath(TestConstant.ORDER_ITEM_CONTROLLER))
        .isEqualTo(TestConstant.EXPECTED_ORDER_ITEMS_PATH);
    assertThat(NamingConventionUtil.buildRestEndpointPath(TestConstant.TAX_BOX_NAME))
        .isEqualTo(TestConstant.EXPECTED_TAX_BOXES_PATH);
  }

  @Test
  @DisplayName("toKebabCase & pluralize: handles empty and null strings safely")
  public void toKebabCaseAndPluralize_NullOrEmpty_ReturnsEmpty() {
    assertThat(NamingConventionUtil.toKebabCase(null)).isEmpty();
    assertThat(NamingConventionUtil.toKebabCase(TestConstant.BLANK_SPACES)).isEmpty();
    assertThat(NamingConventionUtil.pluralize(null)).isEmpty();
    assertThat(NamingConventionUtil.pluralize(TestConstant.BLANK_SPACES)).isEmpty();
  }

  @Test
  @DisplayName("normalizeBasePathPrefix & buildRestEndpointPath honor custom base-path-prefix")
  public void normalizeBasePathPrefixAndBuildRestEndpointPath_CustomPrefixes_ReturnNormalizedPaths() {
    assertThat(NamingConventionUtil.normalizeBasePathPrefix(null)).isEqualTo("/api/v1");
    assertThat(NamingConventionUtil.normalizeBasePathPrefix("  ")).isEqualTo("/api/v1");
    assertThat(NamingConventionUtil.normalizeBasePathPrefix("/")).isEmpty();
    assertThat(NamingConventionUtil.normalizeBasePathPrefix("api/v2/")).isEqualTo("/api/v2");
    assertThat(NamingConventionUtil.normalizeBasePathPrefix("/custom-api/")).isEqualTo("/custom-api");

    assertThat(NamingConventionUtil.buildRestEndpointPath("Product", "api/v2/"))
        .isEqualTo("/api/v2/products");
    assertThat(NamingConventionUtil.buildRestEndpointPath("Product", "/"))
        .isEqualTo("/products");
  }
}
