package io.github.natswarchuan.module.security.controller;

import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.security.service.JwtTokenService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class AuthController {

  private final JwtTokenService jwtTokenService;

  /**
   * Generates and returns a signed JWT bearer token for the specified user and role.
   *
   * @param username the target username identity
   * @param role the RBAC role name
   * @return {@link ApiResponse} containing the authentication token and claims
   */
  @AutoPost("/token")
  public ApiResponse<Map<String, String>> generateAuthToken(
      @AutoParam(name = "username", defaultValue = "admin") final String username,
      @AutoParam(name = "role", defaultValue = RoleConstant.ROLE_ADMIN) final String role) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, "generateAuthToken", username);

    final String userId = UuidUtil.generateUuidV7().toString();
    final String token = jwtTokenService.generateToken(username, userId, Set.of(role));

    final Map<String, String> tokenPayload = new HashMap<>();
    tokenPayload.put("token", token);
    tokenPayload.put("role", role);
    tokenPayload.put("username", username);
    tokenPayload.put("userId", userId);

    log.info(LogConstant.FINISH_METHOD, "generateAuthToken");
    return ApiResponse.success(tokenPayload);
  }
}
