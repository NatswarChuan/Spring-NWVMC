# `spring-nwvmc` (`0.1.7`)

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.13%20%7C%203.4.x%20%7C%203.5.x-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Maven Central](https://img.shields.io/badge/Maven%20Central-io.github.natswarchuan%3Aspring--nwvmc%3A0.1.7-blue.svg)](https://central.sonatype.com/artifact/io.github.natswarchuan/spring-nwvmc)
[![Official Docs](https://img.shields.io/badge/Docs-GitHub%20Pages-teal.svg)](https://natswarchuan.github.io/Spring-NWVMC-document/)
[![License](https://img.shields.io/badge/License-Apache--2.0-lightgrey.svg)](LICENSE)

Core starter artifact **`io.github.natswarchuan:spring-nwvmc:0.1.7`** (`spring-boot-dependencies` BOM `3.3.13`, aligned `swagger-core` `2.2.22` matching `springdoc:2.6.0`, optional `spring-boot-starter-websocket`, `spring-boot-starter-data-redis`, and `springdoc-openapi-starter-webmvc-ui`, `60` annotations, `41` contracts / `40` visible in Swagger UI, `0` `@Deprecated` hits; Apache 2.0 `META-INF/LICENSE` and `META-INF/NOTICE` bundled across all **3 JARs**: binary `.jar`, `-sources.jar`, and `-javadoc.jar`) turning empty `@AutoRestController` interfaces extending `AutoApiController<E>` into standardized Spring MVC, GraphQL (read-only by default, opt-in mutations), `StreamingResponseBody` CSV/JSONL, TanStack Query v5 codegen (`/schema/tanstack`), Redis multi-pod cluster SPI pack, pure-Java GCS JSON API v1, AI schema, and security endpoints via JDK Dynamic Proxies and `MethodHandle` dispatch.

> **Official Documentation & AI-Agent Kit:** [https://natswarchuan.github.io/Spring-NWVMC-document/](https://natswarchuan.github.io/Spring-NWVMC-document/) ([`llms.txt`](https://natswarchuan.github.io/Spring-NWVMC-document/llms.txt) · [`ai-agent-kit/`](https://github.com/NatswarChuan/Spring-NWVMC-document/tree/main/ai-agent-kit))  
> **Governance:** [CHANGELOG.md](CHANGELOG.md) · [MIGRATION.md](MIGRATION.md) · [SECURITY.md](SECURITY.md) · [CONTRIBUTING.md](CONTRIBUTING.md) · [LICENSE](LICENSE)

---

## Maven Central, `-parameters` & Gradle Coordinates

```xml
<dependency>
  <groupId>io.github.natswarchuan</groupId>
  <artifactId>spring-nwvmc</artifactId>
  <version>0.1.7</version>
</dependency>
```

Enable `<parameters>true</parameters>` (required for SpEL keys and Spring MVC parameter binding):

```xml
<build>
  <plugins>
    <plugin>
      <groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-compiler-plugin</artifactId>
      <configuration>
        <parameters>true</parameters>
      </configuration>
    </plugin>
  </plugins>
</build>
```

```kotlin
dependencies {
  implementation("io.github.natswarchuan:spring-nwvmc:0.1.7")
}
```

Optional Swagger UI (matched to your Spring Boot 3.x minor version, e.g., `2.6.0` on Boot `3.3.x` or `2.8.9` on Boot `3.4+`/`3.5+`):

```xml
<dependency>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
  <version>2.6.0</version> <!-- Use 2.8.9 on Spring Boot 3.4+/3.5+ -->
</dependency>
```

Optional GitHub mirror via [JitPack](https://jitpack.io):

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
    <version>v0.1.7</version>
  </dependency>
</dependencies>
```

---

## Key Modules (`controller-to-api-framework`)

- **`core/annotation/` & `module/*/annotation/` (`60` annotations)**: `@AutoRestController`, `@ServiceOverride`, `@CustomEndpoint`, `@EntitySecurity`, `@FieldSecurity`, `@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity`, `@StateMachine`, `@HumanPolicy`, `@AutoCode`, `@AutoSlug`, `@UniqueField`, `@ComputedField`, `@AuditTrail`, `@DistributedLock`, `@Idempotent`, `@RateLimit`, `@EntityCircuitBreaker`, `@EntityRetry`, `@HttpCacheable`, `@PublishCloudEvent`, `@EntityWebhook`, `@TargetDataSource`, `@TargetDatabasePlatform`, `@MultiTenant`, etc.
- **`core/controller/`**: `9` composable capability interfaces (`AutoReadApi`, `AutoKeysetApi`, `AutoAnalyticsApi`, `AutoSchemaApi`, `AutoExportImportApi`, `AutoWriteApi`, `AutoBatchApi`, `AutoWorkflowApi`, `AutoAiApi`) composed into `AutoApiReadController` (`16` read contracts including bidirectional `ASC`/`DESC` `/keyset` with `size+1` probe, selective `?expand=`, non-mutating `?fields=`, `/aggregate`, `/group-by`, `/schema/zod`, `/schema/client`, `/schema/tanstack`), `AutoWriteApi` + `AutoBatchApi` (`10` write/batch/upsert/restore contracts with `@Version` optimistic locking and `JpaAssociationReferenceUtil`), `AutoApiEnterpriseController` (`11` workflow/increment/clone/diff/AI/stream contracts, plus `@Hidden /events`), and `AutoExportImportApi` (`4` `StreamingResponseBody` CSV/JSONL export-import contracts). Supports `@AutoRestController(readDto, createDto, updateDto)` and standard Spring MVC `@RequestBody`/`@RequestParam`/`@PathVariable`.
- **`core/helper/` & `core/util/`**: `EscapeHatchDispatchHelper`, `EntityCloneSnapshotHelper` (non-mutating projection), `JpaAssociationReferenceUtil`, `MethodHandleCacheUtil`, `LambdaAccessorUtil`, `QueryGuardrailEnforcerUtil`, `EntityFailFastValidatorUtil`, `SurfaceAccessGuardrailUtil`, `ExceptionCauseUnwrapperUtil`, `ZodAndClientGeneratorUtil`.
- **`autoconfigure/` (`5` classes)**: `ControllerToApiAutoConfiguration`, `NwvmcBeanDefinitionRegistrar`, `NwvmcBeanFactoryAotProcessor`, `NwvmcRuntimeHintsRegistrar` (`META-INF/spring/aot.factories`), and `NwvmcStartupFailureAnalyzer`.
- **`module/metrics/`**: `DynamicEntityMetricsHelper` and `DynamicEntityHealthIndicatorHelper` emitting Micrometer timers, counters, and gauges (`dynamic.entity.*`, `nwvmc.*`, `framework.*`).
- **`module/studio/`**: `DevStudioController` (`/system/studio`, `20` languages + RTL for `ar`, `fa`, `ur`, WCAG AA dark/light contrast, anti-fingerprinting enabled by default) and `DevEjectionController` (`GET /system/studio/eject`).

---

## Build, SBOM & Benchmark Commands

```bash
# Compile, run full unit test suite, strict delombok Javadoc check & install into ~/.m2
mvn clean install

# Verify compatibility against Spring Boot 3.4.5 or 3.5.0 (with springdoc 2.8.9)
mvn clean verify "-Dspring-boot.version=3.4.5" "-Dspringdoc.version=2.8.9"

# Build CycloneDX 1.6 SBOM (target/bom.json) and verify all 3 JARs
mvn -Ppublish clean package -DskipTests -Dgpg.skip=true
```
