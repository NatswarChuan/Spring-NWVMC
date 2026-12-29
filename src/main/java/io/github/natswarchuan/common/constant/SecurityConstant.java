package io.github.natswarchuan.common.constant;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Constants defining Spring Security 6 configurations, OWASP HTTP headers,
 * CORS policies, rate limiting and Row-Level Security rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public final class SecurityConstant {

  private SecurityConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Base path pattern matching all API version 1 endpoints. */
  public static final String PATH_API_V1_ALL = "/api/v1/**";

  /** Path pattern matching all actuator monitoring endpoints. */
  public static final String PATH_ACTUATOR_ALL = "/actuator/**";

  /** Minimal public Actuator liveness probe endpoint permitted in production mode. */
  public static final String PATH_ACTUATOR_HEALTH = "/actuator/health";

  /** Public Kubernetes liveness probe endpoint permitted in production mode. */
  public static final String PATH_ACTUATOR_HEALTH_LIVENESS = "/actuator/health/liveness";

  /** Public Kubernetes readiness probe endpoint permitted in production mode. */
  public static final String PATH_ACTUATOR_HEALTH_READINESS = "/actuator/health/readiness";

  /** Path pattern matching Swagger UI assets. */
  public static final String PATH_SWAGGER_UI = "/swagger-ui/**";

  /** Direct path to Swagger UI HTML index page. */
  public static final String PATH_SWAGGER_HTML = "/swagger-ui.html";

  /** Path pattern matching OpenAPI v3 documentation endpoints. */
  public static final String PATH_API_DOCS = "/v3/api-docs/**";

  /** Standard container error dispatch path. */
  public static final String PATH_ERROR = "/error";

  /** Path pattern matching Developer Live Studio and system UI endpoints. */
  public static final String PATH_SYSTEM_ALL = "/system/**";

  /** Path pattern matching WebSocket and STOMP real-time endpoints. */
  public static final String PATH_WS_ALL = "/ws/**";

  /** Path pattern matching the STOMP handshake WebSocket endpoint ({@code /ws-connect/**}). */
  public static final String PATH_WS_CONNECT_ALL = "/ws-connect/**";

  /** Browser default favicon path permitted publicly to avoid unauthenticated 401 console errors. */
  public static final String PATH_FAVICON = "/favicon.ico";

  /** Content-Security-Policy (CSP) header value preventing XSS and frame injection. */
  public static final String CSP_POLICY =
      "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; "
          + "img-src 'self' data: https:; connect-src 'self' ws: wss:; "
          + "frame-ancestors 'none'; object-src 'none'; base-uri 'self';";

  /** Strict CSP header value intended for JSON API-only routes without HTML/Swagger UI assets. */
  public static final String CSP_POLICY_API_STRICT =
      "default-src 'none'; frame-ancestors 'none'; base-uri 'none';";

  /** Permissions-Policy header value restricting sensitive browser APIs. */
  public static final String PERMISSIONS_POLICY = "camera=(), microphone=(), geolocation=()";

  /** HTTP header indicating retry interval when rate limited. */
  public static final String HEADER_RETRY_AFTER = "Retry-After";

  /** Default retry wait duration string in seconds. */
  public static final String DEFAULT_RETRY_AFTER_SECONDS = "1";

  /** Browser CORS configuration cache time-to-live in seconds (1 hour). */
  public static final long CORS_MAX_AGE_SECONDS = 3600L;

  /** Ant-style wildcard matching all HTTP origin patterns without credential wildcard violations. */
  public static final String CORS_ALLOWED_ORIGIN_PATTERN_ALL = "*";

  /** Path pattern applying registered CORS policy across all API and system routes. */
  public static final String CORS_PATH_ALL = "/**";

  /** Maximum allowed dynamic query filter parameters per request to prevent DoS. */
  public static final int MAX_DYNAMIC_FILTERS = 30;

  /** Regular expression ensuring field paths only contain alphanumeric characters, dots and underscores. */
  public static final String REGEX_SAFE_FIELD_PATH = "^[a-zA-Z0-9_.]+$";

  /** Regular expression identifying potentially malicious SQL injection patterns in query values. */
  public static final String REGEX_MALICIOUS_SQL_PATTERN =
      "(?i).*(--|/\\*|;\\s*(drop|alter|delete|update|insert|create|exec)|union\\s+select).*";

  /** Regular expression identifying script or HTML tags in input values. */
  public static final String REGEX_XSS_PATTERN = "(?i).*(<script.*?>|javascript:|onload\\s*=|<iframe).*";

  /** Error code emitted when rate limit is exceeded (HTTP 429). */
  public static final String ERR_TOO_MANY_REQUESTS = "error.security.rate.limited";

  /** Message returned when rate limit is exceeded. */
  public static final String MSG_TOO_MANY_REQUESTS =
      "Too many requests. Please slow down and try again.";

  /** Error code emitted when filter parameter count exceeds allowed threshold. */
  public static final String ERR_MAX_FILTERS_EXCEEDED = "error.parameter.max.filters.exceeded";

  /** Message returned when filter parameter count exceeds allowed threshold. */
  public static final String MSG_MAX_FILTERS_EXCEEDED =
      "Maximum allowed filter parameters exceeded";

  /** Message emitted when a query parameter matches SQL injection patterns. */
  public static final String MSG_MALICIOUS_SQL_DETECTED =
      "Disallowed SQL syntax detected in query parameter";

  /** Message emitted when a query parameter matches cross-site scripting patterns. */
  public static final String MSG_XSS_PATTERN_DETECTED =
      "Disallowed script or HTML pattern detected in query parameter";

  /** Default allowed requests per second per client IP address. */
  public static final int DEFAULT_RATE_LIMIT_PER_SECOND = 1000;

  /** Path pattern matching public authentication endpoints. */
  public static final String PATH_AUTH_ALL = "/api/v1/auth/**";

  /** Token prefix in Authorization header for Bearer authentication. */
  public static final String TOKEN_PREFIX_BEARER = "Bearer ";

  /** JWT claim attribute name storing assigned user roles. */
  public static final String CLAIM_ROLES = "roles";

  /** JWT claim attribute name storing UUIDv7 user identifier. */
  public static final String CLAIM_USER_ID = "userId";

  /** JWT claim attribute name storing authoritative multi-tenant identifier. */
  public static final String CLAIM_TENANT_ID = "tenantId";

  /** Default issuer identifier embedded in generated JWT tokens. */
  public static final String DEFAULT_JWT_ISSUER = "enterprise-api";

  /** Default JWT token validity period in seconds (1 hour). */
  public static final long DEFAULT_JWT_EXPIRATION_SECONDS = 3600L;

  /** Default allowed JWT clock skew tolerance in seconds across multi-pod deployments. */
  public static final long DEFAULT_JWT_CLOCK_SKEW_SECONDS = 30L;

  /** Default secret key for HMAC-SHA512 token signing (at least 256 bits). */
  public static final String DEFAULT_JWT_SECRET =
      "EnterpriseDynamicProxyFrameworkSecretKeyMustBeAtLeast256BitsLongForHmacSha256Security";

  /** Error code for unauthenticated requests requiring valid credentials (HTTP 401). */
  public static final String ERR_UNAUTHORIZED = "error.security.unauthorized";

  /** Message returned for unauthenticated requests. */
  public static final String MSG_UNAUTHORIZED =
      "Full authentication is required to access this resource";

  /** Error code when an authenticated user lacks required permissions (HTTP 403). */
  public static final String ERR_FORBIDDEN = "error.security.forbidden";

  /** Message returned when an authenticated user lacks required permissions. */
  public static final String MSG_FORBIDDEN =
      "Access is denied due to insufficient permissions";

  /** Error code emitted when a provided JWT token has expired. */
  public static final String ERR_JWT_EXPIRED = "error.security.jwt.expired";

  /** Message returned when a provided JWT token has expired. */
  public static final String MSG_JWT_EXPIRED = "Security token has expired";

  /** Error code emitted when JWT token signature or structure is invalid. */
  public static final String ERR_JWT_INVALID = "error.security.jwt.invalid";

  /** Message returned when JWT token signature or structure is invalid. */
  public static final String MSG_JWT_INVALID = "Invalid security token signature or structure";

  /** Constant representing unauthenticated or anonymous user subject. */
  public static final String ANONYMOUS_USER = "anonymousUser";

  /** Error code emitted when a user attempts to access a record owned by another principal. */
  public static final String ERR_ROW_LEVEL_ACCESS_DENIED = "error.security.row.access.denied";

  /** Message returned when a user attempts to access a record owned by another principal. */
  public static final String MSG_ROW_LEVEL_ACCESS_DENIED =
      "Access denied: You do not have ownership privileges on this specific record";

  /** Cache region name storing entity security metadata descriptor. */
  public static final String CACHE_SECURITY_METADATA = "securityMetadataCache";

  /** Maximum size for the rate limit client cache preventing memory leaks from IP spoofing. */
  public static final long RATE_LIMIT_CACHE_MAX_SIZE = 10000L;

  /** Cache expiry duration for rate limit counters in seconds. */
  public static final long RATE_LIMIT_CACHE_EXPIRE_SECONDS = 5L;

  /** Number of milliseconds in one epoch second used for fixed-window rate limit bucketing. */
  public static final long MILLIS_PER_SECOND = 1000L;

  /** Stricter rate limit per second applied to authentication endpoints. */
  public static final int RATE_LIMIT_AUTH_PER_SECOND = 20;

  /** HTTP response header declaring the configured rate-limit window cap. */
  public static final String HEADER_RATE_LIMIT_LIMIT = "X-RateLimit-Limit";

  /** Counter key prefix isolating authentication endpoint buckets by client IP. */
  public static final String BUCKET_PREFIX_AUTH_IP = "auth:ip:";

  /** Counter key prefix isolating general endpoint buckets by principal or client IP. */
  public static final String BUCKET_PREFIX_GENERAL = "gen:";

  /** Default authentication path prefixes using the stricter IP rate-limit bucket. */
  public static final java.util.List<String> DEFAULT_RATE_LIMIT_AUTH_PREFIXES =
      java.util.List.of("/api/v1/auth");

  /** Default operational and documentation paths excluded from servlet HTTP rate limiting. */
  public static final java.util.List<String> DEFAULT_RATE_LIMIT_EXCLUDED_PATHS =
      java.util.List.of(
          "/actuator/health",
          "/actuator/health/liveness",
          "/actuator/health/readiness",
          "/swagger-ui/**",
          "/v3/api-docs/**",
          "/system/studio/**");

  /** Warning log emitted when servlet HTTP rate limiting is explicitly disabled. */
  public static final String LOG_WARN_RATE_LIMIT_DISABLED =
      "SECURITY WARNING: app.framework.security.rate-limit.enabled=false disables brute-force and DoS HTTP throttling.";

  /** Warning log emitted when WebSocket query-parameter JWT authentication is enabled. */
  public static final String LOG_WARN_WS_QUERY_TOKEN_ENABLED =
      "SECURITY WARNING: app.framework.security.websocket-allow-query-token=true permits JWT tokens in URL query strings (prefer STOMP CONNECT Authorization header in production).";

  /** Error message when {@code app.framework.security.rate-limit.general-per-second} is invalid. */
  public static final String MSG_INVALID_RATE_LIMIT_CONFIG =
      "Rate-limit configuration requires generalPerSecond >= 1, authPerSecond >= 1, and cacheMaxSize >= 1.";

  /** Wildcard suffix for prefix-based rate-limit excluded path matching. */
  public static final String ANT_WILDCARD_DOUBLE_STAR = "/**";

  /** Semicolon delimiter introducing RFC 3986 path parameters (stripped during normalization). */
  public static final char PATH_PARAM_DELIMITER = ';';

  /** Maximum allowed length of inbound {@code X-Timezone} / {@code Time-Zone} header values. */
  public static final int MAX_TIMEZONE_HEADER_LENGTH = 64;

  /** Configuration property name for disabling rate limiting in startup warnings. */
  public static final String STR_RATE_LIMIT_ENABLED = "rate-limit.enabled";

  /** HTTP Cache-Control header directive for secure non-cached responses. */
  public static final String HEADER_CACHE_CONTROL = "Cache-Control";

  /** Header value disabling browser and proxy caching of sensitive resources. */
  public static final String HEADER_VALUE_NO_STORE = "no-cache, no-store, max-age=0, must-revalidate";

  /** HTTP Pragma header name. */
  public static final String HEADER_PRAGMA = "Pragma";

  /** HTTP Pragma header value for legacy HTTP/1.0 clients. */
  public static final String HEADER_VALUE_NO_CACHE = "no-cache";

  /** HTTP Expires header name. */
  public static final String HEADER_EXPIRES = "Expires";

  /** HTTP Expires header value indicating immediate expiration. */
  public static final String HEADER_VALUE_ZERO = "0";

  /** Log operation name for field masking evaluation. */
  public static final String OP_FIELD_MASKING = "applyFieldLevelMasking";

  /** Log operation name for row level security evaluation. */
  public static final String OP_ROW_SECURITY = "applyRowLevelSecurity";

  /** Base path for authentication endpoints. */
  public static final String PATH_AUTH_BASE = "/api/v1/auth";

  /** Prefix path for authentication sub-endpoints. */
  public static final String PATH_AUTH_PREFIX = "/api/v1/auth/";

  /** Pre-compiled regex pattern validating safe entity attribute paths. */
  public static final Pattern PATTERN_SAFE_FIELD_PATH = Pattern.compile(REGEX_SAFE_FIELD_PATH);

  /** Pre-compiled regex pattern detecting malicious SQL injection sequences. */
  public static final Pattern PATTERN_MALICIOUS_SQL = Pattern.compile(REGEX_MALICIOUS_SQL_PATTERN);

  /** Pre-compiled regex pattern detecting XSS payload sequences. */
  public static final Pattern PATTERN_XSS = Pattern.compile(REGEX_XSS_PATTERN);

  /** Redacted mask written into logs instead of sensitive credentials or JWT tokens. */
  public static final String REDACTED_TOKEN = "[REDACTED]";

  /** Minimum HMAC secret key byte length required by RFC 7518 for HS256 signing. */
  public static final int MIN_JWT_SECRET_BYTES = 32;

  /** Maximum allowed dot-separated relation depth for dynamic sorting and filtering paths. */
  public static final int MAX_SORT_RELATION_DEPTH = 4;

  /** Lowercase URL-encoded parent traversal token rejected during path sanitization. */
  public static final String PATH_TRAVERSAL_ENCODED = "%2e%2e";

  /** Set of controller method names classified as read-only operations. */
  public static final Set<String> READ_OPERATIONS =
      Set.of(
          CommonConstant.METHOD_GET_BY_ID,
          CommonConstant.METHOD_GET_PAGE,
          CommonConstant.METHOD_GET_KEYSET_PAGE,
          CommonConstant.METHOD_GET_ALL,
          CommonConstant.METHOD_COUNT,
          CommonConstant.METHOD_EXISTS,
          CommonConstant.METHOD_AGGREGATE,
          CommonConstant.METHOD_GET_DISTINCT,
          CommonConstant.METHOD_GET_TOP,
          CommonConstant.METHOD_GET_METADATA,
          CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT,
          CommonConstant.METHOD_GET_SCHEMA_JSON,
          CommonConstant.METHOD_GET_SCHEMA_ZOD,
          CommonConstant.METHOD_GET_SCHEMA_CLIENT,
          CommonConstant.METHOD_GET_SCHEMA_TANSTACK,
          CommonConstant.METHOD_GROUP_BY_ANALYTICS,
          CommonConstant.METHOD_EXPORT_CSV,
          CommonConstant.METHOD_EXPORT_JSONL,
          CommonConstant.METHOD_COMPARE_ENTITY_DIFF,
          CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES,
          CommonConstant.METHOD_GET_ENTITY_HEALTH,
          AiConstant.METHOD_STREAM_EVENTS,
          AiConstant.METHOD_AI_QUERY,
          CommonConstant.STR_QUERY_AI,
          AiConstant.METHOD_GET_AI_CONTEXT,
          CommonConstant.STR_GET_AI_CONTEXT,
          PolicyConstant.METHOD_GET_POLICY_SUMMARY);

  /** Set of controller method names classified as delete operations. */
  public static final Set<String> DELETE_OPERATIONS =
      Set.of(CommonConstant.METHOD_DELETE_BY_ID, CommonConstant.METHOD_DELETE_BATCH);

  /** Error code emitted when startup security or framework configuration fails validation. */
  public static final String ERR_INVALID_CONFIGURATION = "error.configuration.invalid";

  /** Actionable Fail-Fast guidance when configured JWT HMAC secret lacks 256-bit entropy. */
  public static final String MSG_WEAK_JWT_SECRET =
      "Fail-Fast Configuration Error: Property 'app.framework.security.jwt-secret' must be at least 32 UTF-8 bytes (256 bits) for HMAC-SHA signing. Configure a strong secret via environment variable before starting.";

  /** Actionable Fail-Fast guidance when default page size exceeds configured max page size. */
  public static final String MSG_INVALID_PAGE_SIZE =
      "Fail-Fast Configuration Error: Property 'app.framework.default-page-size' cannot exceed 'app.framework.max-page-size'. Adjust paging limits in application.yml.";

  /** Ephemeral CSPRNG byte length generated for JWT signing when default secret is active in production. */
  public static final int EPHEMERAL_SECRET_BYTE_LENGTH = 64;

  /** Secure CSPRNG instance source constant check log when hardening default secret in production. */
  public static final String LOG_EPHEMERAL_JWT_SECRET =
      "Security Hardening: No custom 'app.framework.security.jwt-secret' configured in non-demo mode; activated ephemeral 512-bit CSPRNG signing key. Set an explicit environment secret for stateless multi-instance deployments.";

  /** Warning logged when demo JWT token endpoint is explicitly enabled for development/testing. */
  public static final String LOG_DEMO_JWT_ENDPOINT_ACTIVE =
      "Developer Mode: /system/studio or demo token minting endpoint is explicitly enabled via 'app.framework.studio.*'. Ensure both flags remain false in Production.";

  /** Method name on Spring Security AbstractConfiguredSecurityBuilder retrieving shared objects. */
  public static final String METHOD_GET_SHARED_OBJECT = "getSharedObject";

  /** Protected administrative surface identifier for Developer Live Studio and code ejection. */
  public static final String RESOURCE_ADMIN_STUDIO = "DEV_STUDIO";

  /** Protected administrative surface identifier for system resilience and customizer telemetry. */
  public static final String RESOURCE_ADMIN_TELEMETRY = "SYSTEM_TELEMETRY";

  /** Operation identifier recorded when authorizing administrative surface access. */
  public static final String OP_ACCESS_ADMIN_SURFACE = "ACCESS_ADMIN_SURFACE";

  /** Default L1 Caffeine cache TTL in seconds for database-driven RBAC lookups. */
  public static final long DEFAULT_DB_RBAC_CACHE_TTL_SECONDS = 60L;

  /** Error code emitted when X-Tenant-ID header mismatches the signed JWT tenantId claim. */
  public static final String ERR_TENANT_CLAIM_MISMATCH = "error.security.tenant.mismatch";

  /** Message returned when X-Tenant-ID header mismatches the signed JWT tenantId claim. */
  public static final String MSG_TENANT_CLAIM_MISMATCH =
      "Request X-Tenant-ID header does not match authenticated JWT tenantId claim";

  /** Error code emitted when database RBAC store cannot be queried with no cached fallback. */
  public static final String ERR_DB_RBAC_UNAVAILABLE = "error.security.rbac.unavailable";

  /** Message returned when database RBAC snapshot cannot be loaded in fail-closed mode. */
  public static final String MSG_DB_RBAC_UNAVAILABLE =
      "Authorization policy store is temporarily unavailable";

  /** Default grace period (seconds) beyond TTL where stale DB-RBAC snapshot fallback is allowed. */
  public static final long DEFAULT_DB_RBAC_STALE_GRACE_SECONDS = 300L;

  /** Error code emitted when strict tenant claim mode rejects a JWT missing tenantId. */
  public static final String ERR_MISSING_TENANT_CLAIM = "error.security.tenant.claim.missing";

  /** Message returned when strict tenant claim mode rejects a JWT without tenantId claim. */
  public static final String MSG_MISSING_TENANT_CLAIM =
      "Authenticated JWT must carry a valid tenantId claim";

  /** Default maximum GraphQL query nesting depth permitted before rejecting query bombs. */
  public static final int DEFAULT_GRAPHQL_MAX_DEPTH = 6;

  /** Default maximum GraphQL operation/field complexity permitted per request. */
  public static final int DEFAULT_GRAPHQL_MAX_COMPLEXITY = 128;

  /** HTTP Strict-Transport-Security response header name. */
  public static final String HEADER_STRICT_TRANSPORT_SECURITY = "Strict-Transport-Security";

  /** Default HSTS max-age duration in seconds (1 year = 31536000L). */
  public static final long DEFAULT_HSTS_MAX_AGE_SECONDS = 31536000L;

  /** Standard HSTS directive emitted on HTTPS responses. */
  public static final String HEADER_VALUE_HSTS = "max-age=31536000; includeSubDomains";

  /** Startup warning logged when security is active with permissive development defaults. */
  public static final String LOG_WARN_PERMISSIVE_SECURITY_DEFAULT =
      "Security hardening advisory: app.framework.security.{} uses a permissive dev default ({}). Configure production values before internet exposure.";

  /** Startup warning logged when non-security framework flags use permissive development defaults. */
  public static final String LOG_WARN_PERMISSIVE_FRAMEWORK_DEFAULT =
      "Security hardening advisory: app.framework.{} uses a permissive dev default ({}). Configure production values before internet exposure.";

  /** Configuration flag key label for default-deny-unannotated-entities. */
  public static final String STR_DEFAULT_DENY_UNANNOTATED = "default-deny-unannotated-entities";

  /** Configuration flag key label for require-authenticated-api-paths. */
  public static final String STR_REQUIRE_AUTH_API_PATHS = "require-authenticated-api-paths";

  /** Configuration property key label for cors-allowed-origin-patterns. */
  public static final String STR_CORS_ALLOWED_ORIGIN_PATTERNS = "cors-allowed-origin-patterns";

  /** Configuration flag key label for graphql-introspection-enabled. */
  public static final String STR_GRAPHQL_INTROSPECTION_ENABLED = "graphql-introspection-enabled";

  /** Default number of trusted reverse-proxy hops stripped from the right of X-Forwarded-For. */
  public static final int DEFAULT_TRUSTED_PROXY_HOPS = 1;

  /** Validation message emitted when trustedProxyHops is less than 1. */
  public static final String MSG_INVALID_TRUSTED_PROXY_HOPS =
      "app.framework.security.trusted-proxy-hops must be >= 1 when configured.";

  /** Startup warning logged when trustForwardedHeaders is enabled. */
  public static final String LOG_WARN_TRUST_FORWARDED_HEADERS =
      "Security hardening notice: app.framework.security.trust-forwarded-headers=true using trustedProxyHops={}. Verify this matches the exact count of trusted reverse proxies (e.g. Cloudflare -> ALB = 2) so clients cannot spoof X-Forwarded-For.";

  /** Warning logged when co-declared @HumanPolicy adds a role not present in @EntitySecurity. */
  public static final String LOG_WARN_POLICY_WIDENS_ROLES =
      "Security policy merge notice: @HumanPolicy introduces role '{}' not declared in @EntitySecurity; role excluded by strict 0.1.7 intersection.";

  /** Warning logged when @EntitySecurity and @HumanPolicy share zero overlapping roles. */
  public static final String LOG_WARN_POLICY_INTERSECTION_EMPTY =
      "Security policy merge intersection is empty; denying access (fail-closed) because @EntitySecurity and @HumanPolicy share no common role.";

  /** Sentinel role token guaranteeing fail-closed denial on empty policy role intersections. */
  public static final String DENY_UNMATCHED_ROLE_MARKER = "__NWVMC_DENY_EMPTY_INTERSECTION__";

  /** Ant pattern permitting HMAC-SHA256 signed local storage downloads. */
  public static final String PATH_STORAGE_SIGNED_DOWNLOAD = "/api/v1/storage/signed-download/**";

  /** Minimal Actuator info endpoint permitted alongside health when Developer Studio is enabled. */
  public static final String PATH_ACTUATOR_INFO = "/actuator/info";

  /** Default per-second cap for unauthenticated signed local download requests per IP. */
  public static final int DEFAULT_SIGNED_DOWNLOAD_RATE_LIMIT = 20;

  /** Configuration flag label for graphql-mutations-enabled. */
  public static final String STR_GRAPHQL_MUTATIONS_ENABLED = "graphql-mutations-enabled";

  /** Configuration flag label for require-jwt-tenant-claim. */
  public static final String STR_REQUIRE_JWT_TENANT_CLAIM = "require-jwt-tenant-claim";

  /** Configuration flag label for trust-forwarded-headers. */
  public static final String STR_TRUST_FORWARDED_HEADERS = "trust-forwarded-headers";

  /** Configuration flag label for studio.enabled. */
  public static final String STR_STUDIO_ENABLED = "studio.enabled";

  /** Configuration flag label for rate-limit.distributed. */
  public static final String STR_RATE_LIMIT_DISTRIBUTED = "rate-limit.distributed";

  /** Bucket key prefix isolating unauthenticated signed-download requests. */
  public static final String BUCKET_PREFIX_SIGNED = "signed:ip:";
}
