package io.github.natswarchuan.module.schema.util;

import io.github.natswarchuan.core.annotation.AutoRestController;

/**
 * Top-level test marker interface declaring {@code basePath} on {@link AutoRestController}.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@AutoRestController(basePath = "/api/v1/public/products")
public interface SampleBasePathControllerMarker {}
