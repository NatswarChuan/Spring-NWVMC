package io.github.natswarchuan.module.security.filter;


import io.github.natswarchuan.module.security.context.TenantContextHolder;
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
    bindTenantIdIfPresent(request);
    try {
      filterChain.doFilter(request, response);
    } finally {
      TenantContextHolder.clear();
    }
  }

  /**
   * Extracts and binds the tenant identifier from HTTP request headers when non-blank.
   *
   * @param request servlet request
   */
  public void bindTenantIdIfPresent(final ServletRequest request) {
    if (TenantContextHolder.isTenantBound()) {
      return;
    }
    if (!(request instanceof HttpServletRequest httpRequest)) {
      return;
    }
    final String tenantHeader = httpRequest.getHeader(TenantConstant.HEADER_TENANT_ID);
    if (Objects.isNull(tenantHeader)) {
      return;
    }
    if (tenantHeader.isBlank()) {
      return;
    }
    final String trimmed = tenantHeader.trim();
    io.github.natswarchuan.module.security.util.TenantIdentifierValidatorUtil.assertValidTenantId(
        trimmed);
    TenantContextHolder.setTenantId(trimmed);
  }
}

