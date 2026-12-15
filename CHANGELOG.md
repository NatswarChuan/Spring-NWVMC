# Changelog

All notable changes to `io.github.natswarchuan:spring-nwvmc` are documented in this file following [Semantic Versioning](https://semver.org/).

## [0.1.3] - 2026-12-15

### Security
- **HSTS 1-Year Max-Age & Configurable REST CORS**: Fixed `SecurityHeadersPolicyBridge` HSTS `maxAgeInSeconds` to use `SecurityConstant.DEFAULT_HSTS_MAX_AGE_SECONDS` (`31536000L`); added `app.framework.security.cors-allowed-origin-patterns` wired through `SecurityConfig` and `SecurityFilterChainBridge`; added startup hardening warnings in `StartupDiagnosticsUtil` when permissive dev defaults remain enabled.
- **WebSocket/STOMP Fail-Closed Handshake & Auto-Bridge**: Wired `WebSocketStompConfig` into Spring WebSocket via a pure-Java `WebSocketMessageBrokerConfigurer` `@AutoBean` proxy (cleanly backing off when `spring-websocket` is absent); permitted `/ws-connect/**` while locking `/ws/**` under strict mode in `SecurityExposurePolicyBridge`; changed `WebSocketSecurityUtil.isHandshakeAuthorized` to fail closed when properties are missing.

### Fixed & Changed
- **Idempotency Claim Fencing, Guard Rollback & Minimal SPI Support**: Ordered CircuitBreaker permission acquisition before `@Idempotent` slot acquisition in `ControllerProxyTelemetryUtil` with rollback release for both idempotency tokens and `HALF_OPEN` permits on guard failures; propagated exclusive UUIDv7 `claimToken` values end-to-end across `IdempotencyManagerHelper`, `IdempotencyAspect`, `ProxyIdempotencyGuardHelper`, and `IdempotentClaimFencingUtil` (including fenced failure eviction and null-`expiresAt` NPE protection); updated `IdempotencyStoreProvider#markInFlightKeyCompleted` default to delegate to `saveCompletedResponse` for minimal 3-method SPI providers.

## [0.1.2] - 2026-12-08

### Security
- **Mandatory Tenant Claim Binding & Forwarded Header Gating**: Added `app.framework.security.require-jwt-tenant-claim` and `app.framework.security.trust-forwarded-headers` (default `false`) across `JwtAuthenticationFilter`, `TenantSecurityFilterHelper`, `RateLimitPartitionUtil`, and `TraceIdFilter` HSTS checks.
- **GraphQL Introspection, Depth & Complexity Limiter**: Added `graphql-introspection-enabled`, `graphql-max-query-depth`, and `graphql-max-query-complexity` enforcement in `GraphQLQueryGuardUtil`.
- **WebSocket Origin & Broadcast Least-Privilege Masking**: Restricted STOMP origins via `WebSocketSecurityUtil` and masked detached `@FieldSecurity` fields on STOMP broadcasts and `@EntityWebhook` deliveries via `FieldSecurityMaskingHelper.maskBroadcastDetachedCopy`.
- **DB-RBAC & Concrete Endpoint Guards**: Added `database-rbac-stale-grace-seconds` and fail-closed anonymous rejection in `RowLevelSecurityFilterHelper`.

### Fixed & Changed
- **Dynamic Cache Regions**: Used zero-arg dynamic `CaffeineCacheManager` and `ConcurrentMapCacheManager` constructors in `CacheEngineFactoryHelper` & `CacheConfig` so custom `@AutoCacheable` regions resolve automatically.
- **Optional `@AutoParam` & `Idempotency-Key`**: Marked optional `timestamp` (`TimeTravelDynamicApiController`) and `folder` (`FileStorageController`) parameters `required = false`; standardized `Idempotency-Key` (`HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY`) with conflict checking.
- **Webhook & Dev Studio Hardening**: Added `events()`, `includeFullPayload()`, and `secretHeader()` to `@EntityWebhook`; replaced hardcoded Dev Studio presets with dynamic controller routes, live entity counts, error checks, and RTL `dir="ltr"` code isolation.

## [0.1.1] - 2026-12-03

### Security
- **JWT Default TTL & Auth Bypass Hardening**: Reduced `SecurityConstant.DEFAULT_JWT_EXPIRATION_SECONDS` from 24h (`86400L`) to 1h (`3600L`); fixed IP spoofing bypasses in `RateLimitPartitionUtil`, JWT tenant claim binding in `JwtAuthenticationFilter` / `TenantSecurityFilterHelper`, wildcard RBAC role explosion in `DatabaseRbacSnapshotLoaderHelper`, GraphQL RBAC/projection enforcement in `DynamicGraphQLExecutionHelper`, SSE tenant subscription isolation in `SseEmitterRegistryHelper`, and CSV/AI NQL injection & query guardrails.
- **Storage & Outbound Webhook Protection**: Enforced real canonical-path CWE-22 confinement and exact UUIDv7/`id_` file matching in `LocalDiskStorageProvider`; added HTTP/HTTPS scheme routing, path-style host accuracy (`s3.<region>.amazonaws.com/<bucket>/<key>`), credential/bucket fail-fast (`StorageConfigurationException`), and real non-2xx HTTP status failure reporting in `AwsS3StorageProvider` & `StorageHttpClientUtil`; enforced `app.framework.storage.enabled` kill-switch in `FileStorageController` registration & `StorageProviderResolverHelper`; changed unconfigured `GoogleCloudStorageProvider` to fail closed; added `WebhookSsrfGuardUtil` fail-closed protection blocking loopback/private/link-local/CGNAT/ULA/metadata SSRF targets with pluggable `WebhookHttpTransportProvider` SPI.
- **`SecurityIdentityCustomizer` & `/system/studio` XSS Hardening**: Invoked `SecurityIdentityCustomizer` filter-chain hooks prior to `.anyRequest().authenticated()` in `SecurityFilterChainBridge` so custom `authorizeHttpRequests(requestMatchers(...))` rules apply deterministically; hardened `DevStudioHeadUtil` HTML (`&#39;`) and inline-JS (`\r`, `"`, `\u003c`, `\u003e`, `\u0026`) escaping and primary DI constructor in `DevStudioHtmlBuilderHelper`.

### Fixed & Changed
- **Persistence, Transactions & Workflow Reliability**: Standardized core write services on Spring `@Transactional(readOnly = true / rollbackFor = Exception.class)` and `persist()` for creates (`merge()` only on updates); removed `@Transactional` from `FileStorageServiceImpl`; added deterministic Spring `@Order` via `AspectOrderConstant`; protected audit/tenant/owner/computed/`@Id`/`@Version` fields from mass-assignment via `EntityPropertyGuardUtil`; enforced `@StateMachine` validation on creation & declarative updates; fixed deep clone inheritance & reset logic and `BusinessAction#entityMethod()` reflection dispatch.
- **Error Pipeline & RFC 9110 i18n**: Preserved HTTP `413` and business exceptions in `FileStorageController`; guarded committed responses via `DynamicHttpResponse.isCommitted()`; unwrapped `ServletException`/`MultipartException` and localized all `GlobalExceptionHandler` responses; implemented `ErrorController` + all HTTP verbs in `CustomContainerErrorController`; added RFC 9110 `Accept-Language` `q=` quality-weight ordering (`AcceptLanguageQualityUtil`) honoring `I18nLocalizationProperties`.
- **Bootstrap, Concurrency, Code Ejection & OpenAPI**: Replaced Caffeine idle expiry on active mutexes in `DistributedLockManagerHelper` with `AtomicInteger` ref-counted `ConcurrentHashMap.compute` reservation; honored custom `DistributedLockProvider`, `IdempotencyStoreProvider`, `WebhookHttpTransportProvider`, and `RateLimiterProvider` beans ahead of defaults in `PureJavaBeanRegistrarBridge`; made `PureJavaPropertiesBinderBridge` fail fast on invalid `BindException` coercion; cleaned up `DataSourceContextHolder.peekDataSourceKey()` thread-local unwind in `DataSourceRoutingAspect` / `ControllerProxyInvocationHandler`; normalized configured `base-path-prefix` in `DynamicControllerProxyRegistrarHelper`; fixed `<Entity>EjectedDto` class-to-filename alignment, boolean `isX()` getters, update `id` propagation, and setter fallback in `ControllerEjectionGeneratorUtil`/`ControllerEjectionDtoUtil` (verified by real `javac` compilation in unit tests); expanded `AotConstant` hints and added `FrameworkVersionUtil`; fixed `OpenApiDynamicPathsUtil` HTTP-verb-unique `operationId` and duplicate `BearerAuth` `SecurityRequirement` guards; synchronized all 21 `i18n/messages*.properties` bundles with `I18nBundleIntegrityTest`.
- **POM & Packaging Modernization**: Replaced `spring-boot-starter-parent` with `spring-boot-dependencies` BOM (`${spring-boot.version}` default `3.3.5`), bumped version to `0.1.1`, removed unused `mapstruct` / `commons-lang3` and machine-specific `gpg.executable`, marked `spring-boot-starter-websocket` optional, and added `Automatic-Module-Name`, `Implementation-Version`, `META-INF/LICENSE`, and reproducible build timestamps.

## [0.1.0] - 2026-11-25

### Added
- **Official Maven Central Release (`io.github.natswarchuan:spring-nwvmc:0.1.0`)**: Published signed JAR, Sources JAR, Javadoc JAR, and CycloneDX 1.6 SBOM via Sonatype Central Portal (no custom `<repositories>` block required).
- **Official GitHub Pages Documentation Portal (`https://natswarchuan.github.io/Spring-NWVMC-document/`)**: 34 topic-focused Hub-and-Spoke pages across 8 sections in 20 languages (including RTL `ar`, `fa`, `ur`), 133 deep annotation attribute specification cards, 16-step continuous walkthrough, and dedicated `#ai-agent-kit` page.
- **Universal AI-Agent Adoption Kit (`ai-agent-kit/` & `llms.txt`)**: Model-agnostic `INTRO.md`, `RULES.md`, `SKILL.md`, `CHECKLIST.md`, 6 machine-verified references (`01..06` including 60 annotations / 133 attributes, zero-`javap` non-annotation class/SPI import catalog, and SDD & TDD Playbook), 8 drop-in adapters (`AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, Cursor `.mdc`, GitHub Copilot, Windsurf, Cline/Roo Code, Generic LLM System Prompt), and 1-command installers (`install.ps1` / `install.sh`), empirically validated in a clean-room greenfield build (**NovaMart Multi-Merchant E-Commerce**, 10 modules including 4-entity Dynamic DB-RBAC + Apache JMeter `0.0%` error rate).
- **Runtime Hardening (`586` Surefire unit tests)**:
  - `@RateLimit` dynamic partitioning (`IP`/`USER`/`TENANT`/`GLOBAL`/`#SpEL`) + `X-RateLimit-Remaining`, `X-RateLimit-Reset`, and RFC 6585 `Retry-After` on HTTP `429`.
  - DB-RBAC fail-fast duplicate single-valued marker validator across all 14 marker annotations (`DatabaseRbacFailFastValidatorUtil`).
  - `@EntityCircuitBreaker` and `@EntityRetry` 4xx `BaseBusinessException` immunity (`CircuitBreakerErrorFilterUtil`, `DeclarativeRetryHelper` rethrows unwrapped 4xx client business exceptions directly instead of wrapping into `500 RetryExhaustedException`).
  - `@HttpCacheable` full header preservation (`ResponsePayloadWriterUtil.copyResponseEntityHeaders`), automatic `ApiResponse` wrapping, deterministic `ApiResponse.getData()` ETag hashing ignoring random per-request `traceId`/`timestamp` (`HttpCacheResponseReflectionUtil`), and zero double-wrapping of `ResponseEntity` (`DynamicResponseUtil`).
  - Split method-level and class-level `@TargetDataSource` AspectJ pointcuts in `DataSourceRoutingAspect`.

## [0.0.3] - 2026-11-15

### Added
- **Stage 1 — Hot-Path Optimization & GraalVM AOT**: Replaced reflective hot-path dispatch with `MethodHandleCacheUtil`, `LambdaAccessorUtil`, and `NwvmcRuntimeHintsRegistrar` (`META-INF/native-image`). Fixed varargs `MethodHandle.asFixedArity()` dispatch for `SecurityCustomizerProxyBridge`.
- **Stage 2 — Escape Hatch & Standard Code Ejection**: Added `@ServiceOverride` (`beanName`, `methodName`, `bypassAutoDispatch`), `EscapeHatchDispatchHelper`, `ControllerEjectionHelper`, and `DevEjectionController` (`GET /system/studio/eject`) to export standalone Spring MVC controller/service/repository scaffolds.
- **Database-Driven Declarative RBAC & Spring Security Customization**: Added 18 DB RBAC annotations (`@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity` and field tags incl. `@PermissionFieldMask`), `DynamicDatabaseRbacProviderHelper`, auto-eviction `DatabaseRbacCacheInvalidationListener`, and `SecurityIdentityCustomizer` authority augmentation & voter hooks (`augmentSubjectAuthorities`, `evaluateCustomAuthorization`).
- **Stage 3 — Production Guardrails**:
  - `QueryGuardrailProperties` & `QueryGuardrailEnforcerUtil` enforcing filter caps, join depth, and page-size bounds.
  - `EntityFailFastValidatorUtil` & `ComputedFieldFailFastUtil` validating entity metadata at startup.
  - `SurfaceAccessGuardrailUtil` & `SecurityExposurePolicyBridge` locking down `/system/studio` and `/api/v1/auth/token` in non-demo profiles.
  - `ExceptionCauseUnwrapperUtil` preserving full server-side stack traces while sanitizing client JSON responses.
- **Stage 4 — Enterprise Readiness**:
  - **Micrometer Metrics** (`DynamicEntityMetricsHelper`, `MetricConstant`) instrumenting entity operations, rate limiting, circuit breakers, and HTTP caching.
  - **IDE Config Metadata** (`spring-boot-configuration-processor` emitting `META-INF/spring-configuration-metadata.json` for `app.framework.*` and `spring-nwvmc.human-policies`).
  - **Zod Schema & Typed Fetch Client Codegen**: Added `GET /schema/zod` and `GET /schema/client` via `ZodAndClientGeneratorUtil` (`40` declared `@Auto*` contracts per entity: `15` Read in `AutoApiReadController` + `10` Write/Batch in `AutoWriteApi`/`AutoBatchApi` + `11` Enterprise in `AutoApiEnterpriseController` + `4` Export/Import in `AutoExportImportApi`; `38` exposed by default in Swagger/Studio).
  - **Runtime Hardening & Contract Projection (`P1.1`–`P2.3`)**: Enforced `@AutoRestController(readDto, createDto, updateDto)` at runtime via `ControllerDtoContractUtil`, deterministic entity cache keys & scoped eviction in `AutoCacheAspect` / `DynamicEntityCrudServiceImpl`, full `@MultiTenant`/RLS/ownership/masking parity in `DynamicGraphQLExecutionHelper` / `GraphQLSecurityEnforcementHelper`, bounded distinct/analytics/export fetches, `?expand=` & `/keyset?sort=` validation, `AtomicBoolean` single-flight drain retry in `TransactionalOutboxHelper`, and nested FK stub resolution in chunked batch validation.
- **Stage 5 — OSS Production Release**:
  - Migrated Maven coordinates to `io.github.natswarchuan:spring-nwvmc:0.0.3`.
  - Added CycloneDX SBOM generation (`cyclonedx-maven-plugin`), `.github/workflows/ci-matrix.yml` (Spring Boot `3.2.5`, `3.3.5`, `3.4.0`), and JMH throughput microbenchmarks (`DynamicProxyThroughputBenchmarkTest`).
  - Synchronized all 20 `/system/studio` language bundles (`messages*.properties`) and upgraded `docs/` portal to all 20 languages including RTL (`ar`, `fa`, `ur`).

## [0.0.2] - 2026-11-08

### Added
- Initial pure-Java runtime proxy framework, OData filtering, keyset pagination, GraphQL engine, multi-cloud storage (`LOCAL` / S3 / GCS), and 20-language `/system/studio`.
