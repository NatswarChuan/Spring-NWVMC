package io.github.natswarchuan.fixture;

import org.springframework.security.config.Customizer;

/**
 * Fixture exposing both legacy {@code permissionsPolicy} and Boot 3.4+/3.5+ {@code
 * permissionsPolicyHeader} methods to verify probe precedence.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-28
 */
public class SampleHeadersBothPoliciesFixture {

  /** Legacy Spring Security 6.3 method. */
  public SampleHeadersBothPoliciesFixture permissionsPolicy(final Customizer<Object> customizer) {
    return this;
  }

  /** Boot 3.4+/3.5+ replacement method. */
  public SampleHeadersBothPoliciesFixture permissionsPolicyHeader(
      final Customizer<Object> customizer) {
    return this;
  }
}
