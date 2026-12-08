package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.core.annotation.AutoRestController;

/**
 * Top-level test fixture declaring {@link AutoRestController#path()} without {@code basePath()}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@AutoRestController(path = "/api/v2/custom-path")
public interface PathOnlyController {}
