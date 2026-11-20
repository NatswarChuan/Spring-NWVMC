package io.github.natswarchuan.module.studio.controller;

import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.Map;

/**
 * Controller serving the zero-dependency Developer Live Studio dashboard at {@code /system/studio}.
 *
 * <p>Provides middle school learners, students, and enterprise architects with an immediate
 * interactive cockpit to view active controller endpoints, export TypeScript definitions, and run live queries.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Hidden
@AutoComponent
@AutoRestController
public class DevStudioController {

  private final DevStudioHtmlBuilderHelper htmlBuilderHelper;
  private final DevStudioRegistryHelper registryHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes controller for isolated unit tests without runtime properties binding.
   *
   * @param htmlBuilderHelper Studio HTML builder helper
   * @param registryHelper Studio endpoint registry helper
   */
  public DevStudioController(
      final DevStudioHtmlBuilderHelper htmlBuilderHelper,
      final DevStudioRegistryHelper registryHelper) {
    this(htmlBuilderHelper, registryHelper, null);
  }

  /**
   * Initializes controller with container-bound framework properties enforcing Secure-by-Default
   * Studio surface gating.
   *
   * @param htmlBuilderHelper Studio HTML builder helper
   * @param registryHelper Studio endpoint registry helper
   * @param frameworkProperties bound framework configuration properties
   */
  public DevStudioController(
      final DevStudioHtmlBuilderHelper htmlBuilderHelper,
      final DevStudioRegistryHelper registryHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.htmlBuilderHelper = htmlBuilderHelper;
    this.registryHelper = registryHelper;
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Renders the Developer Live Studio HTML interface when enabled in configuration.
   *
   * @return HTML markup string
   */
  @AutoGet(DevStudioConstant.PATH_STUDIO)
  public String renderDevStudio() {
    SurfaceAccessGuardrailUtil.assertStudioAndAdminAccess(this.frameworkProperties);
    final Map<String, String> controllers = registryHelper.getRegisteredControllers();
    return htmlBuilderHelper.buildStudioHtml(controllers);
  }
}
