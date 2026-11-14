package io.github.natswarchuan.module.security.tenant;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Objects;

/**
 * Filter resolving active tenant identifier from HTTP headers or query parameters
 * and populating {@link TenantContextHolder}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@OrderPriority(3)
public class TenantResolutionFilter implements Filter {

  /**
   * Intercepts request, resolves tenant identifier, and ensures context clearing on completion.
   *
   * @param request servlet request
   * @param response servlet response
   * @param filterChain filter chain
   * @throws ServletException on servlet exception
   * @throws IOException on IO exception
   */
  @Override
  public void doFilter(
      final ServletRequest request,
      final ServletResponse response,
      final FilterChain filterChain) throws IOException, ServletException {
    if (request instanceof HttpServletRequest httpRequest) {
      final String tenantHeader = httpRequest.getHeader(TenantConstant.HEADER_TENANT_ID);
      if (Objects.nonNull(tenantHeader)) {
        if (!tenantHeader.isBlank()) {
          TenantContextHolder.setTenantId(tenantHeader.trim());
        }
      }
    }
    try {
      filterChain.doFilter(request, response);
    } finally {
      TenantContextHolder.clear();
    }
  }
}

