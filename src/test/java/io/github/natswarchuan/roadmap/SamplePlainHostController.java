package io.github.natswarchuan.roadmap;

import io.github.natswarchuan.core.annotation.AutoParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Top-level plain host {@link RestController} fixture verifying Spring-NWVMC argument resolvers do
 * not intercept standard non-NWVMC host controllers.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@RestController
public class SamplePlainHostController {

  /** Sample plain Spring MVC endpoint using standard Web annotations. */
  public void handlePlainHostRequest(
      @RequestBody final String body,
      @RequestParam final String q,
      @PathVariable final String id) {
    // Signature fixture only
  }

  /** Sample endpoint declaring a mandatory {@code @AutoParam} for required-attribute tests. */
  public void handleRequiredAutoParam(@AutoParam(name = "requiredCode") final String requiredCode) {
    // Signature fixture only
  }
}
