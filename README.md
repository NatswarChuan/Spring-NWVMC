# Spring-NWVMC: Next-Wave Virtual Multi-Controller Framework
> **A Declarative Java 21 Enterprise Framework for Spring Boot 3.3.x**  
> **Official Repository**: [https://github.com/NatswarChuan/Spring-NWVMC](https://github.com/NatswarChuan/Spring-NWVMC)  
> **Author**: NatswarChuan (`@author NatswarChuan`)  
> **Framework Version**: `0.0.1 (Pre-Release / Beta - Java 21 LTS & Spring Boot 3.3.5)`  
> **Maven Dependency**: `io.github.natswarchuan:controller-to-api-framework:0.0.1`

[![Java 21](https://img.shields.io/badge/Java-21%2B%20Enforced-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Pure Java Core](https://img.shields.io/badge/Pure%20Java%20Core-Zero%20Spring%20Import-emerald.svg)](docs/index.html)
[![Virtual Threads](https://img.shields.io/badge/Virtual%20Threads-Enabled-blue.svg)](https://openjdk.org/jeps/444)
[![Tests](https://img.shields.io/badge/Tests-548%2F548%20PASS-brightgreen.svg)](target/jmeter/reports/implementation_load_test/index.html)
[![JMeter Load Test](https://img.shields.io/badge/JMeter%20Error%20Rate-0.0%25-success.svg)](target/jmeter/reports/implementation_load_test/index.html)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

---

## 🎯 Trọng Tâm Cốt Lõi (10-Second Executive Focus Summary)

| Hạng Mục Trọng Tâm | Giải Pháp Cốt Lõi Của Spring-NWVMC | Cú Pháp / API Đại Diện | Giá Trị Thực Tế |
| :--- | :--- | :--- | :--- |
| **1. Tự Sinh 37 REST APIs** | Chỉ cần khai báo **1 Entity + 1 Empty Interface** (Quy tắc 2 thư mục `entity/` và `controller/`) | `@AutoRestController(entity = Product.class)`<br>`extends AutoApiController<Product>` | Giảm **90% boilerplate code**, tự sinh 28 Entity APIs + 9 System APIs |
| **2. Lõi 100% Pure Java (Zero Spring Import)** | Tách rời hoàn toàn khỏi phiên bản Spring (`0` `import org.springframework.*` trong mã nguồn framework) | `@AutoComponent`, `@AutoService`, `@AutoBean`, `PureJavaSpringBootstrapBridge` | Nâng cấp Spring Boot 3.x / 4.x **mà không bao giờ gãy ABI/API** |
| **3. Lưu Trữ Tệp Đa Đám Mây** | Tự động cấu hình lưu trữ file **Local Disk / AWS S3 / Google Cloud Storage (GCS)** chỉ qua `application.yml` | `app.framework.storage.provider: LOCAL \| S3 \| GCS`<br>`POST /api/v1/storage/upload` | Tải lên, tải xuống, sinh **Presigned URL**, kiểm tra MIME/path-traversal tự động |
| **4. Bảo Mật, Phân Quyền & Chịu Tải** | RBAC NIST Level 2, che mờ PII động, State Machine, Distributed Lock, Idempotency & Java 21 Virtual Threads | `@EntitySecurity`, `@FieldSecurity`, `@StateMachine`, `@DistributedLock`, `@Idempotent` | **0.0% Error Rate** dưới tải cao JMeter (**2,000 reqs**), **548/548** Unit & Integration Tests PASS |

---

## 🌍 Multilingual Guides & Interactive Documentation Portal

### 🖥️ Modern Frontend Documentation Source (`docs/src/`)
The framework includes a comprehensive, modular documentation portal built with **React 19, TypeScript 7, Vite 8, and Lucide Icons** located under `docs/`:

- **Dev Server**: `cd docs && npm run dev` (starts instant HMR portal at `http://localhost:3001`)
- **Production Build**: `cd docs && npm run build` (compiles to optimized bundle in `docs/dist/`)
- **Pre-built Static Portal**: Open [docs/dist/index.html](docs/dist/index.html) in any browser
- **Legacy Monolithic HTML**: Preserved at [docs/index_legacy.html](docs/index_legacy.html)

### 📚 Official Language Guides
| Language | Guide Document | Focus & Highlights |
| :--- | :--- | :--- |
| 🇬🇧 **English** | [docs/GUIDE_EN.md](docs/GUIDE_EN.md) | Full Architectural Reference, 2-Directory Tutorial, Benchmarks |
| 🇻🇳 **Tiếng Việt** | [docs/GUIDE_VI.md](docs/GUIDE_VI.md) | Hướng Dẫn Kỹ Thuật Toàn Diện, Xử Lý Abnormal, Triệt Tiêu Code Thừa |
| 🇯🇵 **日本語** | [docs/GUIDE_JA.md](docs/GUIDE_JA.md) | エンタープライズ開発ガイド, 仮想スレッド対応, デッドロックフリー送金 |
| 🇨🇳 **中文** | [docs/GUIDE_ZH.md](docs/GUIDE_ZH.md) | 企业级开发者指南, 极简双目录开发, 高并发秒杀与分块批处理 |

---

## ⚡ What is Spring-NWVMC?

**Spring-NWVMC** is a next-generation enterprise application framework that eliminates **90% of boilerplate backend code** in Spring Boot applications.

### 🌟 Dual-Pillar Philosophy: From Middle Schoolers to Multinational Enterprises
The framework is engineered around a core, non-negotiable vision:
- **Tier 1 (Zero-Friction for Beginners & Middle School Students)**: Requires zero boilerplate, zero controller implementation, and zero complex configuration. In under 3 minutes, declaring 1 JPA Entity and 1 empty Interface delivers **37 fully-featured RESTful APIs** (including dynamic TypeScript interfaces, JSON Schema Draft-07, live Entity Health Inspection, RFC 6902 JSON Patch, streaming CSV/JSONL exports, declarative Entity Diff comparison, and arbitrary-depth Nested Sub-Resource Navigation with complete dynamic filtering), Developer Live Studio (`/system/studio`), and interactive Swagger UI. If a student forgets an `@Id` or a default constructor, the **Developer-Friendly Diagnostics Helper** prints a warm, human-readable ASCII guidance banner showing exactly how to fix it instead of intimidating them with stack traces.
- **Tier 2 (Battle-Hardened for Mission-Critical Multinational Enterprises)**: Complies 100% with strict enterprise standards — **100% Pure Java Zero-Spring-Import Architecture** (`0` `import org.springframework.*` and `0` inline `org.springframework.*` in framework source code, bridging dynamically at runtime via `PureJavaSpringBootstrapBridge` and `BridgeConstant`), strict Java 21+ enforcement (`JavaVersionGuardHelper`), zero hard-code, zero private methods, zero abstract classes, zero null comparisons (`Objects.isNull`/`nonNull`), Java 21 Virtual Threads, sub-microsecond token bucket rate limiting, Resilience4j Circuit Breaker, RFC 7232 SHA-256 ETag HTTP caching, CNCF CloudEvents 1.0 standard envelope emission, W3C traceparent propagation, Keyset cursor pagination O(1) for Big Data, and **7 SPI Customizer Groups** deeply integrating into every layer of the host ecosystem.

At startup, Spring-NWVMC uses **Java Dynamic Proxies** to automatically synthesize **37 production-grade RESTful endpoints** per controller with granular endpoint enable/disable switches (`excludeEndpoints`, `includeEndpoints`).

```mermaid
flowchart TD
    Client["Client / Agent / Front-end"] -->|HTTP / SSE / Bearer JWT| RateLimiter["RateLimitingFilter\n(Resilience4j / Token Bucket)"]
    RateLimiter --> TraceFilter["TraceIdFilter\n(MDC traceId UUIDv7)"]
    TraceFilter --> JwtFilter["JwtAuthenticationFilter\n(Spring Security 6 Stateless)"]
    
    JwtFilter --> Dispatcher["Spring MVC DispatcherServlet"]
    Dispatcher --> Proxy["Java Dynamic Proxy Controller\n(AutoApiController Dispatcher)"]
    
    subgraph SpringNWVMC["Spring-NWVMC Declarative Engine (Java 21 Virtual Threads)"]
        direction TB
        AOP["1. Declarative AOP & Cross-Cutting\n@AuditTrail, @Idempotent, @TrackExecutionTime"]
        SEC["2. Declarative Security & Masking\n@EntitySecurity (RBAC), @FieldSecurity (Data Masking)"]
        SM["3. Finite State Machine\n@StateMachine with Safeguards & Transitions"]
        AI["4. Declarative AI Assistant\nNatural Language Queries & Tool Schemas"]
        SSE["5. Real-Time Streaming\nGET /stream via Managed SseEmitter"]
        CACHE["6. Caffeine L1 Caching\nAutomatic Read Optimization & Eviction"]
        BATCH["7. Chunked Batch Processing O(1) RAM\nPOST /batch-chunked with Row Diagnostics"]
        KEYSET["8. Keyset Cursor Pagination O(1)\nGET /keyset for Big Data"]
        CUSTOM["9. Custom Endpoints Engine\n@CustomEndpoint with Delegate Beans"]
        GQL["10. Dynamic GraphQL Engine\nPOST /graphql & Auto-Generated SDL Schema"]
        MULTIDB["11. Multi-Database Platform Router\nPrimary/Replica/Tenant Routing & @TargetDatabasePlatform"]
        WS["12. Real-Time WebSocket STOMP Engine\n/ws-connect & /topic/{entity}/{event}"]
        LOCK["13. Declarative Distributed Lock\n@DistributedLock with SpEL Keys"]
        PII["14. Universal PII Data Masking\nPiiDataMaskingUtil (Email/Phone/Card/ID)"]
        WH["15. Declarative Outbound Webhooks\n@EntityWebhook with HMAC-SHA256 Signatures"]
        TT["16. Audit Trail Time-Travel Engine\nGET /time-travel & CDC Historical Reconstruction"]
        IDEM["17. Distributed Idempotency Subsystem\n@Idempotent with SHA-256 Fingerprinting"]
        TRACE["18. W3C TraceContext Distributed Tracing\ntraceparent & OpenTelemetry Propagation"]
        ETAG["19. RFC 7232 HTTP Caching & SHA-256 ETag\n@HttpCacheable (HTTP 304 0-byte payload)"]
        OUTBOUND["20. Outbound Third-Party Subsystem\nThirdPartyRestClientHelper with W3C propagation"]
        SPI["21. 7 Spring Ecosystem Customizer Groups\nSpringCore -> ArchitectureExtension SPIs"]
        DEVEX["22. Zero-Friction Startup Diagnostics\nDeveloperFriendlyDiagnosticsHelper (ASCII Banner)"]
    end
    
    Proxy --> SpringNWVMC
    SpringNWVMC --> Service["DynamicEntityCrudServiceImpl"]
    Service --> Auditing["JPA Auditing\n(SecurityContextAuditorAware -> JWT Username)"]
    Auditing --> Database["Relational Database\n(PostgreSQL / MySQL / H2)"]
```

---

## 🚀 Quickstart in 60 Seconds

### 1. Add Maven Dependency

```xml
<properties>
    <java.version>21</java.version>
    <maven.compiler.release>21</maven.compiler.release>
</properties>

<dependencies>
    <dependency>
        <groupId>io.github.natswarchuan</groupId>
        <artifactId>controller-to-api-framework</artifactId>
        <version>0.0.1</version>
    </dependency>
</dependencies>
```

### 2. Enable Virtual Threads (`application.yml`)

```yaml
server:
  port: 8080

spring:
  threads:
    virtual:
      enabled: true   # Java 21 Virtual Threads
```

### 3. Step 1: Create JPA Entity (`entity/Product.java`)

```java
@Entity
@Table(name = "tbl_products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@SuperBuilder(toBuilder = true)
@EntitySecurity(
    readRoles = {"ROLE_USER", "ROLE_ADMIN"},
    writeRoles = {"ROLE_ADMIN"}
)
@StateMachine(stateField = "status", initialState = "DRAFT")
public class Product extends BaseAuditEntity {

  @UniqueField
  @AutoCode(prefix = "PRD-")
  @Column(name = "code", nullable = false, length = 32)
  private String code;

  @NotBlank
  @Column(name = "name", nullable = false)
  private String name;

  @NotNull
  @Column(name = "price", precision = 12, scale = 2)
  private BigDecimal price;

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"}, maskPattern = "PROTECTED_DATA")
  @Column(name = "cost_price")
  private BigDecimal costPrice;

  @Column(name = "status")
  private String status;
}
```

### 4. Step 2: Declare Interface Controller (`controller/ProductController.java`)

```java
@AutoRestController(entity = Product.class, path = "/api/v1/products")
public interface ProductController extends AutoApiController<Product> {
  // ZERO procedural lines of code needed!
}
```

That is all! You now have a complete, production-grade REST API running at `/api/v1/products`.

---

## 💾 Declarative Multi-Provider File Storage Subsystem

The framework provides an enterprise-ready, pluggable File Storage Subsystem supporting **Local Disk**, **AWS S3** (and S3-compatible like MinIO/Wasabi/Ceph), and **Google Cloud Storage (GCS)** in 100% pure Java without heavy vendor SDK locks:

### 1. Declarative Configuration (`application.yml`)
```yaml
app:
  framework:
    storage:
      enabled: true
      provider: LOCAL # LOCAL, S3, or GCS
      max-file-size: 52428800 # 50 MB
      allowed-extensions: ["pdf", "png", "jpg", "csv", "xlsx"]
      local:
        base-dir: uploads
        create-dir-if-missing: true
        url-prefix: /api/v1/storage/download/
      s3:
        bucket-name: my-enterprise-bucket
        region: us-east-1
        access-key: ${AWS_ACCESS_KEY_ID}
        secret-key: ${AWS_SECRET_ACCESS_KEY}
        endpoint: https://s3.amazonaws.com # or MinIO http://minio.internal:9000
        path-style-access: true
      gcs:
        bucket-name: my-gcs-bucket
        project-id: my-gcp-project
```

### 2. Built-in Endpoints & Service API
- `POST /api/v1/storage/upload`: Multipart file upload returning `FileUploadResultDto` with UUIDv7 identifier, direct download URL, and SHA-256 checksum.
- `GET /api/v1/storage/download/{fileId}`: Binary streaming download with RFC 7232 ETag and Content-Disposition headers.
- `GET /api/v1/storage/metadata/{fileId}`: File metadata inspection without loading binary payload into memory.
- `POST /api/v1/storage/presigned-url`: Generates authentic AWS SigV4 or GCS temporary presigned access URLs.
- `DELETE /api/v1/storage/{fileId}`: Permanent file deletion.
- `GET /api/v1/storage/exists/{fileId}`: Instant file existence verification.

---

## 📊 High-Concurrency Benchmarks (Apache JMeter)

Under heavy parallel stress testing using the official `jmeter-maven-plugin`:
- **Total Requests**: **1,400 concurrent transactions**
- **Error Rate**: **0.0% (Zero Failures)**
- **Throughput**: **147.4 req/s**
- **Average Latency**: **96 ms** (Min: 7ms, Max: 1,147ms)
- **HTML Report**: [target/jmeter/reports/implementation_load_test/index.html](target/jmeter/reports/implementation_load_test/index.html)

---

## 🧪 Comprehensive Automated Test Metrics

- **Total Backend Automated Tests**: **523 tests** (387 in `controller-to-api-framework` + 136 in `controller-to-api-implementation`)
- **Pass Rate**: **100% (0 failures, 0 errors, 0 skipped)**
- **Pure Java Core Guarantee**: **0 `import org.springframework.*` & 0 inline `org.springframework.*`** in `controller-to-api-framework/src/main/java`
- **Test Runtime Platform**: Java 21+ Strict Enforcement (`jdk-21.0.13.21-hotspot`) & Spring Boot 3.3.5
- **Load Testing (Apache JMeter)**: **0.0% Error Rate** under 1,400+ concurrent transactions
- **UI Unit Test Suite**: **5 / 5 passed (100%)** via Vitest in `docs/`
- **Frontend Production Build**: **Clean Vite 8 & React 19 bundle** (0 build warnings/errors)

---

## 📄 License & Credits

Spring-NWVMC is open-source software licensed under the **Apache License, Version 2.0**.  
Developed with passion by **NatswarChuan** (`@author NatswarChuan`).
