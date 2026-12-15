# Migration Guide (`Spring-NWVMC`)

Upgrade instructions for moving safely across `0.1.0 -> 0.1.1 -> 0.1.2 -> 0.1.3`.

## Upgrading `0.1.2` -> `0.1.3`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.3`.
2. **Restrict REST CORS origins in production:** Set `app.framework.security.cors-allowed-origin-patterns` (comma-separated origins, e.g. `https://app.example.com`) alongside `websocket-allowed-origin-patterns`.
3. **WebSocket/STOMP Auto-Configuration:** Simply keeping `spring-boot-starter-websocket` on the classpath now auto-registers the pure-Java `WebSocketMessageBrokerConfigurer` bridge for `/ws-connect/**` with JWT handshake enforcement and `@FieldSecurity` broadcast masking.
4. **Distributed Multi-Pod `IdempotencyStoreProvider` SPI:** Minimal 3-method providers now transition keys out of `PROCESSING` via default `saveCompletedResponse(...)` delegation; production Redis/JDBC stores should also override `claimInFlightKeyWithToken`, `markInFlightKeyCompletedWithToken`, and `removeInFlightKeyOnFailureWithToken` for immediate failure cleanup and fenced claim ownership.

## Upgrading `0.1.1` -> `0.1.2`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.2`.
2. **Add `springdoc-openapi-starter-webmvc-ui` explicitly** (`2.6.0` on Boot `3.3.x`, `2.8.9+` on Boot `3.4+`) if OpenAPI / Swagger UI is enabled.
3. **Configure `0.1.2` security guardrails in `application.yml`:**
   - `app.framework.security.require-jwt-tenant-claim: true` (`false` only in local `dev`/`test` for tenant-less dev tokens)
   - `app.framework.security.trust-forwarded-headers: false`
   - `app.framework.security.database-rbac-stale-grace-seconds: 300`
   - `app.framework.security.graphql-introspection-enabled: false` (`true` in `dev` if interactive tooling needs `/api/v1/graphql/schema`)
   - `app.framework.security.graphql-max-query-depth: 6`
   - `app.framework.security.graphql-max-query-complexity: 128`
   - `app.framework.security.websocket-allowed-origin-patterns`
4. **Standardize `Idempotency-Key`** (`HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY`); optional `@AutoParam` query parameters must declare `required = false`.
5. **Custom `@AutoCacheable` regions**: `CacheEngineFactoryHelper` uses zero-arg dynamic `CaffeineCacheManager` and `ConcurrentMapCacheManager` constructors so custom cache names work automatically.

## Upgrading `0.1.0` -> `0.1.1`
- Default JWT expiration dropped from 10 years to `3600` seconds; configure `${JWT_SECRET}` (>= 32 UTF-8 bytes) and enable `default-deny-unannotated-entities: true` + `require-authenticated-api-paths: true`.
- Declare `spring-boot-starter-websocket` explicitly when WebSocket/STOMP is active.
