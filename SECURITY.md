# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `0.1.x` (`0.1.3` latest) | Supported |
| `< 0.1.0` (`0.0.x`) | End of support |

## Production Security Hardening Checklist (`0.1.3`)

When deploying `io.github.natswarchuan:spring-nwvmc:0.1.3` in production:

1. **Configure a strong JWT signing secret, tenant claim enforcement, CORS/WebSocket origins, and proxy trust boundaries** (`SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS = 3600L`):
   ```yaml
   app:
     framework:
       security:
         enabled: true
         jwt-secret: ${JWT_SECRET}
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
   ```
   > **Important:** With `require-authenticated-api-paths: true`, Spring Security enforces authentication across `/api/v1/**`. Explicitly allowlist public read-only paths via a `SecurityIdentityCustomizer` bean (which executes prior to `.anyRequest().authenticated()`).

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
         enabled: false
       ai:
         enabled: false
         natural-language-query-enabled: false
   ```

3. **Broadcast masking, SSRF guardrails & multi-pod SPIs:**
   - `@FieldSecurity` fields are masked via least-privilege detached copies before WebSocket STOMP broadcasts or `@EntityWebhook` deliveries.
   - `WebhookSsrfGuardUtil` and `JavaHttpClientWebhookTransportProvider` block private/loopback/link-local/metadata SSRF targets fail-closed by default (`HttpClient.Redirect.NEVER`, 5s timeout).
   - `LocalDiskStorageProvider` enforces canonical CWE-22 containment; `AwsS3StorageProvider` fails fast on invalid credentials or HTTP status `>= 300`; built-in `GoogleCloudStorageProvider` fails closed unless replaced by a custom `FileStorageProvider` bean.
   - For multi-pod Kubernetes deployments, register custom `DistributedLockProvider`, `IdempotencyStoreProvider`, `WebhookHttpTransportProvider`, and `RateLimiterProvider` beans.

## Reporting a Vulnerability

Please report suspected security vulnerabilities privately via https://github.com/NatswarChuan/Spring-NWVMC/security/advisories/new rather than filing a public issue.

Reports are acknowledged within 48 hours, with coordinated disclosure after a patched release is available.
