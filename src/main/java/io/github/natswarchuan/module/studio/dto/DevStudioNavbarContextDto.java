package io.github.natswarchuan.module.studio.dto;

import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable context DTO carrying localized message resolution, framework properties, and the
 * owning-environment Swagger UI visibility flag for {@code DevStudioNavbarUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class DevStudioNavbarContextDto {

  private MessageHelper messageHelper;
  private ControllerToApiProperties frameworkProperties;
  private boolean swaggerUiEnabled;
}
