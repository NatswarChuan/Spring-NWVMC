package io.github.natswarchuan.module.devex.helper;

import jakarta.persistence.Id;
import java.util.UUID;

/**
 * Test entity purposefully missing a default constructor to verify diagnostic warnings.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class SampleMissingCtorDevExEntity {

  @Id
  private UUID id;

  /**
   * Only parameter-bearing constructor declared.
   *
   * @param id identifier
   */
  public SampleMissingCtorDevExEntity(final UUID id) {
    this.id = id;
  }

  public UUID getId() {
    return id;
  }

  public void setId(final UUID id) {
    this.id = id;
  }
}

