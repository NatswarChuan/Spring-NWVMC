package io.github.natswarchuan.common.util;

import java.util.UUID;

/**
 * Top-level test fixture exposing overloaded methods sharing the same name and arity to verify
 * parameter-type-aware {@code @ServiceOverride} method-handle resolution.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public class SampleOverloadedOverrideService {

  /** Returns a tagged result for string lookup overloads. */
  public String find(final String code) {
    return "STR:" + code;
  }

  /** Returns a tagged result for UUID lookup overloads. */
  public String find(final UUID id) {
    return "UUID:" + id;
  }
}
