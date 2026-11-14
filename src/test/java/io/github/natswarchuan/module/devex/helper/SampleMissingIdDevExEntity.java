package io.github.natswarchuan.module.devex.helper;

/**
 * Test entity purposefully missing an @Id annotation to verify diagnostic warnings.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class SampleMissingIdDevExEntity {

  private String name;

  public SampleMissingIdDevExEntity() {
    // Default constructor present
  }

  public String getName() {
    return name;
  }

  public void setName(final String name) {
    this.name = name;
  }
}

