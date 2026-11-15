package io.github.natswarchuan.module.security.controller;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.StartupDiagnosticsUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.security.service.JwtTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Authentication controller issuing stateless JWT bearer tokens
 * for client applications, automated test suites, and Playwright verification.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/auth")
@Tag(name = OpenApiConstant.TAG_AUTH, description = OpenApiConstant.TAG_AUTH_DESC)
public class AuthController {

  private final JwtTokenService jwtTokenService;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes controller for isolated unit tests without runtime properties binding.
   *
   * @param jwtTokenService JWT token issuance service
   */
  public AuthController(final JwtTokenService jwtTokenService) {
    this(jwtTokenService, null);
  }

  /**
   * Initializes controller with container-bound framework properties enforcing Secure-by-Default
   * demo token endpoint gating.
   *
   * @param jwtTokenService JWT token issuance service
   * @param frameworkProperties bound framework configuration properties
   */
  public AuthController(
      final JwtTokenService jwtTokenService,
      final ControllerToApiProperties frameworkProperties) {
    this.jwtTokenService = jwtTokenService;
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Generates and returns a signed JWT bearer token for the specified user and role.
   *
   * @param username the target username identity
   * @param role the RBAC role name
   * @return {@link ApiResponse} containing the authentication token and claims
   */
  @AutoPost("/token")
  @Operation(
      summary = OpenApiConstant.OP_AUTH_TOKEN_SUMMARY,
      description = OpenApiConstant.OP_AUTH_TOKEN_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_400_CODE,
        description = OpenApiConstant.RESPONSE_400_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<Map<String, String>> generateAuthToken(
      @Parameter(description = OpenApiConstant.PARAM_AUTH_USERNAME_DESC)
          @AutoParam(name = "username", defaultValue = "admin")
          final String username,
      @Parameter(description = OpenApiConstant.PARAM_AUTH_ROLE_DESC)
          @AutoParam(name = "role", defaultValue = RoleConstant.ROLE_ADMIN)
          final String role) {
    StartupDiagnosticsUtil.assertDemoTokenEndpointEnabled(this.frameworkProperties);
    log.info(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_GENERATE_AUTH_TOKEN, username);

    final String userId = UuidUtil.generateUuidV7().toString();
    final String token = jwtTokenService.generateToken(username, userId, Set.of(role));

    final Map<String, String> tokenPayload = new HashMap<>();
    tokenPayload.put(CommonConstant.STR_TOKEN, token);
    tokenPayload.put(CommonConstant.STR_ROLE, role);
    tokenPayload.put(CommonConstant.STR_USERNAME, username);
    tokenPayload.put(CommonConstant.STR_USER_ID, userId);

    log.info(LogConstant.FINISH_METHOD, CommonConstant.STR_GENERATE_AUTH_TOKEN);
    return ApiResponse.success(tokenPayload);
  }
}
