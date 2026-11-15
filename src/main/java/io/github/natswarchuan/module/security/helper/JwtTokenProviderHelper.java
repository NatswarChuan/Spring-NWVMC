package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * helper class manages tao lap, phan tich and check tinh valid of code authenticate JWT in system.
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class JwtTokenProviderHelper {

  private final ControllerToApiProperties frameworkProperties;
  private volatile String cachedSecret;
  private volatile SecretKey cachedSigningKey;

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
   * Resolves the active HMAC signing secret from bound security properties or framework fallback.
   *
   * @return non-blank JWT HMAC secret string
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
      return SecurityConstant.DEFAULT_JWT_SECRET;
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
   * Initializes and caches HMAC signing key derived from active security secret.
   *
   * @return {@link SecretKey} derived from configured or ephemeral CSPRNG secret
   */
  public SecretKey getSigningKey() {
    final String activeSecret = resolveActiveJwtSecret();
    if (Objects.isNull(this.cachedSigningKey)) {
      final SecretKey newKey = Keys.hmacShaKeyFor(activeSecret.getBytes(StandardCharsets.UTF_8));
      this.cachedSecret = activeSecret;
      this.cachedSigningKey = newKey;
      return newKey;
    }
    if (!Objects.equals(this.cachedSecret, activeSecret)) {
      final SecretKey rotatedKey = Keys.hmacShaKeyFor(activeSecret.getBytes(StandardCharsets.UTF_8));
      this.cachedSecret = activeSecret;
      this.cachedSigningKey = rotatedKey;
      return rotatedKey;
    }
    return this.cachedSigningKey;
  }

  /**
   * generates code authenticate JWT from info user and list role.
   *
   * @param username login account username
   * @param userId user UUIDv7 identifier UUIDv7
   * @param roles tap hop the role user
   * @return standard signed JWT token string
   */
  public String generateToken(
      final String username,
      final String userId,
      final Set<String> roles) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_GENERATE_JWT, username);
    final long currentTimeMillis = System.currentTimeMillis();
    final Date issuedAt = new Date(currentTimeMillis);
    final Date expiration = new Date(currentTimeMillis + resolveExpirationMillis());

    final List<String> roleList = new ArrayList<>();
    if (Objects.nonNull(roles)) {
      roleList.addAll(roles);
    }

    final String token = Jwts.builder()
        .issuer(SecurityConstant.DEFAULT_JWT_ISSUER)
        .subject(username)
        .claim(SecurityConstant.CLAIM_USER_ID, userId)
        .claim(SecurityConstant.CLAIM_ROLES, roleList)
        .issuedAt(issuedAt)
        .expiration(expiration)
        .signWith(getSigningKey())
        .compact();

    log.info(LogConstant.FINISH_METHOD, LogConstant.OP_GENERATE_JWT);
    return token;
  }

  /**
   * Phan tich and extract the info payload (Claims) from string JWT token.
   *
   * @param token JWT token string
   * @return object {@link Claims} da giai code
   */
  public Claims parseTokenClaims(final String token) {
    return Jwts.parser()
        .verifyWith(getSigningKey())
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  /**
   * check xem string JWT token has valid and con hieu luc hay not.
   *
   * @param token JWT token string
   * @return {@code true} if token valid, otherwise {@code false}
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
   * extract info user {@link EnterpriseUserPrincipal} from string JWT token valid.
   *
   * @param token JWT token string
   * @return object {@link EnterpriseUserPrincipal}
   */
  public EnterpriseUserPrincipal extractPrincipal(final String token) {
    final Claims claims = parseTokenClaims(token);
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

    final Set<String> roles = extractRolesFromClaim(claims.get(SecurityConstant.CLAIM_ROLES));
    final Collection<SecurityGrantedAuthority> authorities = extractAuthorities(roles);

    return EnterpriseUserPrincipal.builder()
        .username(username)
        .userId(userId)
        .roles(roles)
        .authorities(authorities)
        .build();
  }

  /**
   * Safely extracts assigned role strings from raw JWT claim values without nested conditionals.
   *
   * @param rawRoles raw claim value
   * @return non-null set of role strings
   */
  public Set<String> extractRolesFromClaim(final Object rawRoles) {
    if (!(rawRoles instanceof Collection<?> rawCollection)) {
      return Collections.emptySet();
    }
    final Set<String> roles = new HashSet<>();
    for (final Object roleItem : rawCollection) {
      if (Objects.nonNull(roleItem)) {
        roles.add(String.valueOf(roleItem));
      }
    }
    return roles;
  }

  /**
   * childvert tap hop the string role sang list the authority {@link GrantedAuthority}.
   *
   * @param roles tap hop name the role
   * @return list the object {@link GrantedAuthority}
   */
  public Collection<SecurityGrantedAuthority> extractAuthorities(final Collection<String> roles) {
    if (Objects.isNull(roles)) {
      return Collections.emptyList();
    }
    final List<SecurityGrantedAuthority> authorities = new ArrayList<>();
    for (final String role : roles) {
      if (Objects.nonNull(role)) {
        authorities.add(new SecurityGrantedAuthority(role));
      }
    }
    return authorities;
  }
}
