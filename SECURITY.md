# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `0.1.x` | Supported |
| `< 0.1.0` (`0.0.x`) | End of support |

## Production Security Hardening Checklist

When deploying `io.github.natswarchuan:spring-nwvmc:0.1.1` in production:

1. **Configure a strong, shared JWT signing secret** (tokens default to a 1-hour / `3600s` TTL via `SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS`) via environment variable (**`>= 32` UTF-8 bytes** for HS256 / **`>= 64` UTF-8 bytes** for HS512; NEVER leave empty in multi-pod deployments or each JVM will generate an ephemeral per-pod CSPRNG key):
   ```yaml
   app:
     framework:
       security:
         enabled: true
         jwt-secret: ${JWT_SECRET}
         fail-fast-weak-jwt-secret: true
         default-deny-unannotated-entities: true
         require-authenticated-api-paths: true
   ```
   > **Important:** With `require-authenticated-api-paths: true`, Spring Security enforces authentication across `/api/v1/**` (including File Storage `/api/v1/storage/*`, GraphQL `/api/v1/graphql`, AI routes `/ai/query`, SSE `/events`, and `@CustomEndpoint` routes). Explicitly allowlist ONLY intentionally public read-only paths via a `SecurityIdentityCustomizer` bean (in `0.1.1+`, filter-chain customizers execute prior to `.anyRequest().authenticated()`).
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
3. **Restrict CORS & enforce `@MultiTenant` JWT claim parity:**
   - Restrict default `*` CORS origins to your approved frontend domains via `SecurityIdentityCustomizer`.
   - For `@MultiTenant` entities, `MultiTenantContextFilter` extracts `X-Tenant-ID` from the HTTP header and `JwtAuthenticationFilter` enforces JWT `tenantId` claim parity when present; additionally implement a `SecurityIdentityCustomizer` (or upstream auth filter) verifying tenant membership to prevent cross-tenant header spoofing.
   - Always annotate ALL 4 DB-RBAC entities (`@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity`) with `@EntitySecurity(writeRoles = {"ROLE_SUPER_ADMIN"}, deleteRoles = {"ROLE_SUPER_ADMIN"})`.
4. **Configure query guardrails, outbound webhook SSRF policy & multi-pod SPIs:**
   ```yaml
   app:
     framework:
       query-guardrails:
         max-join-depth: 3
         max-filter-criteria: 25
         max-page-size: 100
         max-unpaged-fetch-limit: 5000
   ```
   - `WebhookSsrfGuardUtil` and `JavaHttpClientWebhookTransportProvider` block private/loopback/link-local/CGNAT/ULA/metadata IP targets fail-closed by default (`HttpClient.Redirect.NEVER`, 5s timeout); if internal network webhook callbacks are explicitly required, register a custom `WebhookHttpTransportProvider` `@Bean` enforcing your allowlist.
   - `LocalDiskStorageProvider` enforces canonical CWE-22 root containment; `AwsS3StorageProvider` fails fast on missing credentials/bucket or HTTP status `>= 300`; built-in `GoogleCloudStorageProvider` fails closed with `StorageConfigurationException` unless replaced by a custom `FileStorageProvider` bean (credentials path auto-signing is not built in).
   - For multi-pod Kubernetes deployments (`replicas > 1`), register custom `DistributedLockProvider`, `IdempotencyStoreProvider`, `WebhookHttpTransportProvider`, and `RateLimiterProvider` beans (which automatically supersede the built-in defaults in `0.1.1+`).

## Reporting a Vulnerability

Please report suspected security vulnerabilities privately by opening a **GitHub Security Advisory** on https://github.com/NatswarChuan/Spring-NWVMC/security/advisories/new rather than filing a public issue.

Include:
- Affected version and Spring Boot version
- Minimal entity/controller configuration reproducing the issue
- Observed vs expected HTTP status or security behavior

Reports are acknowledged within 48 hours, with coordinated disclosure after a patched release is available.
