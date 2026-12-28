# Migration Guide (`Spring-NWVMC`)

Upgrade instructions for moving safely across `0.1.0 -> 0.1.1 -> 0.1.2 -> 0.1.3 -> 0.1.4 -> 0.1.5 -> 0.1.6`.

---

## Upgrading `0.1.5` -> `0.1.6`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.6` (optional JitPack mirror: `v0.1.6`). Baseline Swagger aligned to `2.2.22` matching Boot `3.3.13` + `springdoc:2.6.0`; pass `springdoc:2.8.9+` and `swagger:2.2.30` on Spring Boot `3.4.5+`/`3.5.0+`. Keep `<parameters>true</parameters>` enabled.
2. **Trusted Reverse-Proxy Hops (`app.framework.security.trusted-proxy-hops`):** Default is `1` (rightmost-`N`-hop zero-DNS literal IPv4/IPv6 parsing when `trust-forwarded-headers: true`; set `2` behind `Cloudflare -> ALB`). `extractFirstForwardedIp` is `@Deprecated(forRemoval = true)`.
3. **Strict Tenant Identifier Allowlist (DB-RBAC Wildcard Excluded):** HTTP `X-Tenant-ID`, JWT `tenantId` claims, and `StorageTenantAclUtil` enforce `^[A-Za-z0-9._-]{1,64}$` (rejecting `..`, `/`, `\`, `*`, `?`, and CTL chars with `400`). **Database RBAC assignment rows (`@UserRoleTenantId`) continue to support `tenantId = "*"` for global grants.**
4. **`@PublishCloudEvent` After-Commit Timing & Outbox Control:** `app.framework.event.cloud-event-after-commit` defaults to `true` (dispatched after commit; **at-most-once on JVM crash** — use `@Transactional` `OutboxEvent` for durable at-least-once delivery). `app.framework.event.outbox-block-on-failed-aggregate` defaults to `true`.
5. **Global SSE Cap & Pre-Read Storage Guard:** `app.framework.realtime.max-total-emitters` defaults to `10000` (`429` above cap) with a `WeakReference` heartbeat sweeper; uploads check `blocked-extensions`/`allowed-extensions` before buffering and stream-bound to return `413` on overflow.
6. **CSV/JSONL Streaming, Pagination & Security Hardening:** Added keyset-stream `Writer` overloads (`executeCsvExport(..., Writer)` / `executeJsonlExport(..., Writer)`), two-step ID pagination for joined queries, `Locale.ROOT` across internal case folding, `DENY` RBAC `ROLE_`/case normalization, `AuditSnapshotMaskingUtil` `[REDACTED]` secret masking, `LockAcquireRequestDto` fenced lock overloads, BOM/Unicode CSV formula neutralization, `Vary: Origin` preservation, strict `application/json` & `*+json` media-type checking + `413` body cap, and extended `CustomContainerErrorController` statuses (`406`/`409`/`412`/`422`/`502`/`504`).
7. **Ejection & Diagnostics:** Code ejection protects custom `@MultiTenant`/`ownerField` columns in `applyMutableFields`, emits `L`/`F`/`D` literal suffixes, and emits `ERR_EJECT_ENTITY_NOT_FOUND` on `404`. `StartupFailureAnalysisUtil` matches exact Spring placeholders and `getSimpleName()`.
8. **Backward Compatibility:** All `0.1.5` public contracts remain binary-compatible; `OAuth2SecurityProperties`, `OAuth2ProviderProperties`, and `IdempotentConstant.HEADER_IDEMPOTENCY_KEY` remain deprecated until `0.2.0`.

---

## Upgrading `0.1.4` -> `0.1.5`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.5` (optional JitPack mirror: `v0.1.5`; Spring Boot `3.3.13` baseline, Swagger `2.2.30`). Keep `<parameters>true</parameters>` enabled in `maven-compiler-plugin`.
2. **Default-On `RateLimitingFilter`:** `app.framework.security.rate-limit.enabled` now defaults to `true` (non-breaking starter defaults `1000` req/s general, `20` req/s auth). Tighten `application-prod.yml` to `100`/`20`.
3. **WebSocket/STOMP Hardening:** `websocket-allow-query-token` now defaults to `false` (prefer `Authorization: Bearer` header). `@MultiTenant` broadcasts fail closed when tenant context is absent; `ownerField`-scoped entity broadcasts are suppressed.
4. **Ejection Bundle DTO & Mass-Assignment Safety:** `EjectedCodeBundleDto.generatedFiles` now contains strictly 5 compilable `.java` files; the post-ejection checklist moved to `EjectedCodeBundleDto.migrationChecklist`. `toEntity()` excludes protected audit fields, `@MultiTenant#tenantField()`, and `@EntitySecurity#ownerField()`, marks them `READ_ONLY`, and copies `jakarta.validation.constraints.*` onto `<Entity>EjectedDto`.
5. **Direct `createDto`/`updateDto` Binding & Validation Details:** `@AutoRestController(createDto/updateDto)` deserializes and validates directly into the configured DTO (including batch `List<CreateDto>`) using the host `ObjectMapper`. `ValidationErrorExtractorUtil` captures class-level `getGlobalErrors()` and nested `FieldError` details inside `HandlerMethodValidationException`.
6. **Spring Boot `3.4+`/`3.5+` & AOT Improvements:** `SecurityHeadersPolicyBridge` probes `permissionsPolicyHeader` before deprecated `permissionsPolicy`; `SpringMvcEndpointBridge` forwards `HandlerMapping` builder options to `RequestMappingInfo`; `AotRuntimeHintsUtil` registers host `@AutoConfigurationBean`/`@AutoComponent`/`@AutoService` beans and controller-referenced DTO graphs. Use `springdoc-openapi-starter-webmvc-ui:2.8.9+` on Boot `3.4+`/`3.5+`.
7. **Storage Query Redaction, Webhook Permits & Dev Studio Anti-Fingerprinting:** `StorageHttpClientUtil.redactSignedQueryTokens` strips all signed URL query parameters (`X-Amz-Credential`, `X-Amz-Security-Token`, `X-Amz-Signature`); `WebhookDispatcherHelper` prevents Semaphore permit inflation on `InterruptedException`; Dev Studio hides the version badge by default (`hideFrameworkFingerprint: true`), hides the Swagger button when Swagger UI is disabled, displays per-card dynamic endpoint counts, and adds WCAG AA contrast + copy feedback (`studio.js.copied`).
8. **Backward Compatibility:** `OAuth2SecurityProperties` and `OAuth2ProviderProperties` remain `@Deprecated(since = "0.1.4", forRemoval = true)` until `0.2.0`.

---

## Upgrading `0.1.3` -> `0.1.4`

1. **Bump Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.4` (optional JitPack mirror: `v0.1.4`). Note `resilience4j-spring-boot3` was replaced by `resilience4j-circuitbreaker` + `resilience4j-retry` (keep `spring-boot-starter-actuator` if using `/actuator/*`).
2. **`@HttpCacheable` private-by-default:** Responses default to `Cache-Control: private` with `Vary: Authorization, X-Tenant-ID` and caller/tenant-salted ETags. Pass `isPrivate = false` explicitly only on truly public non-sensitive endpoints.
3. **File Storage & CSV/JSONL Imports:** Active extensions (`.html`, `.htm`, `.svg`, `.js`, `.mjs`, `.xhtml`, `.xml`) are blocked by default and keys are namespaced by active tenant when bound. Configure `app.framework.storage.blocked-extensions` only if audited.
4. **Strict `-parameters` Toggle & `@StateMachine` Validation:** Set `app.framework.aop.fail-fast-missing-parameters-flag: true` to fail startup/resolution fast when javac `-parameters` is omitted. Malformed `@StateMachine` transition rules (missing `:`) now fail fast at boot.
5. **Zero-Lock-In Code Ejection & AOT:** Ejected `ServiceImpl` throws Spring `ResponseStatusException(HttpStatus.NOT_FOUND, ...)` and calls `request.applyMutableFields(existing)` so `id`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`, `deleted`, and `version` remain protected on updates. `app.framework.studio.enabled: true` is required in `dev`/`local` to access `/system/studio/eject`. Adds `META-INF/nwvmc-aot-index.properties` indexing and `ControllerOperationVerbUtil` verb resolution on `@CustomEndpoint`.
6. **Transactional Outbox Schema:** Nullable columns `locked_by`, `locked_at`, and `next_retry_at` were added to `OutboxEvent` for multi-pod lease claiming and exponential backoff. Add these columns in Flyway/Liquibase when using `ddl-auto: validate`.

---

## Upgrading `0.1.2` -> `0.1.3`

1. **Bump Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.3` (optional JitPack mirror: `v0.1.3`).
2. **Configure REST CORS allowed origin patterns:** Set `app.framework.security.cors-allowed-origin-patterns` explicitly (e.g., `https://app.example.com`) alongside `websocket-allowed-origin-patterns`; review `StartupDiagnosticsUtil` startup hardening advisories when permissive defaults are active.
3. **WebSocket/STOMP Auto-Bridge:** Including `spring-boot-starter-websocket` automatically registers the pure-Java `WebSocketMessageBrokerConfigurer` proxy bridging `/ws-connect/**` with fail-closed Bearer JWT handshake authentication and `@FieldSecurity` detached-copy broadcast masking.
4. **Custom `IdempotencyStoreProvider` SPI:** Implement the 3 mandatory required interface core methods (`evaluateIdempotency`, `saveCompletedResponse`, `clearAll`); `markInFlightKeyCompleted` now defaults cleanly to `saveCompletedResponse(...)` so minimal 3-method custom providers transition keys out of `PROCESSING`. Production distributed Redis/JDBC stores should additionally override `claimInFlightKey`, `removeInFlightKeyOnFailure`, and the UUIDv7-fenced `*WithToken` overloads (`claimInFlightKeyWithToken`, `markInFlightKeyCompletedWithToken`, `removeInFlightKeyOnFailureWithToken`).

---

## Upgrading `0.1.1` -> `0.1.2`

1. **Bump Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.2`.
2. **Explicit `springdoc-openapi-starter-webmvc-ui` (Optional Dependency):** Add explicitly when Swagger UI / OpenAPI is enabled (`2.6.0` on Boot `3.3.x`, `2.8.9+` on Spring Boot `3.4+`/`3.5+`).
3. **Production AppSec Properties (`application.yml`):** Configure `require-jwt-tenant-claim: true`, `trust-forwarded-headers: false`, `database-rbac-stale-grace-seconds: 300`, `graphql-introspection-enabled: false`, `graphql-max-query-depth: 6`, `graphql-max-query-complexity: 128`, and `websocket-allowed-origin-patterns`. In local `dev`/`test`, relax `require-jwt-tenant-claim` or `graphql-introspection-enabled` only if needed for tenant-less dev tokens/tooling.
4. **Standard `Idempotency-Key` Header:** Prefer `HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY` (`"Idempotency-Key"`; `X-Idempotency-Key` alias accepted when not sent with a conflicting value).
5. **Custom `@AutoCacheable` Regions & `@AutoParam(required = false)`:** Zero-arg dynamic `CaffeineCacheManager` and `ConcurrentMapCacheManager` beans resolve custom regions automatically; optional `@AutoParam` query parameters must declare `required = false`; `@EntityWebhook` supports `events()`, `includeFullPayload()`, and `secretHeader()`.

---

## Upgrading `0.1.0` -> `0.1.1`

- Set explicit `JWT_SECRET` (`>= 32` UTF-8 bytes for HS256 / `>= 64` bytes for HS512); default token expiration dropped from 10 years to `3600` seconds.
- Annotate `default-deny-unannotated-entities: true` and `require-authenticated-api-paths: true` in `application.yml` and register explicit public matchers in `SecurityIdentityCustomizer`.
- Add `spring-boot-starter-websocket` explicitly if using STOMP (`/ws`).
