package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.SecurityConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing declarative security, data masking and Row-Level Security (RLS).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
public class SecurityPolicyProperties {

  /**
   * Master toggle for framework declarative security and RBAC evaluation.
   */
  private boolean enabled = true;

  /**
   * Master toggle for attribute-level data masking via {@code @FieldSecurity}.
   */
  private boolean dataMaskingEnabled = true;

  /**
   * Master toggle for automatic Row-Level Security (RLS) query restriction.
   */
  private boolean rowLevelSecurityEnabled = true;

  /**
   * Secret key string for HMAC-SHA512 JWT token signing and verification.
   */
  private String jwtSecret = SecurityConstant.DEFAULT_JWT_SECRET;

  /**
   * Default validity lifespan of issued JWT tokens in seconds.
   */
  private long jwtExpirationSeconds = SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS;

  /**
   * Enforces Fail-Fast startup termination when an explicitly configured JWT secret is shorter than
   * 32 UTF-8 bytes (256 bits). Enabled by default.
   */
  private boolean failFastWeakJwtSecret = true;
}

