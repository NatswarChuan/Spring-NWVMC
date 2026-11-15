package io.github.natswarchuan.module.studio.controller;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.Map;
import lombok.RequiredArgsConstructor;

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
@RequiredArgsConstructor
public class DevStudioController {

  private final DevStudioHtmlBuilderHelper htmlBuilderHelper;
  private final DevStudioRegistryHelper registryHelper;

  /**
   * Renders the Developer Live Studio HTML interface.
   *
   * @return HTML markup string
   */
  @AutoGet(DevStudioConstant.PATH_STUDIO)
  public String renderDevStudio() {
    final Map<String, String> controllers = registryHelper.getRegisteredControllers();
    return htmlBuilderHelper.buildStudioHtml(controllers);
  }
}
