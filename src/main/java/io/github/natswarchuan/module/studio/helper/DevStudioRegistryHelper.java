package io.github.natswarchuan.module.studio.helper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Registry helper storing registered Auto-REST controller metadata (path and entity simple name)
 * for visualization within the Developer Live Studio and runtime diagnostics.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@RequiredArgsConstructor
public final class DevStudioRegistryHelper {

  private final Map<String, String> controllerRegistry = new ConcurrentHashMap<>();

  /**
   * Registers a controller proxy mapping in the studio registry.
   *
   * @param basePath base URI path (e.g. "/api/v1/products")
   * @param entityName simple name of the entity class (e.g. "Product")
   */
  public void registerController(final String basePath, final String entityName) {
    if (Objects.isNull(basePath)) {
      return;
    }
    if (Objects.isNull(entityName)) {
      return;
    }
    controllerRegistry.put(basePath, entityName);
  }

  /**
   * Returns an unmodifiable snapshot of all registered controller proxies.
   *
   * @return map of base path to entity simple name
   */
  public Map<String, String> getRegisteredControllers() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(controllerRegistry));
  }
}

