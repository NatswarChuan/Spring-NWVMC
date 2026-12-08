# Contributing to Spring-NWVMC (`io.github.natswarchuan:spring-nwvmc`)

Thank you for contributing to **Spring-NWVMC**. Every pull request must preserve the zero-compile-time-Spring-coupling guarantee in the framework core (`controller-to-api-framework`) and pass all automated checks.

## Prerequisites

- **JDK**: OpenJDK 21 (LTS) enforced by `maven-enforcer-plugin`
- **Maven**: 3.9+

## Architectural Standards

1. **Zero Core Spring Coupling**: Classes outside `io.github.natswarchuan.autoconfigure` and `io.github.natswarchuan.config` must not introduce `import org.springframework.*` statements.
2. **Style & Structure**:
   - Follow [Google Java Style](https://google.github.io/styleguide/javaguide.html).
   - Keep methods concise, classes `<= 300` lines, and method parameters `<= 3`.
   - Use top-level Java types only (no inner, nested, or anonymous classes).
   - Align file suffixes strictly with package folders (`*Util` -> `util/`, `*Helper` -> `helper/`, `*Constant` -> `constant/`).
3. **21-Bundle i18n Parity**: Any addition or change to `error.*` or `studio.*` keys must update `messages.properties` and all 20 `messages_{lang}.properties` files in `src/main/resources/i18n/`, verified by `I18nBundleIntegrityTest`.

## Verification Commands

```bash
# Run full unit & integration suite, delombok Javadoc check, and source JAR packaging
mvn clean install

# Verify Spring Boot matrix compatibility
mvn clean verify "-Dspring-boot.version=3.4.5"

# Verify CycloneDX 1.6 SBOM generation
mvn -Ppublish clean package -DskipTests -Dgpg.skip=true
```
