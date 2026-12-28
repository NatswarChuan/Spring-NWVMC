package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.EntitySecurity;

/**
 * Top-level fixture declaring a missing {@code ownerField} for startup fail-fast tests.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@EntitySecurity(ownerField = "ghostOwner")
public class Release015BadOwnerFixture {
  private String name;
}
