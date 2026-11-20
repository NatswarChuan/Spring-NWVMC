package io.github.natswarchuan.module.security.helper;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Lightweight stand-in exposing {@code getSharedObject(Class)} for reflective {@link
 * io.github.natswarchuan.core.bridge.SecurityFilterChainBridge} customizer verification.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@AllArgsConstructor
public class SampleHttpSecurityStub {

  private final Object applicationContext;

  /**
   * Mirrors Spring Security {@code HttpSecurity#getSharedObject(Class)} contract.
   *
   * @param sharedType requested shared object type
   * @return configured application context
   */
  public Object getSharedObject(final Class<?> sharedType) {
    return applicationContext;
  }
}
