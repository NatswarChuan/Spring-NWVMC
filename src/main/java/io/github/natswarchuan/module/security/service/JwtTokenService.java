package io.github.natswarchuan.module.security.service;

import io.github.natswarchuan.module.security.dto.JwtTokenIssueRequestDto;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.Set;

/**
 * Service interface for JSON Web Token (JWT) generation, validation, and claims extraction.
 *
 * @author NatswarChuan
 * @version 0.1.7
 */
public interface JwtTokenService {

  /**
   * Generates a signed JWT token from user identity claims and granted roles.
   *
   * @param username the principal username
   * @param userId the user UUIDv7 identifier string
   * @param roles the set of assigned user role names
   * @return the standard signed JWT token string
   */
  String generateToken(String username, String userId, Set<String> roles);

  /**
   * Generates a signed JWT token from an immutable {@link JwtTokenIssueRequestDto} carrying
   * optional authoritative multi-tenant {@code tenantId} claim.
   *
   * @param request immutable token issuance descriptor
   * @return standard signed JWT token string
   */
  default String generateToken(final JwtTokenIssueRequestDto request) {
    return generateToken(request.getUsername(), request.getUserId(), request.getRoles());
  }

  /**
   * Validates the cryptographic signature and expiration of a JWT token.
   *
   * @param token the JWT token string
   * @return {@code true} if token is valid and unexpired, otherwise {@code false}
   */
  boolean validateToken(String token);

  /**
   * Extracts authenticated principal details from a signed JWT token.
   *
   * @param token the JWT token string
   * @return the {@link EnterpriseUserPrincipal} representing the authenticated user
   */
  EnterpriseUserPrincipal extractPrincipal(String token);
}

