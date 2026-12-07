package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.Getter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * Top-level {@link SecurityIdentityCustomizer} fixture registering a custom {@code
 * authorizeHttpRequests(requestMatchers(...))} rule to verify execution before {@code anyRequest()}
 * in {@link SecurityFilterChainBridgeTest}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
public class OrderVerifyingSecurityCustomizerFixture implements SecurityIdentityCustomizer {

  private final AtomicBoolean customizerExecuted = new AtomicBoolean(false);

  @Override
  public void customizeSecurityFilterChain(final Object httpSecurityBuilder) {
    this.customizerExecuted.set(true);
    final HttpSecurity http = (HttpSecurity) httpSecurityBuilder;
    try {
      http.authorizeHttpRequests(
          auth -> auth.requestMatchers("/custom-open/**").permitAll());
    } catch (final Exception ex) {
      throw new IllegalStateException("Customizer authorizeHttpRequests hook failed", ex);
    }
  }
}
