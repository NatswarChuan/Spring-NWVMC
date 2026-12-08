package io.github.natswarchuan.module.security.service;

import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.Set;

/**
 * Service interface for JSON Web Token (JWT) generation, validation, and claims extraction.
 *
 * @author NatswarChuan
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
   * Generates a signed JWT token carrying an authoritative multi-tenant {@code tenantId} claim.
   *
   * @param username the principal username
   * @param userId the user UUIDv7 identifier string
   * @param roles the set of assigned user role names
   * @param tenantId authoritative tenant identifier embedded as {@code tenantId} claim
   * @return standard signed JWT token string
   */
  default String generateToken(
      final String username,
      final String userId,
      final Set<String> roles,
      final String tenantId) {
    return generateToken(username, userId, roles);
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

