package io.github.natswarchuan.module.security.dto;

import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object bundling stateless {@code SecurityFilterChain} assembly collaborators.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Getter
@Builder
public final class SecurityFilterChainBuildDto {

  /** Reflective {@code CorsConfigurationSource} bean instance. */
  private final Object corsConfigurationSource;

  /** Stateless JWT authentication servlet filter. */
  private final JwtAuthenticationFilter jwtAuthenticationFilter;

  /** 401 Unauthorized entry point handler. */
  private final CustomAuthenticationEntryPoint authenticationEntryPoint;

  /** 403 Access Denied handler. */
  private final CustomAccessDeniedHandler accessDeniedHandler;
}
