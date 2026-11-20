package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.controller.AutoApiController;
import java.util.Map;
import java.util.UUID;

/**
 * Standalone controller interface fixture declaring both {@code default} interface overrides and
 * method-level {@link ServiceOverride} escape hatches.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoRestController
public interface SampleEscapeHatchController extends AutoApiController<SampleAotEntity> {

  @Override
  @ServiceOverride(targetBean = SampleOverrideServiceBean.class, methodName = "customGetById")
  ApiResponse<SampleAotEntity> getById(UUID id);

  @Override
  default ApiResponse<Long> count(final Map<String, String> queryParams) {
    return ApiResponse.success(99L);
  }

  /**
   * Direct default method returning raw string packaged automatically by Escape Hatch dispatcher.
   *
   * @param name caller name
   * @return formatted greeting
   */
  default String greetDefault(final String name) {
    return "hello-" + name;
  }

  /**
   * Method routed via explicit Spring bean name and zero arguments.
   *
   * @return ping payload wrapped in {@link ApiResponse}
   */
  @ServiceOverride(beanName = "sampleOverrideBean", methodName = "ping")
  ApiResponse<String> pingOverride();

  /**
   * Method routed to a custom bean method that throws a checked exception.
   *
   * @param id target identifier
   * @return never returns normally
   */
  @ServiceOverride(targetBean = SampleOverrideServiceBean.class, methodName = "failChecked")
  ApiResponse<SampleAotEntity> failCheckedOverride(UUID id);
}
