package io.github.natswarchuan.module.security.filter;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java filter authenticating Bearer JWT tokens.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements HttpFilterHandler {

  private final JwtTokenProviderHelper jwtTokenProviderHelper;

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain) throws Exception {
    final String token = extractBearerToken(request);
    if (Objects.nonNull(token)) {
      authenticateUserWithToken(token);
    }
    filterChain.doFilter(request, response);
  }

  /**
   * Universal adapter method compatible with native servlet requests (jakarta or javax).
   *
   * @param request raw servlet request
   * @param response raw servlet response
   * @param filterChain raw filter chain
   * @throws Exception on filter error
   */
  public void doFilterInternal(
      final Object request,
      final Object response,
      final Object filterChain) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(filterChain);
    doFilterInternal(req, resp, chain);
  }

  /**
   * Extracts Bearer token string from framework HTTP request.
   *
   * @param request framework HTTP request
   * @return extracted token string or null
   */
  public String extractBearerToken(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String authHeader = request.getHeader(HttpHeaderConstant.HEADER_AUTHORIZATION);
    if (Objects.isNull(authHeader)) {
      return null;
    }
    if (!authHeader.startsWith(SecurityConstant.TOKEN_PREFIX_BEARER)) {
      return null;
    }
    return authHeader.substring(SecurityConstant.TOKEN_PREFIX_BEARER.length()).trim();
  }

  /**
   * Extracts Bearer token string from raw servlet request.
   *
   * @param request raw servlet request
   * @return token string or null
   */
  public String extractBearerToken(final Object request) {
    if (Objects.isNull(request)) {
      return null;
    }
    return extractBearerToken(DynamicServletFilterBridge.wrapRequest(request));
  }

  /**
   * Authenticates caller with token and populates runtime security context.
   *
   * @param token JWT token string
   */
  public void authenticateUserWithToken(final String token) {
    final EnterpriseUserPrincipal principal = resolveValidPrincipal(token);
    if (Objects.isNull(principal)) {
      log.warn(CommonConstant.STR_INVALID_OR_EXPIRED_JWT_TOKEN_DETECTE);
      return;
    }

    SecurityRuntimeBridge.setAuthentication(principal, null, principal.getAuthorities());
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_AUTHENTICATE_JWT,
        principal.getUsername());
  }

  /**
   * Resolves a validated {@link EnterpriseUserPrincipal} from the JWT token, or returns {@code
   * null}.
   *
   * @param token JWT token string
   * @return resolved principal or {@code null}
   */
  public EnterpriseUserPrincipal resolveValidPrincipal(final String token) {
    final EnterpriseUserPrincipal fastPrincipal =
        jwtTokenProviderHelper.extractPrincipalIfValid(token);
    if (Objects.nonNull(fastPrincipal)) {
      return fastPrincipal;
    }
    if (jwtTokenProviderHelper.validateToken(token)) {
      return jwtTokenProviderHelper.extractPrincipal(token);
    }
    return null;
  }
}
