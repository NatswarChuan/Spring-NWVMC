# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `0.1.x` (`0.1.5` latest) | Supported |
| `< 0.1.0` (`0.0.x`) | End of support |

## Production Security Hardening Checklist (`0.1.5`)

When deploying `io.github.natswarchuan:spring-nwvmc:0.1.5` in production:

1. **Configure a strong JWT signing secret, tenant claim enforcement, rate limiting, and proxy trust boundaries** (`SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS = 3600L`):
   ```yaml
   app:
     framework:
       security:
         enabled: true
         jwt-secret: ${JWT_SECRET}                 # >= 32 UTF-8 bytes (HS256) / >= 64 bytes (HS512)
         fail-fast-weak-jwt-secret: true
         default-deny-unannotated-entities: true
         require-authenticated-api-paths: true
         require-jwt-tenant-claim: true
         trust-forwarded-headers: false
         database-rbac-stale-grace-seconds: 300
         graphql-introspection-enabled: false
         graphql-max-query-depth: 6
         graphql-max-query-complexity: 128
         cors-allowed-origin-patterns: https://app.example.com
         websocket-allowed-origin-patterns: https://app.example.com
         websocket-allow-query-token: false
         rate-limit:
           enabled: true
           general-per-second: 100
           auth-per-second: 20
   ```
   > **Important:** With `require-authenticated-api-paths: true`, Spring Security enforces authentication across `/api/v1/**` (including File Storage `/api/v1/storage/*`, GraphQL `/api/v1/graphql`, AI routes `/ai/query`, SSE `/events`, and `@CustomEndpoint` routes). Explicitly allowlist ONLY intentionally public read-only paths via a `SecurityIdentityCustomizer` bean (filter-chain customizers execute prior to `.anyRequest().authenticated()`).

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
       ai:
         enabled: false
         natural-language-query-enabled: false
   ```

3. **Restrict CORS, WebSocket origins & multi-tenant claim parity:**
   - Configure both `cors-allowed-origin-patterns` and `websocket-allowed-origin-patterns` explicitly (when `websocket-allowed-origin-patterns` is blank, `WebSocketSecurityUtil` falls back to loopback origins rather than `*`; use `SecurityIdentityCustomizer` when programmatic dynamic allowlists are needed).
   - Keep `websocket-allow-query-token: false` (default in `0.1.5`) and authenticate STOMP handshakes via `Authorization: Bearer <token>`. `@MultiTenant` broadcasts fail closed when no tenant context is bound, and `ownerField`-scoped entity broadcasts are suppressed.
   - With `require-jwt-tenant-claim: true`, non-bypass callers MUST present a `tenantId` JWT claim matching `X-Tenant-ID`. Implement `SecurityIdentityCustomizer` when custom upstream claims are required.
   - Always annotate ALL 4 DB-RBAC entities (`@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity`) with `@EntitySecurity(writeRoles = {"ROLE_SUPER_ADMIN"}, deleteRoles = {"ROLE_SUPER_ADMIN"})`.

4. **Broadcast masking, SSRF guardrails, query redaction & multi-pod SPIs:**
   - `@FieldSecurity` fields are masked via least-privilege detached copies before WebSocket STOMP broadcasts or `@EntityWebhook` deliveries.
   - `WebhookSsrfGuardUtil` and `JavaHttpClientWebhookTransportProvider` block loopback/private/link-local/CGNAT/ULA/metadata IP targets fail-closed by default (`HttpClient.Redirect.NEVER`, 5s timeout); replace via `WebhookHttpTransportProvider` SPI only if internal callbacks are explicitly audited and allowlisted.
   - `LocalDiskStorageProvider` enforces canonical CWE-22 containment; `AwsS3StorageProvider` fails fast on missing credentials/bucket or HTTP status `>= 300`; `StorageHttpClientUtil.redactSignedQueryTokens` strips all URL query parameters (`X-Amz-Credential`, `X-Amz-Security-Token`, `X-Amz-Signature`); built-in `GoogleCloudStorageProvider` fails closed with `StorageConfigurationException` unless replaced by a custom `FileStorageProvider` bean.
   - For multi-pod Kubernetes deployments (`replicas > 1`), register custom `DistributedLockProvider`, `IdempotencyStoreProvider`, `WebhookHttpTransportProvider`, and `RateLimiterProvider` beans ahead of built-in defaults.

## Reporting a Vulnerability

Please report suspected security vulnerabilities privately by opening a **GitHub Security Advisory** on https://github.com/NatswarChuan/Spring-NWVMC/security/advisories/new rather than filing a public issue.

Include:
- Affected version and Spring Boot version
- Minimal entity/controller configuration reproducing the issue
- Observed vs expected HTTP status or security behavior

Reports are acknowledged within 48 hours, with coordinated disclosure after a patched release is available.
