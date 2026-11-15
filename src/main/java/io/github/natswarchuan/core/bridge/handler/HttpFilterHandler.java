package io.github.natswarchuan.core.bridge.handler;

import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;

/**
 * Pure Java filter handler interface executed by {@link DynamicServletFilterBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface HttpFilterHandler {

  /**
   * Filters incoming HTTP request and response.
   *
   * @param request wrapped HTTP request
   * @param response wrapped HTTP response
   * @param chain filter execution chain
   * @throws Exception when processing error occurs
   */
  void doFilterInternal(
      DynamicHttpRequest request,
      DynamicHttpResponse response,
      DynamicFilterChain chain) throws Exception;
}
