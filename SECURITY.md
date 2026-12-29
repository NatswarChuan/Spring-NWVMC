# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `0.1.x` (`0.1.8` latest) | Supported (`Spring Boot 3.3.13 / 3.4.13 / 3.5.16`; upstream Boot `3.x` OSS EOL roadmap targets future `4.x` major baseline) |
| `< 0.1.0` (`0.0.x`) | End of support |

## Production Security Hardening Checklist (`0.1.8`)

When deploying `io.github.natswarchuan:spring-nwvmc:0.1.8` in production:

1. **Configure a strong JWT signing secret, tenant claim enforcement, rate limiting, SSRF allowlist, and proxy trust boundaries** (`SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS = 3600L`):
   ```yaml
   app:
     framework:
       cluster:
         redis-enabled: false                    # Set true with StringRedisTemplate for multi-pod clusters
       cache:
         redis:
           inspect-pttl-on-backfill: false       # Safe default; enable only when per-key PTTL lookup is desired
       event:
         outbox-block-on-failed-aggregate: true  # Durable CloudEvent outbox always active in 0.1.7+
       realtime:
         max-total-emitters: 10000
       security:
         enabled: true
         jwt-secret: ${JWT_SECRET}                 # >= 32 UTF-8 bytes (HS256) / >= 64 bytes (HS512)
         fail-fast-weak-jwt-secret: true
         default-deny-unannotated-entities: true
         require-authenticated-api-paths: true
         require-jwt-tenant-claim: true
         trust-forwarded-headers: false
         trusted-proxy-hops: 1                     # Set 2 behind two proxies (e.g., Cloudflare -> ALB)
         database-rbac-stale-grace-seconds: 300
         outbound-ssrf-allowed-hosts: []           # Empty fail-closed default for ThirdPartyRestClientHelper (5 MiB cap)
         graphql-introspection-enabled: false
         graphql-mutations-enabled: false          # Opt-in only after auditing RBAC/tenant rules
         graphql-max-query-depth: 6
         graphql-max-query-complexity: 128
         cors-allowed-origin-patterns: https://app.example.com
         websocket-allowed-origin-patterns: https://app.example.com
         websocket-allow-query-token: false
         rate-limit:
           enabled: true
           general-per-second: 100
           auth-per-second: 20
           signed-download-per-second: 20
           distributed: false                      # Opt-in Redis enforcement for auth + signed-download (503 on outage)
   ```
   > **Important:** With `require-authenticated-api-paths: true`, Spring Security enforces authentication across `/api/v1/**` (including File Storage `/api/v1/storage/*`, GraphQL `/api/v1/graphql`, AI routes `/ai/query`, SSE `/events`, and `@CustomEndpoint` routes, except HMAC-SHA256 capability downloads at `/api/v1/storage/signed-download/**` when storage is enabled). Explicitly allowlist ONLY intentionally public read-only paths via a `SecurityIdentityCustomizer` bean (filter-chain customizers execute prior to `.anyRequest().authenticated()`).

2. **Disable development tooling, OpenAPI/Swagger, and optional attack surfaces in `application-prod.yml`:**
   ```yaml
   springdoc:
     api-docs:
       enabled: false
     swagger-ui:
       enabled: false

   app:
     framework:
       studio:
         enabled: false
         demo-token-endpoint-enabled: false
         show-i18n-diagnostics: false
         hide-framework-fingerprint: true
       storage:
         enabled: false            # Enable only with authentication, S3/GCS, and explicit allowed-extensions
         # Default blocked-extensions include active web content (.html, .htm, .svg, .js, etc.), checked pre-read
       ai:
         enabled: false
         natural-language-query-enabled: false
   ```

3. **Restrict CORS, WebSocket origins, tenant syntax & multi-tenant claim parity:**
   - Configure both `cors-allowed-origin-patterns` and `websocket-allowed-origin-patterns` explicitly (when `cors-allowed-origin-patterns` is blank, CORS fails closed with an empty allowlist denying cross-origin requests; when `websocket-allowed-origin-patterns` is blank, `WebSocketSecurityUtil` falls back to loopback origins rather than `*`; use `SecurityIdentityCustomizer` when programmatic dynamic allowlists are needed).
   - Keep `websocket-allow-query-token: false` (default in `0.1.7`) and authenticate STOMP handshakes via `Authorization: Bearer <token>`. `@MultiTenant` broadcasts fail closed when no tenant context is bound, and `ownerField`-scoped entity broadcasts are suppressed. Null channel accessors and interceptor reflection errors fail closed, and percent-encoded separators (`%2f`, `%5c`, `%2a`, `%23`, `\`) are blocked.
   - HTTP `X-Tenant-ID`, JWT `tenantId` claims, and `StorageTenantAclUtil` enforce strict `^[A-Za-z0-9._-]{1,64}$` syntax (rejecting `..`, leading/trailing `.`, `/`, `\`, `|`, `*`, `?`, `[`, and CTL characters with HTTP `400`). DB-RBAC assignment rows (`@UserRoleTenantId`) deliberately preserve wildcard `"*"` for global roles.
   - With `require-jwt-tenant-claim: true`, non-bypass callers MUST present a `tenantId` JWT claim matching `X-Tenant-ID`. Implement `SecurityIdentityCustomizer` when custom upstream claims are required.
   - Always annotate ALL 4 DB-RBAC entities (`@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity`) with `@EntitySecurity(writeRoles = {"ROLE_SUPER_ADMIN"}, deleteRoles = {"ROLE_SUPER_ADMIN"})`.

4. **Proxy hops, strict API CSP, broadcast masking, SSRF guardrails & multi-pod SPIs:**
   - When `trust-forwarded-headers: true`, `trusted-proxy-hops` defaults to `1` (single load balancer); set `2` for double-proxy topologies such as `Cloudflare -> ALB`. Hop parsing checks rightmost literal IPv4/IPv6 addresses with zero DNS lookups and falls back to the remote socket address on short chains.
   - `SecurityHeadersPolicyBridge` applies `SecurityConstant.CSP_POLICY` globally by default so Swagger UI and Dev Studio HTML render out of the box; `SecurityConstant.CSP_POLICY_API_STRICT` (`default-src 'none'`) is exposed as a constant for JSON-only deployments configuring stricter CSP via `SecurityIdentityCustomizer`.
   - `@FieldSecurity` fields are masked via least-privilege detached copies before WebSocket STOMP broadcasts, SSE streams, or `@EntityWebhook` deliveries; `@AuditTrail` diffs redact `@FieldSecurity` and secret-named fields as `[REDACTED]`.
   - `WebhookSsrfGuardUtil` and `JavaHttpClientWebhookTransportProvider` block loopback/private/link-local/CGNAT/ULA/metadata/local-NAT64 (`64:ff9b:1::/48`)/IPv4-compatible (`::/96`) IP targets fail-closed by default (`HttpClient.Redirect.NEVER`, 5s timeout); replace via `WebhookHttpTransportProvider` SPI only if internal callbacks are explicitly audited and allowlisted.
   - `LocalDiskStorageProvider` enforces canonical CWE-22 containment, pre-read `blocked-extensions`/`allowed-extensions` checks, bounded upload/download streaming (HTTP `413`), CRLF stripping on `Content-Type`/`ETag` headers, and `GET`-only `len:val` verb-bound `?tenant=` HMAC-SHA256 expiring signed downloads (`LocalStorageSignatureUtil`; `PUT` rejected with `400 StorageConfigurationException`; `app.framework.storage.local.signing-secret` MUST differ from `JWT_SECRET`); `AwsS3StorageProvider` fails fast on missing credentials/bucket or HTTP status `>= 300`; `StorageHttpClientUtil.redactSignedQueryTokens` strips all URL query parameters (`X-Amz-Credential`, `X-Amz-Security-Token`, `X-Amz-Signature`); built-in `GoogleCloudStorageProvider` speaks pure-Java GCS JSON API v1 with RSA V4 signed URLs (`GcsHttpTransportUtil`, bounded downloads, single `AtomicReference` token cache).
   - Modifying `@CustomQuery` methods enforce strict tenant matching against `TenantContextHolder.getTenantId()` (`403` fail-closed on null map, unbound non-super-admin, or mismatched tenant). Receiver webhooks validate timestamp freshness via `WebhookHmacSignerHelper.verifySignatureWithTimestamp(WebhookTimestampVerifyRequestDto)`. Studio Actuator exposure is restricted strictly to `health` (+ `info` when enabled).
   - For multi-pod Kubernetes deployments (`replicas > 1`), enable `app.framework.cluster.redis-enabled: true` (with `spring-boot-starter-data-redis` + `StringRedisTemplate`) to activate the built-in pure-Java Redis SPI pack (`RedisIdempotencyStoreProvider` with `EVAL|`/`PROC|`/`HIT|` fencing & `503` on outages, `RedisDistributedLockProvider`, `RedisRateLimiterProvider`, `RedisAuditTrailStoreProvider`, and `RedisRealtimePubSubBroadcasterHelper` — **outbound-only / experimental in `0.1.8`; inbound SSE/WS fan-out planned for `0.1.9`**), or register custom SPI beans ahead of defaults. W3C `tracestate` propagation is capped at `512` bytes.

## Reporting a Vulnerability

Please report suspected security vulnerabilities privately by opening a **GitHub Security Advisory** on https://github.com/NatswarChuan/Spring-NWVMC/security/advisories/new rather than filing a public issue.

Include:
- Affected version and Spring Boot version
- Minimal entity/controller configuration reproducing the issue
- Observed vs expected HTTP status or security behavior

Reports are acknowledged within 48 hours, with coordinated disclosure after a patched release is available.
