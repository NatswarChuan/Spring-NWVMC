package io.github.natswarchuan.roadmap;

import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.roadmap.constant.RoadmapUnitTestConstant;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Top-level fixture declaring standard Spring WebMVC parameter annotations on an {@link
 * AutoRestController} interface for resolver tests.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-20
 */
@AutoRestController
public interface SampleStandardSpringMvcParams {

  /**
   * Sample handler method decorated with standard Spring MVC parameter annotations.
   *
   * @param body JSON payload
   * @param q query filter parameter
   * @param id path identifier
   */
  void handleStandardParams(
      @RequestBody String body,
      @RequestParam String q,
      @PathVariable String id);

  /**
   * Sample handler method declaring explicit custom names via standard Spring annotations.
   *
   * @param q custom-named request parameter
   * @param id custom-named path variable
   */
  void handleNamedStandardParams(
      @RequestParam(RoadmapUnitTestConstant.PARAM_CUSTOM_Q) String q,
      @PathVariable(RoadmapUnitTestConstant.VAR_CUSTOM_ID) String id);
}
