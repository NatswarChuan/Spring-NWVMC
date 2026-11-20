package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.controller.AutoApiController;

/**
 * Standalone top-level {@link AutoRestController} interface fixture for {@link
 * NwvmcRuntimeHintsRegistrarTest}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoRestController(basePath = "/api/v1/sample-aot-items")
public interface SampleAotController extends AutoApiController<SampleAotEntity> {}
