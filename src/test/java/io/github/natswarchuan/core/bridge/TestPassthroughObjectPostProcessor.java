package io.github.natswarchuan.core.bridge;

import org.springframework.security.config.annotation.ObjectPostProcessor;

/**
 * Top-level passthrough {@link ObjectPostProcessor} test fixture for constructing standalone
 * Spring Security {@link org.springframework.security.config.annotation.web.builders.HttpSecurity}
 * builders without anonymous classes.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class TestPassthroughObjectPostProcessor implements ObjectPostProcessor<Object> {

  @Override
  public <O> O postProcess(final O object) {
    return object;
  }
}
