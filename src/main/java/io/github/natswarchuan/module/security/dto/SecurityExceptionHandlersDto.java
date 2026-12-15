package io.github.natswarchuan.module.security.dto;

import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating 401/403 Spring Security exception handler instances.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Getter
@Builder
public final class SecurityExceptionHandlersDto {

  /** Handler invoked on unauthenticated 401 requests. */
  private final CustomAuthenticationEntryPoint authenticationEntryPoint;

  /** Handler invoked on forbidden 403 requests. */
  private final CustomAccessDeniedHandler accessDeniedHandler;
}
