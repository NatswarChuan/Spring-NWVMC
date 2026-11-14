package io.github.natswarchuan.module.studio.helper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying DevStudioHtmlBuilderHelper HTML generation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevStudioHtmlBuilderHelperTest {

  private DevStudioHtmlBuilderHelper htmlBuilderHelper;

  @BeforeEach
  void setUp() {
    htmlBuilderHelper = new DevStudioHtmlBuilderHelper();
  }

  @Test
  @DisplayName("Should build comprehensive developer live studio HTML")
  void shouldBuildStudioHtml() {
    final Map<String, String> controllers = Map.of(
        "/api/v1/students", "Student",
        "/api/v1/products", "Product"
    );

    final String html = htmlBuilderHelper.buildStudioHtml(controllers);

    assertThat(html).isNotNull();
    assertThat(html).contains("<!DOCTYPE html>");
    assertThat(html).contains("Spring-NWVMC Developer Live Studio");
    assertThat(html).contains("ONLINE - READY");
    assertThat(html).contains("/swagger-ui/index.html");
    assertThat(html).contains("/api/v1/system/customizers");
    assertThat(html).contains("Student");
    assertThat(html).contains("/api/v1/students");
    assertThat(html).contains("/api/v1/students/schema/typescript");
    assertThat(html).contains("/api/v1/students/schema/json");
    assertThat(html).contains("Live In-Browser API Tester");
    assertThat(html).contains("async function runTest()");
    assertThat(html).endsWith("</body></html>");
  }

  @Test
  @DisplayName("Should handle empty controller map gracefully")
  void shouldHandleEmptyControllerMap() {
    final String html = htmlBuilderHelper.buildStudioHtml(Map.of());
    assertThat(html).contains("Spring-NWVMC Developer Live Studio");
    assertThat(html).contains("Live In-Browser API Tester");
  }
}

