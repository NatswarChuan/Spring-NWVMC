package io.github.natswarchuan.roadmap;

import io.github.natswarchuan.roadmap.constant.RoadmapUnitTestConstant;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Top-level fixture declaring standard Spring WebMVC parameter annotations for resolver tests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public class SampleStandardSpringMvcParams {

  /**
   * Sample handler method decorated with standard Spring MVC parameter annotations.
   *
   * @param body JSON payload
   * @param q query filter parameter
   * @param id path identifier
   */
  public void handleStandardParams(
      @RequestBody final String body,
      @RequestParam final String q,
      @PathVariable final String id) {
    // Signature fixture only
  }

  /**
   * Sample handler method declaring explicit custom names via standard Spring annotations.
   *
   * @param q custom-named request parameter
   * @param id custom-named path variable
   */
  public void handleNamedStandardParams(
      @RequestParam(RoadmapUnitTestConstant.PARAM_CUSTOM_Q) final String q,
      @PathVariable(RoadmapUnitTestConstant.VAR_CUSTOM_ID) final String id) {
    // Signature fixture only
  }
}
