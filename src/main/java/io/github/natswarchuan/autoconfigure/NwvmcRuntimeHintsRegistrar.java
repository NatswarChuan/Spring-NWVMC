package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.util.AotRuntimeHintsUtil;
import java.util.Objects;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Spring AOT and GraalVM Native Image {@link RuntimeHintsRegistrar} for {@code spring-nwvmc}.
 *
 * <p>Registers ahead-of-time JDK dynamic proxy hints for {@code @AutoRestController} interfaces,
 * reflection hints for discovered {@code @Entity}/DTO classes, and resource globs for all 20
 * i18n bundles, Hibernate {@code orm.xml}, and configuration metadata.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class NwvmcRuntimeHintsRegistrar implements RuntimeHintsRegistrar {

  /**
   * Registers all framework, proxy controller, entity, and resource hints into Spring AOT.
   *
   * @param hints target {@link RuntimeHints} collector
   * @param classLoader active application {@link ClassLoader}
   */
  @Override
  public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
    if (Objects.isNull(hints)) {
      return;
    }
    AotRuntimeHintsUtil.registerAllFrameworkHints(hints, classLoader);
  }
}
