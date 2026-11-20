package io.github.natswarchuan.roadmap;

import java.util.List;
import lombok.Getter;

/**
 * Standalone top-level test fixture mimicking a host Spring Security {@code FilterChainProxy} with
 * an existing {@code filterChains} field.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Getter
public class SampleMockFilterChainProxy {

  private List<Object> filterChains;

  /**
   * Initializes mock proxy with existing security filter chains.
   *
   * @param initialChains existing chain objects
   */
  public SampleMockFilterChainProxy(final List<Object> initialChains) {
    this.filterChains = initialChains;
  }
}
