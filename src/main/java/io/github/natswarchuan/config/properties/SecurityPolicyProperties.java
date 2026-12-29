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

  /**
   * Enables database-driven declarative RBAC introspection and runtime evaluation via
   * {@code @SecurityRoleEntity}, {@code @SecurityPermissionEntity},
   * {@code @SecurityUserRoleEntity}, and {@code @SecurityPolicyEntity}.
   */
  private boolean dynamicDatabaseRbacEnabled = true;

  /**
   * L1 Caffeine cache lifespan in seconds for loaded database RBAC mappings before expiry.
   */
  private long databaseRbacCacheTtlSeconds = SecurityConstant.DEFAULT_DB_RBAC_CACHE_TTL_SECONDS;

  /**
   * When {@code true}, denies access to entities lacking explicit {@code @EntitySecurity},
   * {@code @HumanPolicy}, or database RBAC rules unless {@code permitAll} is declared.
   */
  private boolean defaultDenyUnannotatedEntities = true;

  /**
   * When {@code true}, removes blanket filter-layer {@code permitAll} from {@code /api/v1/**},
   * delegating route-level authentication to Spring Security {@code HttpSecurity} and customizers.
   */
  private boolean requireAuthenticatedApiPaths = true;

  /**
   * When {@code true}, resolves client IP from the rightmost {@code trustedProxyHops} entry in
   * {@code X-Forwarded-For} (enable only behind trusted reverse proxies / load balancers).
   */
  private boolean trustForwardedHeaders = false;

  /**
   * Exact number of trusted reverse proxies appending to {@code X-Forwarded-For} from the right
   * (e.g. {@code 1} for a single ALB/Nginx; {@code 2} for Cloudflare -> ALB). Must be {@code >= 1}.
   */
  private int trustedProxyHops = SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS;

  /**
   * Maximum grace window (seconds) after TTL expiration where last-known-good DB RBAC snapshots
   * remain valid during temporary DB outages before failing closed.
   */
  private long databaseRbacStaleGraceSeconds =
      io.github.natswarchuan.common.constant.SecurityConstant.DEFAULT_DB_RBAC_STALE_GRACE_SECONDS;

  /**
   * When {@code true}, non-super-admin authenticated JWTs must contain a signed {@code tenantId}
   * claim instead of relying solely on {@code X-Tenant-ID} headers.
   */
  private boolean requireJwtTenantClaim = true;

  /**
   * Controls whether dynamic GraphQL {@code /schema}, {@code __schema}, and {@code __type}
   * introspection queries are enabled.
   */
  private boolean graphqlIntrospectionEnabled = false;

  /**
   * Controls whether dynamic GraphQL {@code create*}, {@code update*}, and {@code delete*}
   * mutation operations are exposed and executable (default: {@code false}, fail-closed).
   */
  private boolean graphqlMutationsEnabled = false;

  /** Maximum allowed brace nesting depth inside GraphQL query documents. */
  private int graphqlMaxQueryDepth =
      io.github.natswarchuan.common.constant.SecurityConstant.DEFAULT_GRAPHQL_MAX_DEPTH;

  /** Maximum allowed GraphQL operation/field complexity tokens per request. */
  private int graphqlMaxQueryComplexity =
      io.github.natswarchuan.common.constant.SecurityConstant.DEFAULT_GRAPHQL_MAX_COMPLEXITY;

  /** Comma-separated allowed CORS origin patterns for stateless HTTP REST endpoints. */
  private String corsAllowedOriginPatterns =
      io.github.natswarchuan.common.constant.CommonConstant.EMPTY_STRING;

  /** Comma-separated allowed CORS origin patterns for WebSocket STOMP handshake endpoints. */
  private String websocketAllowedOriginPatterns =
      io.github.natswarchuan.common.constant.CommonConstant.EMPTY_STRING;

  /**
   * When {@code true}, permits {@code ?token=<jwt>} query parameters during WebSocket HTTP upgrade
   * handshakes (default: {@code false}; prefer STOMP {@code CONNECT} {@code Authorization} header).
   */
  private boolean websocketAllowQueryToken = false;

  /**
   * Servlet-level HTTP rate-limiting policy properties bound under {@code
   * app.framework.security.rate-limit.*}.
   */
  private RateLimitPolicyProperties rateLimit = new RateLimitPolicyProperties();

  /**
   * Explicit host allowlist exempted from default fail-closed outbound SSRF blocking inside {@code
   * ThirdPartyRestClientHelper}. Empty by default.
   */
  private java.util.List<String> outboundSsrfAllowedHosts = new java.util.ArrayList<>();
}

