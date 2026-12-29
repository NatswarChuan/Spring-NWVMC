package io.github.natswarchuan.module.security.service.impl;

import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import io.github.natswarchuan.module.security.service.JwtTokenService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoService;

/**
 * class implements service handles token security JWT uy permission for {@link JwtTokenProviderHelper}.
 * @author NatswarChuan
 */
@AutoService
@RequiredArgsConstructor
public class JwtTokenServiceImpl implements JwtTokenService {

  private final JwtTokenProviderHelper jwtTokenProviderHelper;

  /** {@inheritDoc} */
  @Override
  public String generateToken(final String username, final String userId, final Set<String> roles) {
    return jwtTokenProviderHelper.generateToken(username, userId, roles);
  }

  /** {@inheritDoc} */
  @Override
  public String generateToken(
      final io.github.natswarchuan.module.security.dto.JwtTokenIssueRequestDto request) {
    return jwtTokenProviderHelper.generateToken(
        request.getUsername(), request.getUserId(), request.getRoles(), request.getTenantId());
  }

  /** {@inheritDoc} */
  @Override
  public boolean validateToken(final String token) {
    return jwtTokenProviderHelper.validateToken(token);
  }

  /** {@inheritDoc} */
  @Override
  public EnterpriseUserPrincipal extractPrincipal(final String token) {
    return jwtTokenProviderHelper.extractPrincipal(token);
  }
}

