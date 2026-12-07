package io.github.natswarchuan.module.devex.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.module.devex.constant.DevExConstant;
import io.github.natswarchuan.module.devex.dto.EntityValidationDiagnosticDto;
import io.github.natswarchuan.testapp.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;

/**
 * Unit test for {@link DeveloperFriendlyDiagnosticsHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DeveloperFriendlyDiagnosticsHelperTest {

  private final DeveloperFriendlyDiagnosticsHelper helper = new DeveloperFriendlyDiagnosticsHelper();

  @Test
  @DisplayName("Should validate compliant entity with @Id and default constructor")
  void shouldValidateCompliantEntity() {
    final EntityValidationDiagnosticDto diagnostic = helper.validateEntityClass(Product.class);

    assertThat(diagnostic).isNotNull();
    assertThat(diagnostic.isFullyCompliant()).isTrue();
    assertThat(diagnostic.isHasIdAnnotation()).isTrue();
    assertThat(diagnostic.isHasDefaultConstructor()).isTrue();
    assertThat(diagnostic.getPrimaryKeyFieldName()).isEqualTo("id");
  }

  @Test
  @DisplayName("Should detect missing @Id annotation and supply friendly fix")
  void shouldDetectMissingIdAnnotation() {
    final EntityValidationDiagnosticDto diagnostic =
        helper.validateEntityClass(SampleMissingIdDevExEntity.class);

    assertThat(diagnostic).isNotNull();
    assertThat(diagnostic.isFullyCompliant()).isFalse();
    assertThat(diagnostic.isHasIdAnnotation()).isFalse();
    assertThat(diagnostic.getRecommendedFix())
        .contains("SampleMissingIdDevExEntity")
        .doesNotContain("{}");
  }

  @Test
  @DisplayName("Should detect missing default constructor and supply friendly fix")
  void shouldDetectMissingDefaultConstructor() {
    final EntityValidationDiagnosticDto diagnostic =
        helper.validateEntityClass(SampleMissingCtorDevExEntity.class);

    assertThat(diagnostic).isNotNull();
    assertThat(diagnostic.isFullyCompliant()).isFalse();
    assertThat(diagnostic.isHasDefaultConstructor()).isFalse();
    assertThat(diagnostic.getRecommendedFix())
        .contains("SampleMissingCtorDevExEntity")
        .doesNotContain("{}");
  }

  @Test
  @DisplayName("Should handle null entity class gracefully")
  void shouldHandleNullEntityClass() {
    final EntityValidationDiagnosticDto diagnostic = helper.validateEntityClass(null);
    assertThat(diagnostic.isFullyCompliant()).isFalse();
  }

  @Test
  @DisplayName("Should resolve port and context path from environment")
  void shouldResolvePortAndContextPath() {
    final Environment environment = mock(Environment.class);
    when(environment.getProperty(DevExConstant.PROP_SERVER_PORT)).thenReturn("9090");
    when(environment.getProperty(DevExConstant.PROP_CONTEXT_PATH)).thenReturn("/v1");

    assertThat(helper.resolveServerPort(environment)).isEqualTo("9090");
    assertThat(helper.resolveContextPath(environment)).isEqualTo("/v1");

    assertThat(helper.resolveServerPort(null)).isEqualTo("8080");
    assertThat(helper.resolveContextPath(null)).isEmpty();
  }

  @Test
  @DisplayName("Should execute onApplicationEvent and print welcome banner cleanly")
  void shouldExecuteOnApplicationEvent() {
    final ApplicationReadyEvent event = mock(ApplicationReadyEvent.class);
    final ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
    final ConfigurableEnvironment environment = mock(ConfigurableEnvironment.class);

    when(event.getApplicationContext()).thenReturn(context);
    when(context.getEnvironment()).thenReturn(environment);
    when(environment.getProperty(DevExConstant.PROP_SERVER_PORT)).thenReturn("8080");

    helper.onApplicationEvent(event);
    helper.onApplicationEvent(null);
  }
}
