package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.core.annotation.AutoRestController;

/**
 * Top-level test fixture declaring conflicting {@code path()} and {@code basePath()} attributes.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@AutoRestController(path = "/api/v2/a", basePath = "/api/v2/b")
public interface ConflictingPathController {}
