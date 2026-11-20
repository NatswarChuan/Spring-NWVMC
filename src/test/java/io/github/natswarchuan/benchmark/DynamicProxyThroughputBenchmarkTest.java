package io.github.natswarchuan.benchmark;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.benchmark.constant.BenchmarkConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import java.util.Collection;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.results.RunResult;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

/**
 * JMH throughput microbenchmark comparing vanilla Spring controller bean calls against {@link
 * java.lang.invoke.MethodHandle}, Java interface {@code default} dispatch, and JDK Dynamic Proxy
 * {@code @ServiceOverride} routing.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class DynamicProxyThroughputBenchmarkTest {

  /**
   * Baseline direct Java bean call simulating vanilla Spring MVC controller dispatch.
   *
   * @param state shared trial state
   * @return wrapped API response
   */
  @Benchmark
  public ApiResponse<String> measureVanillaDirectDispatch(final DynamicProxyBenchmarkState state) {
    return state.vanillaBean.formatCode(state.sampleEntityId);
  }

  /**
   * Cached {@link java.lang.invoke.MethodHandle} invocation without dynamic proxy overhead.
   *
   * @param state shared trial state
   * @return wrapped API response
   * @throws Throwable if handle invocation fails
   */
  @Benchmark
  @SuppressWarnings("unchecked")
  public ApiResponse<String> measureCachedMethodHandleDispatch(
      final DynamicProxyBenchmarkState state) throws Throwable {
    return (ApiResponse<String>) state.cachedMethodHandle.invoke(state.vanillaBean, state.sampleEntityId);
  }

  /**
   * JDK Dynamic Proxy dispatch through {@link ControllerProxyInvocationHandler} into {@code
   * default} interface method.
   *
   * @param state shared trial state
   * @return wrapped API response
   */
  @Benchmark
  public ApiResponse<String> measureDynamicProxyDefaultDispatch(
      final DynamicProxyBenchmarkState state) {
    return state.dynamicProxy.greetDirect(BenchmarkConstant.CALLER_NAME);
  }

  /**
   * JDK Dynamic Proxy dispatch through {@link ControllerProxyInvocationHandler} and {@code
   *
   * @ServiceOverride} escape hatch.
   *
   * @param state shared trial state
   * @return wrapped API response
   */
  @Benchmark
  public ApiResponse<String> measureDynamicProxyServiceOverrideDispatch(
      final DynamicProxyBenchmarkState state) {
    return state.dynamicProxy.getFormattedCode(state.sampleEntityId);
  }

  /**
   * Executes the JMH microbenchmark suite in-process and verifies measurable throughput across all
   * dispatch paths.
   *
   * @throws Exception if JMH runner fails
   */
  @Test
  @DisplayName("JMH Microbenchmark: Vanilla Direct vs MethodHandle vs Dynamic Proxy Throughput")
  public void runDynamicProxyVsVanillaThroughputBenchmark() throws Exception {
    final Options options =
        new OptionsBuilder()
            .include(DynamicProxyThroughputBenchmarkTest.class.getSimpleName())
            .forks(0)
            .warmupIterations(BenchmarkConstant.WARMUP_ITERATIONS)
            .warmupTime(TimeValue.milliseconds(BenchmarkConstant.ITERATION_DURATION_MILLIS))
            .measurementIterations(BenchmarkConstant.MEASUREMENT_ITERATIONS)
            .measurementTime(TimeValue.milliseconds(BenchmarkConstant.ITERATION_DURATION_MILLIS))
            .build();
    final Collection<RunResult> results = new Runner(options).run();

    assertThat(results).hasSize(4);
    for (final RunResult result : results) {
      assertThat(result.getPrimaryResult().getScore())
          .isGreaterThan(BenchmarkConstant.MIN_THROUGHPUT_OPS_PER_MS);
    }
  }
}
