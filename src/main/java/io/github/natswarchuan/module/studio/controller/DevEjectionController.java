package io.github.natswarchuan.module.studio.controller;

import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import io.github.natswarchuan.module.studio.helper.ControllerEjectionHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Development-mode REST controller providing zero-lock-in standard Spring Boot code ejection from
 * {@code @AutoRestController} entity interfaces.
 *
 * <p>Strictly acts as a coordinator delegating to {@link ControllerEjectionHelper} after enforcing
 * Secure-by-Default Studio surface gating.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@AutoRestController
@RequiredArgsConstructor
@Tag(
    name = EscapeHatchConstant.SWAGGER_TAG_STUDIO,
    description = EscapeHatchConstant.SWAGGER_TAG_DESC_STUDIO)
public class DevEjectionController {

  private final ControllerEjectionHelper ejectionHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Generates standalone Spring Boot Controller, Service, ServiceImpl, Repository, and DTO Java
   * files for the requested entity or controller interface.
   *
   * @param target entity simple name or controller name
   * @return {@link ApiResponse} wrapping generated code bundle
   */
  @AutoGet(EscapeHatchConstant.PATH_STUDIO_EJECT)
  @Operation(
      summary = EscapeHatchConstant.SWAGGER_SUMMARY_EJECT,
      description = EscapeHatchConstant.SWAGGER_DESC_EJECT)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_400_CODE,
        description = OpenApiConstant.RESPONSE_400_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_403_CODE,
        description = OpenApiConstant.RESPONSE_403_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_404_CODE,
        description = OpenApiConstant.RESPONSE_404_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<EjectedCodeBundleDto> ejectControllerCode(
      @Parameter(description = EscapeHatchConstant.PARAM_CONTROLLER_DESC)
          @AutoParam(EscapeHatchConstant.PARAM_CONTROLLER_NAME)
          final String target) {
    log.info(EscapeHatchConstant.LOG_START_EJECT, target);
    SurfaceAccessGuardrailUtil.assertStudioAndAdminAccess(this.frameworkProperties);
    final EjectedCodeBundleDto bundle = this.ejectionHelper.ejectControllerByName(target);
    log.info(
        EscapeHatchConstant.LOG_FINISH_EJECT,
        bundle.getEntityName(),
        bundle.getGeneratedFiles().size());
    return ApiResponse.success(bundle);
  }
}
