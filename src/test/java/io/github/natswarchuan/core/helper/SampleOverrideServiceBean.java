package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import java.io.IOException;
import java.util.UUID;

/**
 * Standalone custom Spring service bean fixture verifying {@code @ServiceOverride} Escape Hatch
 * dispatching in Stage 2 tests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SampleOverrideServiceBean {

  /**
   * Custom entity lookup implementation overriding auto-generated GET by ID.
   *
   * @param id entity UUID
   * @return synthesized custom {@link SampleAotEntity}
   */
  public SampleAotEntity customGetById(final UUID id) {
    final SampleAotEntity entity = new SampleAotEntity();
    entity.setId(id);
    entity.setCode("OVERRIDE-" + id);
    return entity;
  }

  /**
   * Zero-argument ping override target.
   *
   * @return diagnostic pong string
   */
  public String ping() {
    return "override-pong";
  }

  /**
   * Generic erasure compatibility method taking {@link Object} ID parameter.
   *
   * @param id identifier object
   * @return formatted label
   */
  public String getById(final Object id) {
    return "bean-erasure-" + String.valueOf(id);
  }

  /**
   * Throws a checked {@link IOException} to verify stack-trace cause preservation.
   *
   * @param id entity UUID
   * @return never returns
   * @throws IOException always thrown for testing
   */
  public SampleAotEntity failChecked(final UUID id) throws IOException {
    throw new IOException("checked-io-failure-" + id);
  }
}
