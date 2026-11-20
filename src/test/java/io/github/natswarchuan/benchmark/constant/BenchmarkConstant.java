package io.github.natswarchuan.benchmark.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants configuring the JMH throughput benchmark suite comparing vanilla direct dispatch
 * against Spring-NWVMC Dynamic Proxy and {@link java.lang.invoke.MethodHandle} paths.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class BenchmarkConstant {

  private BenchmarkConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Bean method name invoked during throughput benchmarks. */
  public static final String METHOD_FORMAT_CODE = "formatCode";

  /** Prefix appended by target bean when formatting an identifier. */
  public static final String CODE_PREFIX = "VANILLA-";

  /** Prefix returned by interface default method benchmark. */
  public static final String DEFAULT_GREETING_PREFIX = "DIRECT-";

  /** Caller label argument supplied to interface default method benchmark. */
  public static final String CALLER_NAME = "enterprise";

  /** Number of JMH warmup iterations for surefire execution. */
  public static final int WARMUP_ITERATIONS = 2;

  /** Number of JMH measurement iterations for surefire execution. */
  public static final int MEASUREMENT_ITERATIONS = 3;

  /** Duration in milliseconds per JMH warmup and measurement iteration. */
  public static final int ITERATION_DURATION_MILLIS = 200;

  /** Minimum non-zero measured benchmark result threshold (operations per millisecond). */
  public static final double MIN_THROUGHPUT_OPS_PER_MS = 1.0d;
}
