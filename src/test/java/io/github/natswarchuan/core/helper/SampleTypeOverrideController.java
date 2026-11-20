package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.controller.AutoApiController;
import java.util.UUID;

/**
 * Standalone controller interface fixture declaring class-level {@link ServiceOverride} alongside
 * explicit method opt-out ({@code bypassAutoDispatch = false}).
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@ServiceOverride
public interface SampleTypeOverrideController extends AutoApiController<SampleAotEntity> {

  @Override
  @ServiceOverride(bypassAutoDispatch = false)
  ApiResponse<SampleAotEntity> getById(UUID id);
}
