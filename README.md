# Spring-NWVMC (Controller-To-API Framework) — `v0.0.2`

> **Pure Java 21+ Declarative RESTful Enterprise Meta-Framework for Spring Boot**  
> **Release Tag**: `v0.0.2` ([`github.com/NatswarChuan/Spring-NWVMC`](https://github.com/NatswarChuan/Spring-NWVMC))  
> **JitPack Coordinate**: `com.github.NatswarChuan:Spring-NWVMC:v0.0.2`  
> **Framework Artifact**: `io.github.natswarchuan:controller-to-api-framework:0.0.2`  
> **Runtime Baseline**: Java 21 LTS (`maven-enforcer-plugin` & runtime guard) • Spring Boot `3.3.5` • Virtual Threads Enabled

---

## Documentation Matrix

| Track / Locale | Resource | Primary Scope |
| :--- | :--- | :--- |
| **Multilingual Guides** | [`../docs/GUIDE_EN.md`](../docs/GUIDE_EN.md) • [`../docs/GUIDE_VI.md`](../docs/GUIDE_VI.md) • [`../docs/GUIDE_JA.md`](../docs/GUIDE_JA.md) • [`../docs/GUIDE_ZH.md`](../docs/GUIDE_ZH.md) | End-to-end architecture and operational guides in 4 languages |
| **01. Getting Started** | [`../docs/topics/01_GETTING_STARTED.md`](../docs/topics/01_GETTING_STARTED.md) | Two-directory layout, JitPack coordinates, Fail-Fast diagnostics, endpoint toggles |
| **02. REST API Catalog** | [`../docs/topics/02_REST_API_CATALOG.md`](../docs/topics/02_REST_API_CATALOG.md) | All 38 synthesized entity operations, bulk CSV/JSONL, RFC 6902 Patch, Diff, sub-resources |
| **03. Query & GraphQL** | [`../docs/topics/03_QUERY_AND_DATA_ACCESS.md`](../docs/topics/03_QUERY_AND_DATA_ACCESS.md) | 13 dynamic filter operators, O(1) Keyset Cursor pagination, `/api/v1/graphql` SDL |
| **04. Enterprise Security & Cloud** | [`../docs/topics/04_ADVANCED_ENTERPRISE_FEATURES.md`](../docs/topics/04_ADVANCED_ENTERPRISE_FEATURES.md) | CloudEvents 1.0, Virtual Threads, RateLimiter, CircuitBreaker, ETag, Multi-Cloud Storage |
| **05. Spring Ecosystem SPIs** | [`../docs/topics/05_SPRING_ECOSYSTEM_SPIS.md`](../docs/topics/05_SPRING_ECOSYSTEM_SPIS.md) | 7 default-method SPI Customizer interfaces and W3C RestClient outbound integration |
| **06. Declarative Annotations** | [`../docs/topics/06_DECLARATIVE_ANNOTATIONS.md`](../docs/topics/06_DECLARATIVE_ANNOTATIONS.md) | Annotation specification matrix with Zero-Magic-String constant bindings |
| **Showcase Reference** | [`../controller-to-api-implementation/README.md`](../controller-to-api-implementation/README.md) | Standalone consumer application fetching `Spring-NWVMC:v0.0.2` from JitPack |
| **Acceptance & Audit Report** | [`../audit_and_acceptance_report.md`](../audit_and_acceptance_report.md) | Verification evidence: 613 backend tests, JMeter 2,000 reqs (`0.0%` err), Chrome E2E |

---

## Tier 1: Three-Minute Quickstart (Strict 2-Directory Convention)

Application developers write only `entity/` classes and empty `controller/` interfaces extending `AutoApiController<E>`. No procedural `Repository`, `Service`, `ServiceImpl`, `Mapper`, or `DTO` boilerplate is required for standard CRUD, search, analytics, export, or schema generation.

### 1.1 Maven Dependency (`pom.xml` via JitPack)

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.NatswarChuan</groupId>
        <artifactId>Spring-NWVMC</artifactId>
        <version>v0.0.2</version>
    </dependency>
</dependencies>
```

Direct framework module coordinate: `io.github.natswarchuan:controller-to-api-framework:0.0.2`.

### 1.2 Local Developer Studio Opt-In (`application.yml`)

Starting with `v0.0.2`, Developer Live Studio (`/system/studio`), Demo Token Issuance (`POST /api/v1/auth/token`), and missing i18n key diagnostics default to **`false` (Secure-by-Default)** and return an opaque HTTP `404 Not Found` unless explicitly enabled for local or non-production environments.

```yaml
spring:
  threads:
    virtual:
      enabled: true

app:
  framework:
    base-path-prefix: /api/v1
    default-page-size: 20
    max-page-size: 100
    security:
      jwt-secret: ${JWT_SECRET:Enterprise-Strong-HS512-Key-Must-Be-At-Least-32-Bytes-Long!}
      fail-fast-weak-jwt-secret: true
    studio:
      enabled: true                        # Default: false (locks /system/**)
      demo-token-endpoint-enabled: true    # Default: false (rotates ephemeral CSPRNG JWT key)
      show-i18n-diagnostics: true          # Default: false (displays #studioI18nDiagBar)
      hide-framework-fingerprint: true     # Default: true
```

### 1.3 Declare Entity & Empty Controller Interface

```java
// src/main/java/com/example/app/entity/Student.java
package com.example.app.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tbl_students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Student {
  @Id
  private String id;
  private String fullName;
  private Integer grade;
  private Double gpa;
}
```

```java
// src/main/java/com/example/app/controller/StudentController.java
package com.example.app.controller;

import com.example.app.entity.Student;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.controller.AutoApiController;

@AutoRestController(path = "/api/v1/students")
public interface StudentController extends AutoApiController<Student> {
  // Zero procedural implementation lines required.
}
```

### 1.4 Interactive Startup Verification

Run `mvn spring-boot:run`, then open:

- **Developer Live Studio**: `http://localhost:8080/system/studio` (interactive tester across 20 languages including RTL `ar`, localized UI persistence via `NWVMC_LANG` cookie, `#studioI18nDiagBar`, schema exporters, and preset request runner)
- **OpenAPI 3.0 Swagger UI**: `http://localhost:8080/swagger-ui/index.html` (`743` synthesized showcase paths with `BearerAuth`)
- **TypeScript Interface Export**: `GET http://localhost:8080/api/v1/students/schema/typescript`

---

## Tier 2: Pure Java Core Architecture & `v0.0.2` Adversarial Security Model

### 2.1 Zero-Spring-Import Core & Dynamic Bridging

- **503 Core Java Files, `0` `import org.springframework.*` Statements**: Every class under `controller-to-api-framework/src/main/java` avoids compile-time Spring source imports. Bean registration, MVC route binding, property binding, and security filter wiring are orchestrated dynamically at bootstrap via `PureJavaSpringBootstrapBridge`, `PureJavaBeanRegistrarBridgeHelper`, `PureJavaSecurityFilterBridge`, `SecurityFilterChainBridge`, `SpringMvcEndpointBridgeHelper`, and `BridgeConstant`.
- **O(1) Lock-Free Reflection Caching**: `ReflectionMetadataCacheUtil` pre-indexes `Class<?>`, `Method`, `Field`, `PropertyDescriptor`, and `MethodHandle` entries in `ConcurrentHashMap` caches to eliminate repeated reflection overhead on hot request paths.
- **Enterprise Domain Decoupling**: Complex workflows outside CRUD compose cleanly into dedicated `Service` interfaces backed by `@AutoService` / `@AutoComponent` `public final class` `Helper` beans with zero `private` methods and zero `static` helper methods.

```mermaid
flowchart TD
    Client["HTTP / SSE / GraphQL / WebSocket Client"] --> Guard["JavaVersionGuardHelper (Java 21+ Enforced)"]
    Guard --> Rate["RateLimitingFilter (Sliding Token Bucket)"]
    Rate --> Trace["TraceIdFilter (W3C traceparent + UUIDv7 MDC)"]
    Trace --> Jwt["JwtAuthenticationFilter (Stateless RBAC)"]
    Jwt --> Proxy["JDK Dynamic Proxy Dispatcher (AutoApiController)"]
    Proxy --> Engine["CRUD / 13 Filter Ops / Keyset O(1) / @StateMachine / @FieldSecurity"]
    Proxy --> BuiltIn["Storage (/api/v1/storage) | GraphQL (/api/v1/graphql) | Studio (/system/studio) | TimeTravel"]
```

### 2.2 `v0.0.2` Security Hardening & Startup Fail-Fast Controls

| Control Layer | Implementation Class | Production Default & Security Guarantee |
| :--- | :--- | :--- |
| **Studio & `/system/**` Exposure** | `SecurityExposurePolicyBridge`, `DevStudioController` | `app.framework.studio.enabled=false` excludes `/system/**` from public Ant matchers and returns opaque HTTP `404 Not Found`. |
| **Demo Auth Endpoint Guard** | `AuthController`, `StartupDiagnosticsUtil` | `app.framework.studio.demo-token-endpoint-enabled=false` disables `/api/v1/auth/token` with opaque HTTP `404`. |
| **Ephemeral JWT Key Rotation & Fail-Fast** | `JwtTokenProviderHelper`, `PureJavaPropertiesBinderBridge` | Rejects custom JWT secrets shorter than 32 UTF-8 bytes at boot via `InvalidConfigurationException`; rotates default secrets to 64-byte CSPRNG keys when demo auth is disabled. |
| **Constant-Time Verification** | `ConstantTimeComparisonUtil` (`MessageDigest.isEqual`) | Protects `IdempotencyManagerHelper` request hashes and `WebhookHmacSignerHelper` HMAC signatures against timing side channels. |
| **Locale & Traversal Defense** | `MessageHelper`, `DevStudioDiagnosticsUtil` | Validates language tags across 20 supported locales; rejects path traversal inputs (e.g. `?lang=../../etc/passwd`) with safe fallback to English (`en`) and bounded missing-key diagnostics (`128` max records). |
| **Entity & Paging Guardrails** | `StartupDiagnosticsUtil`, `DeveloperFriendlyDiagnosticsHelper` | Enforces `defaultPageSize <= maxPageSize` and `@Id` / default-constructor compliance before serving traffic. |
| **Container Error Normalization** | `ServletFilterExceptionHandler`, `CustomContainerErrorController` | Replaces Tomcat Whitelabel pages across HTTP `400`, `404`, `405`, `413`, `431`, `500` with uniform `ApiResponse<Void>` + UUIDv7 `traceId`. |

---

## Complete Synthesized Endpoint Matrix

Extending `AutoApiController<E>` (which inherits `AutoApiReadController<E>` and `AutoApiEnterpriseController<E>`) binds **38 `@Auto*` handler mappings** per entity resource path:

| Category | Count | HTTP Method & Relative Sub-Path | Core Capability |
| :--- | :---: | :--- | :--- |
| **Read, Query & Projection** (`AutoApiReadController`) | 15 | `GET /`, `GET /keyset`, `GET /all`, `GET /count`, `GET /exists`, `GET /aggregate`, `GET /distinct`, `GET /top`, `GET /group-by`, `GET /export/csv`, `GET /export/jsonl`, `GET /metadata`, `GET /schema/typescript`, `GET /schema/json`, `GET /{id}` | 13 dynamic filter operators (`eq`, `ne`, `like`, `gt`, `gte`, `lt`, `lte`, `in`, `notIn`, `between`, `null`, `startsWith`, `endsWith` via `field.op=val`), O(1) cursor (`afterId`), O(1) RAM CSV/NDJSON streaming, TypeScript & JSON Schema Draft-07 export |
| **Write, Batch & Atomic Mutation** (`AutoApiController`) | 11 | `POST /`, `POST /batch`, `POST /upsert`, `POST /upsert-batch`, `POST /batch-chunked`, `PATCH /{id}/increment`, `PATCH /batch-update`, `PUT /{id}`, `PATCH /{id}`, `DELETE /{id}`, `POST /{id}/restore` | Chunked O(1)-memory transactions, upsert, atomic numeric increments, soft-delete safeguards, soft-delete restoration |
| **Enterprise Workflow, AI, Patch & Sub-Resources** (`AutoApiEnterpriseController`) | 12 | `POST /{id}/transition`, `POST /{id}/clone`, `GET /events` (`@Hidden` SSE), `GET /ai/context`, `POST /ai/query`, `GET /human-policy`, `GET /health`, `POST /import/csv`, `POST /import/jsonl`, `PATCH /{id}/patch-rfc6902`, `GET /{id}/diff`, `GET /{id}/**` | Finite state machine transitions, cloned UUIDv7 records, SSE event streaming, LLM tool schemas & criteria-safe queries, RFC-4180 CSV & NDJSON bulk import, RFC 6902 JSON Patch, scalar diffing, arbitrary-depth sub-resource navigation (`enableNestedSubResources = true`) |
| **Built-In Platform Modules** | — | `POST /api/v1/storage/upload`, `GET /api/v1/storage/download/{fileId}`, `GET /api/v1/storage/metadata/{fileId}`, `DELETE /api/v1/storage/{fileId}`, `POST /api/v1/storage/presigned-url`, `GET /api/v1/storage/exists/{fileId}`, `GET/POST /api/v1/graphql*`, `GET /system/studio`, `POST /api/v1/auth/token`, `GET /api/v1/system/time-travel/{entityName}/{id}`, `GET /api/v1/system/databases/health`, `GET /api/v1/system/trace-context` | Multi-cloud storage (`LOCAL`, `AWS S3 SigV4`, `GCS`), auto-generated GraphQL SDL + GraphiQL explorer, localized Dev Studio, gated demo JWT issuer, CDC inverse time-travel (`?timestamp=...`), multi-DB & resilience telemetry |

---

## Verified Acceptance Metrics (`v0.0.2` via Public JitPack Artifact)

| Verification Gate | Command / Harness | Observed Result |
| :--- | :--- | :--- |
| **Framework Unit Suite** | `mvn clean install -f controller-to-api-framework/pom.xml` | **473 / 473 PASS** (`0 Failures, 0 Errors, 0 Skipped`) |
| **Consumer Suite (JitPack Clean `.m2`)** | `mvn clean verify -U -f controller-to-api-implementation/pom.xml` | **140 / 140 PASS** (`0 Failures, 0 Errors, 0 Skipped`, fetching `Spring-NWVMC-v0.0.2.jar` from `jitpack.io`) |
| **Total Backend Automated Tests** | Surefire + Failsafe Combined | **613 / 613 PASS (100%)** |
| **Apache JMeter High-Concurrency Benchmark** | `jmeter-maven-plugin` (`implementation_load_test.jmx` against JitPack `v0.0.2` server) | **2,000 requests**, **0 failed (`0.0%` Error Rate)**, **151.0 req/s**, Avg **91 ms** (Min **3 ms**, Max **2,107 ms**) |
| **Live Browser E2E (Chrome DevTools)** | `/system/studio` & `/swagger-ui/index.html` on live server built with JitPack `v0.0.2` | **0 JS console errors**; `#studioI18nDiagBar` active; `en`/`ja`/`vi`/`ar` (`dir="rtl"`) + `NWVMC_LANG` cookie + `?lang=../../etc/passwd` fallback verified; JWT `200`, Create `201`, Swagger `743` paths + `@Hidden` omission + `Execute` `200` verified |
