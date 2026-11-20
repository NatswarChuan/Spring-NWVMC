package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.InvalidConfigurationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Stage 3 Fail-Fast validation of {@code @CustomQuery}, {@code @ComputedField},
 * {@code @MultiTenant}, and {@code @HumanPolicy} metadata.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class EntityFailFastValidatorUtilTest {

  @Test
  @DisplayName("Should permit valid @CustomQuery provider-only and inline-SQL declarations")
  public void testValidateControllerAnnotations_Valid_Passes() {
    assertThatCode(
            () ->
                EntityFailFastValidatorUtil.validateControllerAnnotations(
                    SampleValidProviderController.class))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should fail fast when @CustomQuery declares neither SQL nor sqlProvider")
  public void testValidateControllerAnnotations_MissingSource_Throws() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateControllerAnnotations(
                    SampleBrokenCustomQueryController.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("Should fail fast when @CustomQuery references missing providerMethod")
  public void testValidateControllerAnnotations_MissingProviderMethod_Throws() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateControllerAnnotations(
                    SampleBrokenProviderMethodController.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("Should fail fast when @ComputedField references missing source attribute")
  public void testValidateEntityAnnotations_BrokenComputedField_Throws() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    SampleBrokenComputedEntity.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("Should fail fast when @MultiTenant references missing tenant attribute")
  public void testValidateEntityAnnotations_BrokenMultiTenant_Throws() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    SampleBrokenTenantEntity.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("Should fail fast when @HumanPolicy declares no rules at all")
  public void testValidateEntityAnnotations_EmptyHumanPolicy_Throws() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    SampleEmptyPolicyEntity.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }
}
