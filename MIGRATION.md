# Migration Guide (`Spring-NWVMC`)

Upgrade instructions for moving safely across `0.1.0 -> 0.1.1 -> 0.1.2 -> 0.1.3 -> 0.1.4 -> 0.1.5 -> 0.1.6 -> 0.1.7 -> 0.1.8`.

---

## Upgrading `0.1.7` -> `0.1.8`

| Area | `0.1.7` Behavior | `0.1.8` Change (Action Required) |
| :--- | :--- | :--- |
| **Artifact Coordinate** | `io.github.natswarchuan:spring-nwvmc:0.1.7` | Bump to **`0.1.8`** (optional JitPack mirror: `v0.1.8`). Spring Boot default BOM remains `3.3.13`; CI verifies **`3.3.13`**, **`3.4.13`**, and **`3.5.16`**. |
| **Streaming CSV / JSONL Exports** | `AutoResponseBodyMethodReturnValueHandler` intercepted `StreamingResponseBody` (`{}` `937 B`), and `clearPersistenceContext()` called `flush()` without tx | Handler now delegates `StreamingResponseBody` to Spring MVC, `ExportStreamingBridgeUtil` sets UTF-8 `text/csv` / `application/x-ndjson` headers, and `clearPersistenceContext()` calls `clear()` only. |
| **Modifying `@CustomQuery` Tenant Guard** | Checked `:tenantId` presence/non-null only | Enforces strict match against `TenantContextHolder.getTenantId()`, rejecting unbound non-super-admin or mismatched values with HTTP `403`. |
| **Local Signed Downloads (Rolling-Upgrade Note)** | Unversioned pipe HMAC allowed `PUT` & unauthenticated URLs lacked tenant binding | **`GET`-only** (`PUT` rejected with `400 StorageConfigurationException`), rejects `|` in `fileId`, binds `?tenant=` using `len:val` verb-bound HMAC (**pre-`0.1.8` in-flight local signed URLs invalidate on rollout**). `storage.local.signing-secret` **must differ** from `JWT_SECRET`. |
| **Redis Cluster Rolling Upgrade** | Unscoped `nwvmc:cache:evict` pipe payload; stale fallback on idempotency CAS; dead `PTTL` reflection | Cache invalidation scopes by `pubsubChannelPrefix` using JSON `CacheInvalidationMessageDto` + `originPodId` echo filter (drain old pods during rolling upgrade). `RedisIdempotencyStoreProvider` separates `EVAL|`/`PROC|`/`HIT|` with zero stale fallback and throws `503 ServiceUnavailableBusinessException` on Redis outages. `app.framework.cache.redis.inspect-pttl-on-backfill` defaults to `false`. `RedisRealtimePubSubBroadcasterHelper` is **outbound-only / experimental in `0.1.8`** (inbound SSE/WS fan-out planned for `0.1.9`). |
| **Outbox Schema & Polling** | `payload VARCHAR(65535)` + single-column indexes | Apply **`V3__outbox_indexes.sql`** (`idx_outbox_status_retry_id` `(status, next_retry_at, id)` and `idx_outbox_agg_status_id` `(aggregate_type, aggregate_id, status, id)`) and use `TEXT` for `payload` (`COALESCE(o.version, 0) + 1` in bulk JPQL + UUIDv7 MDC `traceId`). CloudEvent publishing remains per-row Phase 2 strictly outside DB transactions. |
| **Outbound SSRF, Rate Limit & Studio Exposure** | `ThirdPartyRestClientHelper` lacked default SSRF checks/size cap; `studio.enabled=true` opened `/actuator/**` | SSRF blocking is ON by default (opt out explicitly via `app.framework.security.outbound-ssrf-allowed-hosts`); outbound reads capped at `5 MiB`. Public Studio Actuator restricted to `health`/`info` only. Added `rate-limit.signed-download-per-second: 20` and opt-in `rate-limit.distributed: false`. Removed phantom `app.framework.tracing.max-tracestate-length` metadata entry. |
| **TanStack Query v5 Codegen** | Raw `fetch().json()` missing auth & error checks | Hardened `GET /schema/tanstack` imports `./typescript`, adds `RequestOptions`, `requestJson`, `!res.ok` checks, and `encodeURIComponent`. |

> **Upstream Spring Boot `3.x` Support & `4.x` Roadmap Disclosure:** `Spring-NWVMC 0.1.x` pins Spring Boot `3.3.13` as its default BOM and tests against `3.4.13` and `3.5.16`. Because upstream Spring Boot `3.x` open-source maintenance reaches end-of-life over time, consumers requiring long-term commercial OSS patches should track Spring Boot `4.x` migration guidance and plan upgrades when the `Spring-NWVMC` major `4.x` baseline is announced (`0.1.x` remains strictly patch-only).

---

## Upgrading `0.1.6` -> `0.1.7`

| Area | `0.1.6` Behavior | `0.1.7` Change (Action Required) |
| :--- | :--- | :--- |
| **Artifact Coordinate** | `io.github.natswarchuan:spring-nwvmc:0.1.6` | Bump to **`0.1.7`** (optional JitPack mirror: `v0.1.7`). Keep Java 21 + `<parameters>true</parameters>`. |
| **Removed `@Deprecated` APIs** | `OAuth2SecurityProperties`, `OAuth2ProviderProperties`, `extractFirstForwardedIp`; `@Deprecated` on `IdempotentConstant.HEADER_IDEMPOTENCY_KEY` | **Zero `@Deprecated` annotations (`DEPRECATED_HITS=0`).** `OAuth2SecurityProperties`, `OAuth2ProviderProperties`, and `extractFirstForwardedIp` are removed (use hop-aware `extractClientIp`). `IdempotentConstant.HEADER_IDEMPOTENCY_KEY` remains as a non-deprecated alias (prefer `HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY`). |
| **Fail-Closed Defaults** | Several starter defaults allowed permissive local setups | Production defaults enforce `default-deny-unannotated-entities=true`, `require-authenticated-api-paths=true`, `require-jwt-tenant-claim=true`, `cors-allowed-origin-patterns=""`, `graphql-introspection-enabled=false`, `graphql-mutations-enabled=false`, `Redirect.NEVER`, and constructor default `useFqcnNames=true` on `DeclarativeCircuitBreakerHelper`. Opt out explicitly only in `application-dev.yml` / tests. |
| **Streaming CSV / JSONL Exports** | `AutoExportImportApi#exportCsv` / `exportJsonl` returned buffered `String` | Returns **`StreamingResponseBody`** directly (O(1) heap streaming with request-thread `SecurityContext` snapshot). Update direct interface callers and custom `@ServiceOverride` signatures. Pure-Java Spring boundary is now **`16` classes / `31` imports**. |
| **New `/schema/tanstack` Route** | `40` endpoints (`39` visible in Swagger) | **`41` endpoints (`40` visible in Swagger)** with `AutoSchemaApi#generateTanStackQueryHooks()` (`GET /api/v1/{entity}/schema/tanstack`). |
| **Durable CloudEvent Outbox Schema & Removed Property** | `tbl_outbox_events` without event kind/source columns; `app.framework.event.cloud-event-after-commit` flag | Add `event_kind` (`VARCHAR(32) NOT NULL DEFAULT 'DOMAIN'`) and nullable `cloud_event_source` (`VARCHAR(255)`) (see NovaMart `V2__outbox_cloud_events.sql`) when running `ddl-auto: validate`. **`app.framework.event.cloud-event-after-commit` was removed** — durable outbox persistence is always active and CloudEvents now publish strictly outside DB transactions. |
| **Multi-Pod Redis Cluster Pack** | Manual Redis SPI beans required | Optional built-in pack via `app.framework.cluster.redis-enabled: true` (requires `spring-boot-starter-data-redis` + `StringRedisTemplate`). Host beans override defaults cleanly. |
| **Local Signed Downloads & GCS** | `LOCAL` presigned URLs were unverified placeholders; `GCS` threw unconfigured error | Set `app.framework.storage.local.signing-secret` (`>= 32` UTF-8 bytes) for HMAC-SHA256 expiring downloads in `dev`/`prod`; built-in `GoogleCloudStorageProvider` now speaks GCS JSON API v1 + V4 signed URLs. |
| **Idempotency Fencing** | Non-token callers could evict in-flight keys | Unfenced callers (`claimToken = null`) are refused eviction/overwrite against token-fenced entries; prefer `*WithToken` overloads in custom stores. |
| **S107 DTO Overloads** | Multi-parameter token/datasource helpers | Prefer `JwtTokenIssueRequestDto` (`JwtTokenService#generateToken(JwtTokenIssueRequestDto)`) and `DataSourceClusterRegistrationDto`. |

> **Spring Boot 4.0 Readiness Notes:** All public domain annotations, DTOs, and SPIs remain free of deprecated Spring Boot 3.x APIs (`DEPRECATED_HITS=0`), static Spring coupling is pinned to `16` infrastructure classes (`31` imports), and `Spring-NWVMC` remains on the `0.1.x` patch line targeting Spring Boot `3.3.13` / `3.4.13` / `3.5.16` until a future major baseline aligned with upstream Spring Boot `3.x` EOL and `4.x` GA.

---

## Upgrading `0.1.5` -> `0.1.6`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.6` (optional JitPack mirror: `v0.1.6`). Baseline Swagger aligned to `2.2.22` matching Boot `3.3.13` + `springdoc:2.6.0`; pass `springdoc:2.8.9+` and `swagger:2.2.30` on Spring Boot `3.4.5+`/`3.5.0+`. Keep `<parameters>true</parameters>` enabled.
2. **Trusted Reverse-Proxy Hops (`app.framework.security.trusted-proxy-hops`):** Default is `1` (rightmost-`N`-hop zero-DNS literal IPv4/IPv6 parsing when `trust-forwarded-headers: true`; set `2` behind `Cloudflare -> ALB`). `extractFirstForwardedIp` is `@Deprecated(forRemoval = true)`.
3. **Strict Tenant Identifier Allowlist (DB-RBAC Wildcard Excluded):** HTTP `X-Tenant-ID`, JWT `tenantId` claims, and `StorageTenantAclUtil` enforce `^[A-Za-z0-9._-]{1,64}$` (rejecting `..`, `/`, `\`, `*`, `?`, and CTL chars with `400`). **Database RBAC assignment rows (`@UserRoleTenantId`) continue to support `tenantId = "*"` for global grants.**
4. **`@PublishCloudEvent` After-Commit Timing & Outbox Control (historical `0.1.6` note):** In `0.1.6`, `app.framework.event.cloud-event-after-commit` defaulted to `true`; **in `0.1.7`, this flag was removed** and durable outbox publishing outside Tx2 is always active. `app.framework.event.outbox-block-on-failed-aggregate` defaults to `true`.
5. **Global SSE Cap & Pre-Read Storage Guard:** `app.framework.realtime.max-total-emitters` defaults to `10000` (`429` above cap) with a `WeakReference` heartbeat sweeper; uploads check `blocked-extensions`/`allowed-extensions` before buffering and stream-bound to return `413` on overflow.
6. **CSV/JSONL Streaming, Pagination & Security Hardening:** Added keyset-stream `Writer` overloads (`executeCsvExport(..., Writer)` / `executeJsonlExport(..., Writer)`), two-step ID pagination for joined queries, `Locale.ROOT` across internal case folding, `DENY` RBAC `ROLE_`/case normalization, `AuditSnapshotMaskingUtil` `[REDACTED]` secret masking, `LockAcquireRequestDto` fenced lock overloads, BOM/Unicode CSV formula neutralization, `Vary: Origin` preservation, strict `application/json` & `*+json` media-type checking + `413` body cap, and extended `CustomContainerErrorController` statuses (`406`/`409`/`412`/`422`/`502`/`504`).
7. **Ejection & Diagnostics:** Code ejection protects custom `@MultiTenant`/`ownerField` columns in `applyMutableFields`, emits `L`/`F`/`D` literal suffixes, and emits `ERR_EJECT_ENTITY_NOT_FOUND` on `404`. `StartupFailureAnalysisUtil` matches exact Spring placeholders and `getSimpleName()`.
8. **Backward Compatibility (historical `0.1.6` note):** All `0.1.5` public contracts remained binary-compatible in `0.1.6`; in `0.1.7` (strict `0.1.x` patch policy, see the `0.1.6 -> 0.1.7` section above), `OAuth2*` properties were removed and `@Deprecated` hits dropped to `0`.

---

## Upgrading `0.1.4` -> `0.1.5`

1. **Update Maven / Gradle coordinate:** `io.github.natswarchuan:spring-nwvmc:0.1.5` (optional JitPack mirror: `v0.1.5`; Spring Boot `3.3.13` baseline, Swagger `2.2.30`). Keep `<parameters>true</parameters>` enabled in `maven-compiler-plugin`.
2. **Default-On `RateLimitingFilter`:** `app.framework.security.rate-limit.enabled` now defaults to `true` (non-breaking starter defaults `1000` req/s general, `20` req/s auth). Tighten `application-prod.yml` to `100`/`20`.
3. **WebSocket/STOMP Hardening:** `websocket-allow-query-token` now defaults to `false` (prefer `Authorization: Bearer` header). `@MultiTenant` broadcasts fail closed when tenant context is absent; `ownerField`-scoped entity broadcasts are suppressed.
4. **Ejection Bundle DTO & Mass-Assignment Safety:** `EjectedCodeBundleDto.generatedFiles` now contains strictly 5 compilable `.java` files; the post-ejection checklist moved to `EjectedCodeBundleDto.migrationChecklist`. `toEntity()` excludes protected audit fields, `@MultiTenant#tenantField()`, and `@EntitySecurity#ownerField()`, marks them `READ_ONLY`, and copies `jakarta.validation.constraints.*` onto `<Entity>EjectedDto`.
5. **Direct `createDto`/`updateDto` Binding & Validation Details:** `@AutoRestController(createDto/updateDto)` deserializes and validates directly into the configured DTO (including batch `List<CreateDto>`) using the host `ObjectMapper`. `ValidationErrorExtractorUtil` captures class-level `getGlobalErrors()` and nested `FieldError` details inside `HandlerMethodValidationException`.
6. **Spring Boot `3.4+`/`3.5+` & AOT Improvements:** `SecurityHeadersPolicyBridge` probes `permissionsPolicyHeader` before deprecated `permissionsPolicy`; `SpringMvcEndpointBridge` forwards `HandlerMapping` builder options to `RequestMappingInfo`; `AotRuntimeHintsUtil` registers host `@AutoConfigurationBean`/`@AutoComponent`/`@AutoService` beans and controller-referenced DTO graphs. Use `springdoc-openapi-starter-webmvc-ui:2.8.9+` on Boot `3.4+`/`3.5+`.
7. **Storage Query Redaction, Webhook Permits & Dev Studio Anti-Fingerprinting:** `StorageHttpClientUtil.redactSignedQueryTokens` strips all signed URL query parameters (`X-Amz-Credential`, `X-Amz-Security-Token`, `X-Amz-Signature`); `WebhookDispatcherHelper` prevents Semaphore permit inflation on `InterruptedException`; Dev Studio hides the version badge by default (`hideFrameworkFingerprint: true`), hides the Swagger button when Swagger UI is disabled, displays per-card dynamic endpoint counts, and adds WCAG AA contrast + copy feedback (`studio.js.copied`).
8. **Backward Compatibility (historical `0.1.5` note):** In `0.1.5`, `OAuth2SecurityProperties` and `OAuth2ProviderProperties` were `@Deprecated(since = "0.1.4", forRemoval = true)`; both were removed in `0.1.7` (`DEPRECATED_HITS=0`, see the `0.1.6 -> 0.1.7` section above).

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
