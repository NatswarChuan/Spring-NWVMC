package io.github.natswarchuan.benchmark;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.benchmark.constant.BenchmarkConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.controller.AutoApiController;
import java.util.UUID;

/**
 * Benchmark controller contract comparing {@link ServiceOverride} MethodHandle dispatch and Java
 * interface {@code default} methods via {@link ControllerProxyInvocationHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoRestController
public interface BenchmarkController extends AutoApiController<SampleAotEntity> {

  /**
   * Routes invocation through {@link ServiceOverride} cached {@link
   * java.lang.invoke.MethodHandle}.
   *
   * @param entityId entity UUID
   * @return wrapped formatted identifier
   */
  @ServiceOverride(
      targetBean = BenchmarkTargetBean.class,
      methodName = BenchmarkConstant.METHOD_FORMAT_CODE)
  ApiResponse<String> getFormattedCode(UUID entityId);

  /**
   * Executes directly via Java {@code default} interface implementation bypassing dynamic CRUD.
   *
   * @param caller caller identifier
   * @return wrapped greeting payload
   */
  default ApiResponse<String> greetDirect(final String caller) {
    return ApiResponse.success(BenchmarkConstant.DEFAULT_GREETING_PREFIX + caller);
  }
}
