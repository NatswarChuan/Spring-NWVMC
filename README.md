# `spring-nwvmc` (`0.0.3`)

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5%20%7C%203.3.5%20%7C%203.4.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-Apache--2.0-lightgrey.svg)](../LICENSE)

Core starter artifact **`io.github.natswarchuan:spring-nwvmc:0.0.3`** (`591` main `.java` files, `251` test `.java` files, `569` verified Surefire tests, `60` annotations) turning empty `@AutoRestController` interfaces extending `AutoApiController<E>` into standardized Spring MVC, GraphQL, streaming, AI schema, and security endpoints via JDK Dynamic Proxies and `MethodHandle` dispatch.

---

## Maven & Gradle Coordinates

```xml
<dependency>
  <groupId>io.github.natswarchuan</groupId>
  <artifactId>spring-nwvmc</artifactId>
  <version>0.0.3</version>
</dependency>
```

```kotlin
dependencies {
  implementation("io.github.natswarchuan:spring-nwvmc:0.0.3")
}
```

When resolving directly from GitHub via [JitPack](https://jitpack.io):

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
    <version>v0.0.3</version>
  </dependency>
</dependencies>
```

---

## Key Modules (`controller-to-api-framework`)

- **`core/annotation/` & `module/*/annotation/` (`60` annotations)**: `@AutoRestController`, `@ServiceOverride`, `@CustomEndpoint`, `@EntitySecurity`, `@FieldSecurity`, `@SecurityRoleEntity`, `@SecurityPermissionEntity`, `@SecurityUserRoleEntity`, `@SecurityPolicyEntity`, `@StateMachine`, `@HumanPolicy`, `@AutoCode`, `@AutoSlug`, `@UniqueField`, `@ComputedField`, `@AuditTrail`, `@DistributedLock`, `@Idempotent`, `@RateLimit`, `@EntityCircuitBreaker`, `@EntityRetry`, `@HttpCacheable`, `@PublishCloudEvent`, `@EntityWebhook`, `@TargetDataSource`, `@TargetDatabasePlatform`, `@MultiTenant`, etc.
- **`core/controller/`**: `9` composable capability interfaces (`AutoReadApi`, `AutoKeysetApi`, `AutoAnalyticsApi`, `AutoSchemaApi`, `AutoExportImportApi`, `AutoWriteApi`, `AutoBatchApi`, `AutoWorkflowApi`, `AutoAiApi`) composed into `AutoApiReadController` (`15` read contracts including bidirectional `ASC`/`DESC` `/keyset` with `size+1` probe, selective `?expand=`, non-mutating `?fields=`, `/aggregate`, `/group-by`, `/schema/zod`, `/schema/client`), `AutoWriteApi` + `AutoBatchApi` (`10` write/batch/upsert/restore contracts with `@Version` optimistic locking and `JpaAssociationReferenceUtil`), `AutoApiEnterpriseController` (`11` workflow/increment/clone/diff/AI/stream contracts, plus `@Hidden /events`), and `AutoExportImportApi` (`4` CSV/JSONL export-import contracts). Supports `@AutoRestController(readDto, createDto, updateDto)` and standard Spring MVC `@RequestBody`/`@RequestParam`/`@PathVariable`.
- **`core/helper/` & `core/util/`**: `EscapeHatchDispatchHelper`, `EntityCloneSnapshotHelper` (non-mutating projection), `JpaAssociationReferenceUtil`, `MethodHandleCacheUtil`, `LambdaAccessorUtil`, `QueryGuardrailEnforcerUtil`, `EntityFailFastValidatorUtil`, `SurfaceAccessGuardrailUtil`, `ExceptionCauseUnwrapperUtil`, `ZodAndClientGeneratorUtil`.
- **`autoconfigure/`**: `NwvmcRuntimeHintsRegistrar` registered via `META-INF/spring/aot.factories` for GraalVM Native Image compilation.
- **`module/metrics/`**: `DynamicEntityMetricsHelper` and `DynamicEntityHealthIndicatorHelper` emitting Micrometer timers, counters, and gauges (`dynamic.entity.*`, `nwvmc.*`, `framework.*`).
- **`module/studio/`**: `DevStudioController` (`/system/studio`, `20` languages + RTL for `ar`, `fa`, `ur`) and `DevEjectionController` (`GET /system/studio/eject`).

---

## Build, SBOM & Benchmark Commands

```bash
# Compile, run full unit test suite (including JMH throughput microbenchmark), and install into ~/.m2
mvn clean install -f controller-to-api-framework/pom.xml

# Verify CI compatibility against Spring Boot 3.2.5, 3.3.5, or 3.4.0
mvn clean install -f controller-to-api-framework/pom.xml "-Dspring-boot.version=3.4.0"

# Generate CycloneDX 1.6 SBOM (target/bom.json & target/bom.xml)
mvn -Ppublish org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeAggregateBom "-Dcyclonedx.skipNotDeployed=false" "-Dmaven.deploy.skip=false" -f controller-to-api-framework/pom.xml
```
