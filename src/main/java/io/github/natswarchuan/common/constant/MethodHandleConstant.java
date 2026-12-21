package io.github.natswarchuan.common.constant;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * High-performance constants and L1 concurrent caches for {@link java.lang.invoke.LambdaMetafactory}
 * and {@link java.lang.invoke.MethodHandle} dynamic dispatchers.
 *
 * <p>Eliminates magic strings, repeated primitive boxing maps, and per-call reflective metadata
 * lookups across hot-path entity accessors and framework bridges.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class MethodHandleConstant {

  private MethodHandleConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** L1 concurrent cache mapping Class#propertyName keys to compiled lambda getters. */
  public static final Map<String, Function<?, ?>> LAMBDA_GETTER_CACHE =
      new ConcurrentHashMap<>(1024);

  /** L1 concurrent cache mapping Class#propertyName keys to compiled lambda setters. */
  public static final Map<String, BiConsumer<?, ?>> LAMBDA_SETTER_CACHE =
      new ConcurrentHashMap<>(1024);

  /** L1 concurrent cache mapping default interface methods to unreflected special MethodHandles. */
  public static final Map<String, MethodHandle> DEFAULT_METHOD_HANDLE_CACHE =
      new ConcurrentHashMap<>(512);

  /** Functional interface method name for {@link Function}. */
  public static final String METHOD_APPLY = "apply";

  /** Functional interface method name for {@link BiConsumer}. */
  public static final String METHOD_ACCEPT = "accept";

  /** Standard JavaBean getter prefix. */
  public static final String PREFIX_GET = "get";

  /** Standard JavaBean boolean getter prefix. */
  public static final String PREFIX_IS = "is";

  /** Standard JavaBean setter prefix. */
  public static final String PREFIX_SET = "set";

  /** Cache key prefix differentiating constructor MethodHandles. */
  public static final String KEY_PREFIX_CONSTRUCTOR = "<init>";

  /** Cache key prefix differentiating field getter MethodHandles. */
  public static final String KEY_PREFIX_FIELD_GET = "#fieldGet";

  /** Cache key prefix differentiating field setter MethodHandles. */
  public static final String KEY_PREFIX_FIELD_SET = "#fieldSet";

  /** Cache key prefix differentiating LambdaMetafactory getter bindings. */
  public static final String KEY_PREFIX_LAMBDA_GET = "#lambdaGet";

  /** Cache key prefix differentiating LambdaMetafactory setter bindings. */
  public static final String KEY_PREFIX_LAMBDA_SET = "#lambdaSet";

  /** Cache key prefix differentiating default interface MethodHandles. */
  public static final String KEY_PREFIX_DEFAULT_METHOD = "#defaultMethod";

  /** Single-argument arity threshold for standard JavaBean setter methods. */
  public static final int SETTER_PARAM_COUNT = 1;

  /** System property set by GraalVM Native Image at build/runtime. */
  public static final String PROPERTY_NATIVE_IMAGE_CODE = "org.graalvm.nativeimage.imagecode";

  /** Debug log message emitted when skipping LambdaMetafactory inside a native image. */
  public static final String LOG_NATIVE_IMAGE_LAMBDA_SKIP =
      "Skipping LambdaMetafactory inside native image for {}; using MethodHandle fallback";

  /** Erased SAM method signature for {@link Function#apply}. */
  public static final MethodType SAM_FUNCTION_TYPE =
      MethodType.methodType(Object.class, Object.class);

  /** Erased SAM method signature for {@link BiConsumer#accept}. */
  public static final MethodType SAM_BI_CONSUMER_TYPE =
      MethodType.methodType(void.class, Object.class, Object.class);

  /** Factory invocation signature returning a {@link Function}. */
  public static final MethodType INVOKED_FUNCTION_TYPE = MethodType.methodType(Function.class);

  /** Factory invocation signature returning a {@link BiConsumer}. */
  public static final MethodType INVOKED_BI_CONSUMER_TYPE = MethodType.methodType(BiConsumer.class);

  /** Unmodifiable mapping converting Java primitive classes to wrapper classes for metafactory. */
  public static final Map<Class<?>, Class<?>> PRIMITIVE_WRAPPER_TYPES =
      Map.of(
          boolean.class, Boolean.class,
          byte.class, Byte.class,
          short.class, Short.class,
          char.class, Character.class,
          int.class, Integer.class,
          long.class, Long.class,
          float.class, Float.class,
          double.class, Double.class,
          void.class, Void.class);

  /** Debug log format when MethodHandle resolution falls back safely. */
  public static final String LOG_METHOD_HANDLE_FALLBACK =
      "MethodHandle unreflect skipped for member={}: {}";

  /** Debug log format when Constructor MethodHandle resolution fails. */
  public static final String LOG_CONSTRUCTOR_HANDLE_FAILED =
      "Constructor MethodHandle unreflect skipped for class={}: {}";

  /** Debug log format when Field MethodHandle resolution fails. */
  public static final String LOG_FIELD_HANDLE_FAILED =
      "Field MethodHandle unreflect skipped for field={}: {}";

  /** Debug log format when LambdaMetafactory binding falls back to MethodHandle invocation. */
  public static final String LOG_LAMBDA_METAFACTORY_FALLBACK =
      "LambdaMetafactory fallback triggered for key={}: {}";
}
