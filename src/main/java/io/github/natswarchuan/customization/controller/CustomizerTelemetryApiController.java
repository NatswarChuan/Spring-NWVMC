package io.github.natswarchuan.customization.controller;

import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.customization.constant.CustomizerGroupConstant;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

/**
 * System REST Controller providing real-time telemetry inspection into registered Spring Ecosystem Customizers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController
@Tag(name = CustomizerGroupConstant.SWAGGER_TAG_CUSTOMIZATION, description = CustomizerGroupConstant.SWAGGER_DESC_CUSTOMIZATION)
public class CustomizerTelemetryApiController {

  private final SpringEcosystemCustomizerRegistryHelper registryHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes controller for isolated unit tests without runtime properties binding.
   *
   * @param registryHelper customization registry helper
   */
  public CustomizerTelemetryApiController(
      final SpringEcosystemCustomizerRegistryHelper registryHelper) {
    this(registryHelper, null);
  }

  /**
   * Initializes controller with container-bound framework properties enforcing Secure-by-Default
   * admin telemetry RBAC gating.
   *
   * @param registryHelper customization registry helper
   * @param frameworkProperties bound framework configuration properties
   */
  public CustomizerTelemetryApiController(
      final SpringEcosystemCustomizerRegistryHelper registryHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.registryHelper = registryHelper;
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Retrieves live diagnostic summary of customizers registered across all 7 Spring Ecosystem Groups.
   *
   * @return API response wrapping the customization registry summary DTO
   */
  @AutoGet(CustomizerGroupConstant.PATH_CUSTOMIZER_SUMMARY)
  @Operation(
      summary = CustomizerGroupConstant.SWAGGER_SUMMARY_CUSTOMIZERS,
      description = CustomizerGroupConstant.SWAGGER_OP_DESC_CUSTOMIZERS)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<CustomizerRegistrySummaryDto> getCustomizersTelemetry() {
    log.info(CustomizerGroupConstant.LOG_TELEMETRY_START);
    SurfaceAccessGuardrailUtil.assertAdminOrDevModeAccess(
        this.frameworkProperties, SecurityConstant.RESOURCE_ADMIN_TELEMETRY);
    final CustomizerRegistrySummaryDto summary = registryHelper.getSummary();
    log.info(CustomizerGroupConstant.LOG_TELEMETRY_FINISH, summary.getTotalCustomizerCount());
    return ApiResponse.success(summary);
  }
}

