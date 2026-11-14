package io.github.natswarchuan.common.context;

/**
 * Pure Java filter chain contract decoupling framework filters from servlet containers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface DynamicFilterChain {

  /**
   * Invokes the next filter or servlet resource in the pipeline.
   *
   * @param request wrapped framework request
   * @param response wrapped framework response
   * @throws Exception when processing fails
   */
  void doFilter(DynamicHttpRequest request, DynamicHttpResponse response) throws Exception;
}
