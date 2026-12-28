package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.AutoSlug;

/**
 * Top-level fixture declaring a missing {@code @AutoSlug(sourceField = ...)} for fail-fast tests.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public class Release015BadSlugFixture {
  @AutoSlug(sourceField = "ghostTitle")
  private String slug;
}
