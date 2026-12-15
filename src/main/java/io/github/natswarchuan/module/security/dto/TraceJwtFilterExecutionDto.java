package io.github.natswarchuan.module.security.dto;

import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating TraceId + JWT Servlet filter execution collaborators.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Getter
@Builder
public final class TraceJwtFilterExecutionDto {

  /** Trace ID correlation servlet filter. */
  private final TraceIdFilter traceIdFilter;

  /** Stateless JWT authentication servlet filter. */
  private final JwtAuthenticationFilter jwtFilter;

  /** Active servlet request. */
  private final ServletRequest request;

  /** Active servlet response. */
  private final ServletResponse response;

  /** Remaining servlet filter chain. */
  private final FilterChain chain;
}
