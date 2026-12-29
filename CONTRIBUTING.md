# Contributing to Spring-NWVMC (`io.github.natswarchuan:spring-nwvmc`)

Thank you for contributing to **Spring-NWVMC**. Every pull request must preserve the minimal compile-time Spring-coupling guarantee in the framework core (`controller-to-api-framework`) and pass all automated checks.

## Local Development Prerequisites

- **JDK**: OpenJDK 21 (LTS) enforced by `maven-enforcer-plugin`
- **Maven**: 3.9+
- **Node.js**: 20+ (required when updating `docs/` or `controller-to-api-ui/`)
- **Docker (optional locally, enabled on CI)**: PostgreSQL 16, MySQL 8, and MariaDB Testcontainers integration tests use `@Testcontainers(disabledWithoutDocker = true)` so they execute unconditionally on GitHub Actions `ubuntu-latest` and skip cleanly on Docker-less local workstations.
- **Git submodules**: This monorepo tracks `controller-to-api-framework/` and `docs/` cleanly as standard directories or nested repositories depending on your clone source; after cloning a superproject with submodules, run `git submodule update --init --recursive` before building.

## Architectural Standards

1. **Pure Java Core Allowlist (`16` classes / `<= 31` `import org.springframework.*` statements)**: Static Spring imports inside `controller-to-api-framework/src/main/java` are strictly restricted to this exact 16-class allowlist:
   - `autoconfigure/`: `ControllerToApiAutoConfiguration`, `NwvmcBeanDefinitionRegistrar`, `NwvmcBeanFactoryAotProcessor`, `NwvmcRuntimeHintsRegistrar`, `NwvmcStartupFailureAnalyzer`
   - `common/`: `constant/AotConstant`, `util/AotRuntimeHintsUtil`, `util/AotTypeGraphHintsUtil`
   - `config/properties/`: `CacheEngineProperties`, `ControllerToApiProperties`, `FileStorageProperties`, `HumanPolicyConfigurationProperties`
   - `core/`: `controller/AutoExportImportApi`, `controller/CustomContainerErrorController`, `service/impl/DynamicEntityAnalyticsWorkflowServiceImpl`, `service/impl/DynamicEntityCrudServiceImpl`
2. **Code Structure & Style**:
   - Follow [Google Java Style](https://google.github.io/styleguide/javaguide.html).
   - Keep methods `<= 40` lines, classes `<= 300` lines, and parameters `<= 3`.
   - Use top-level Java classes only (no inner, nested, anonymous classes, `enum`, or `record` declarations).
   - Align filenames and packages strictly (`*Util` -> `util/`, `*Helper` -> `helper/`, `*Constant` -> `constant/`).
   - Place all literal strings and numbers inside `*Constant` classes.
3. **21-Bundle i18n Parity & UTF-8 Encoding**: Any addition or change to `error.*` or `studio.*` keys in `DevStudioI18nConstant` must update `messages.properties` and all 20 `messages_{lang}.properties` files in `controller-to-api-framework/src/main/resources/i18n/`, verified by `I18nBundleIntegrityTest`. Always edit `messages*.properties` strictly as **UTF-8** (never ISO-8859-1 or `native2ascii`), and avoid bare ASCII single quotes (`'`) inside `MessageFormat` strings — use typographic quotes such as `\u2018`/`\u2019` or escaped `''`.

## Verification Commands

```bash
# 1. Build framework, run full unit & integration suite, strict Javadoc check & install
mvn -f controller-to-api-framework/pom.xml clean install

# 2. Verify Spring Boot 3.4+/3.5+ compatibility (with matching springdoc)
mvn -f controller-to-api-framework/pom.xml clean verify "-Dspring-boot.version=3.4.13" "-Dspringdoc.version=2.8.9" "-Dswagger.version=2.2.30"
mvn -f controller-to-api-framework/pom.xml clean verify "-Dspring-boot.version=3.5.16" "-Dspringdoc.version=2.8.9" "-Dswagger.version=2.2.30"

# 3. Verify CycloneDX 1.6 SBOM and 3-JAR packaging
mvn -f controller-to-api-framework/pom.xml -Ppublish clean package -DskipTests -Dgpg.skip=true

# 4. Verify reference consumer integration tests & AOT
mvn -f controller-to-api-implementation/pom.xml clean verify
JWT_SECRET="ci-aot-verification-secret-at-least-32-bytes-long!" mvn -f controller-to-api-implementation/pom.xml spring-boot:process-aot

# 5. Run Apache JMeter load test (0.0% error rate required against running dev app)
mvn -f controller-to-api-implementation/pom.xml -Pjmeter "jmeter:configure@configuration" "jmeter:jmeter@jmeter-tests" "jmeter:results@jmeter-check-results"

# 6. Build documentation portal & companion UI
npm --prefix docs run build
npm --prefix controller-to-api-ui run lint && npm --prefix controller-to-api-ui test && npm --prefix controller-to-api-ui run build
```
