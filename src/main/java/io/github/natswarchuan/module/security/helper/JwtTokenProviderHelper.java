package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.module.security.dto.JwtSigningKeySnapshotDto;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import io.github.natswarchuan.module.security.util.JwtClaimsUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper managing generation, parsing, and validation of signed JWT authentication tokens across the
 * framework.
 *
 * @author NatswarChuan
 * @version 0.1.2
 */
@Slf4j
@AutoComponent
public final class JwtTokenProviderHelper {

  private final ControllerToApiProperties frameworkProperties;
  private final AtomicReference<JwtSigningKeySnapshotDto> signingKeySnapshot = new AtomicReference<>();

  /** Initializes helper with default framework security properties. */
  public JwtTokenProviderHelper() {
    this(new ControllerToApiProperties());
  }

  /**
   * Initializes helper with bound framework security properties for runtime secret and TTL lookup.
   *
   * @param frameworkProperties bound framework properties
   */
  public JwtTokenProviderHelper(final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      this.frameworkProperties = new ControllerToApiProperties();
    } else {
      this.frameworkProperties = frameworkProperties;
    }
  }

  /**
   * Resolves the active HMAC signing secret from bound security properties or rejects explicitly
   * configured blank/whitespace secrets fail-closed.
   */
  public String resolveActiveJwtSecret() {
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_JWT_SECRET;
    }
    final String configuredSecret = security.getJwtSecret();
    if (Objects.isNull(configuredSecret)) {
      return SecurityConstant.DEFAULT_JWT_SECRET;
    }
    if (configuredSecret.isBlank()) {
      throw new io.github.natswarchuan.exception.InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, SecurityConstant.MSG_WEAK_JWT_SECRET);
    }
    return configuredSecret;
  }

  /**
   * Resolves configured JWT expiration lifespan in milliseconds.
   *
   * @return positive expiration duration in milliseconds
   */
  public long resolveExpirationMillis() {
    final SecurityPolicyProperties security = this.frameworkProperties.getSecurity();
    if (Objects.isNull(security)) {
      return SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS * SecurityConstant.MILLIS_PER_SECOND;
    }
    final long configuredSeconds = security.getJwtExpirationSeconds();
    if (configuredSeconds <= CommonConstant.ZERO) {
      return SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS * SecurityConstant.MILLIS_PER_SECOND;
    }
    return configuredSeconds * SecurityConstant.MILLIS_PER_SECOND;
  }

  /**
   * Initializes and caches HMAC signing key atomically as an immutable snapshot for safe rotation.
   *
   * @return {@link SecretKey} derived from configured or ephemeral CSPRNG secret
   */
  public SecretKey getSigningKey() {
    final String activeSecret = resolveActiveJwtSecret();
    final JwtSigningKeySnapshotDto current = this.signingKeySnapshot.get();
    if (Objects.nonNull(current)) {
      if (Objects.equals(current.getSecret(), activeSecret)) {
        return current.getSigningKey();
      }
    }
    final SecretKey derivedKey = Keys.hmacShaKeyFor(activeSecret.getBytes(StandardCharsets.UTF_8));
    this.signingKeySnapshot.set(
        JwtSigningKeySnapshotDto.builder().secret(activeSecret).signingKey(derivedKey).build());
    return derivedKey;
  }

  /**
   * Generates a signed JWT bearer token from user identity and role metadata.
   *
   * @param username login account username
   * @param userId user UUIDv7 identifier
   * @param roles assigned role authorities
   * @return standard signed JWT token string
   */
  public String generateToken(
      final String username, final String userId, final Set<String> roles) {
    return generateToken(username, userId, roles, null);
  }

  /**
   * Generates a signed JWT bearer token embedding an authoritative {@code tenantId} claim when
   * supplied.
   *
   * @param username login account username
   * @param userId user UUIDv7 identifier
   * @param roles assigned role authorities
   * @param tenantId optional authoritative multi-tenant identifier
   * @return standard signed JWT token string
   */
  public String generateToken(
      final String username,
      final String userId,
      final Set<String> roles,
      final String tenantId) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_GENERATE_JWT, username);
    final long currentTimeMillis = System.currentTimeMillis();
    final Date issuedAt = new Date(currentTimeMillis);
    final Date expiration = new Date(currentTimeMillis + resolveExpirationMillis());
    final JwtBuilder builder =
        Jwts.builder()
            .issuer(SecurityConstant.DEFAULT_JWT_ISSUER)
            .subject(username)
            .claim(SecurityConstant.CLAIM_USER_ID, userId)
            .claim(SecurityConstant.CLAIM_ROLES, JwtClaimsUtil.buildRoleList(roles))
            .issuedAt(issuedAt)
            .expiration(expiration);
    JwtClaimsUtil.appendTenantClaimIfPresent(builder, tenantId);
    final String token = builder.signWith(getSigningKey()).compact();
    log.info(LogConstant.FINISH_METHOD, LogConstant.OP_GENERATE_JWT);
    return token;
  }

  /**
   * Parses and verifies signature, issuer identity, and clock skew tolerance from a JWT token.
   *
   * @param token JWT token string
   * @return parsed {@link Claims} payload
   */
  public Claims parseTokenClaims(final String token) {
    return Jwts.parser()
        .verifyWith(getSigningKey())
        .requireIssuer(SecurityConstant.DEFAULT_JWT_ISSUER)
        .clockSkewSeconds(SecurityConstant.DEFAULT_JWT_CLOCK_SKEW_SECONDS)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  /**
   * Checks whether a JWT token string carries a valid signature, expected issuer, and active
   * expiration timestamp.
   *
   * @param token JWT token string
   * @return {@code true} if valid and non-expired, otherwise {@code false}
   */
  public boolean validateToken(final String token) {
    if (Objects.isNull(token)) {
      return false;
    }
    if (token.isBlank()) {
      return false;
    }
    try {
      final Claims claims = parseTokenClaims(token);
      final Date expiration = claims.getExpiration();
      if (Objects.isNull(expiration)) {
        return false;
      }
      return expiration.getTime() >= System.currentTimeMillis();
    } catch (final JwtException | IllegalArgumentException ex) {
      log.warn(
          LogConstant.LOG_WARN_BUSINESS,
          SecurityConstant.ERR_JWT_INVALID,
          SecurityConstant.REDACTED_TOKEN);
      return false;
    }
  }

  /**
   * Performs single-pass validation and principal extraction, eliminating redundant signature parsing.
   *
   * @param token JWT token string
   * @return {@link EnterpriseUserPrincipal} or {@code null} if expired or invalid
   */
  public EnterpriseUserPrincipal extractPrincipalIfValid(final String token) {
    if (Objects.isNull(token)) {
      return null;
    }
    if (token.isBlank()) {
      return null;
    }
    try {
      final Claims claims = parseTokenClaims(token);
      final Date expiration = claims.getExpiration();
      if (Objects.isNull(expiration)) {
        return null;
      }
      if (expiration.getTime() < System.currentTimeMillis()) {
        return null;
      }
      return buildPrincipalFromClaims(claims);
    } catch (final JwtException | IllegalArgumentException ex) {
      log.warn(
          LogConstant.LOG_WARN_BUSINESS,
          SecurityConstant.ERR_JWT_INVALID,
          SecurityConstant.REDACTED_TOKEN);
      return null;
    }
  }

  /**
   * Extracts an authenticated {@link EnterpriseUserPrincipal} enforcing {@code exp} expiration.
   *
   * @param token JWT token string
   * @return parsed {@link EnterpriseUserPrincipal} instance
   */
  public EnterpriseUserPrincipal extractPrincipal(final String token) {
    final Claims claims = parseTokenClaims(token);
    final Date expiration = claims.getExpiration();
    if (Objects.isNull(expiration)) {
      throw new io.github.natswarchuan.exception.UnauthorizedBusinessException(
          SecurityConstant.MSG_JWT_EXPIRED);
    }
    if (expiration.getTime() < System.currentTimeMillis()) {
      throw new io.github.natswarchuan.exception.UnauthorizedBusinessException(
          SecurityConstant.MSG_JWT_EXPIRED);
    }
    return buildPrincipalFromClaims(claims);
  }

  /**
   * Constructs an {@link EnterpriseUserPrincipal} strongly-typed instance from parsed claims.
   *
   * @param claims parsed JWT claims
   * @return {@link EnterpriseUserPrincipal}
   */
  public EnterpriseUserPrincipal buildPrincipalFromClaims(final Claims claims) {
    final String username = claims.getSubject();
    final String userId = claims.get(SecurityConstant.CLAIM_USER_ID, String.class);
    final String tenantId = claims.get(SecurityConstant.CLAIM_TENANT_ID, String.class);

    final Set<String> roles =
        JwtClaimsUtil.extractRolesFromClaim(claims.get(SecurityConstant.CLAIM_ROLES));
    final Collection<SecurityGrantedAuthority> authorities = JwtClaimsUtil.extractAuthorities(roles);

    return EnterpriseUserPrincipal.builder()
        .username(username)
        .userId(userId)
        .tenantId(tenantId)
        .roles(roles)
        .authorities(authorities)
        .build();
  }

  /**
   * Converts assigned role strings to {@link SecurityGrantedAuthority} instances.
   *
   * @param roles collection of role identifiers
   * @return list of {@link SecurityGrantedAuthority}
   */
  public Collection<SecurityGrantedAuthority> extractAuthorities(final Collection<String> roles) {
    return JwtClaimsUtil.extractAuthorities(roles);
  }

  /** Returns bound framework configuration properties. */
  public ControllerToApiProperties getFrameworkProperties() {
    return this.frameworkProperties;
  }
}
