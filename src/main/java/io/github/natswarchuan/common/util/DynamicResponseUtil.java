package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java response packager adapting return values to the controller method's declared return type.
 *
 * <p>Supports returning {@link ApiResponse} directly or dynamically wrapping into host
 * {@code ResponseEntity} if the interface method explicitly declared it, with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class DynamicResponseUtil {

  private DynamicResponseUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Packages payload according to the target method's return type descriptor.
   *
   * @param method invoked method
   * @param payload payload data
   * @return packaged response instance
   */
  public static Object packageResponse(final Method method, final Object payload) {
    if (isStringReturnType(method)) {
      return extractStringPayload(payload);
    }
    if (isResponseEntityInstance(payload)) {
      return payload;
    }
    if (isStreamingResponseBodyInstance(payload)) {
      return payload;
    }

    final Object normalizedData = normalizeToApiResponse(payload);
    if (isResponseEntityReturnType(method)) {
      return wrapInResponseEntityIfPresent(normalizedData);
    }
    return normalizedData;
  }

  /** Checks whether {@code candidateType} is assignable to Spring {@code StreamingResponseBody}. */
  public static boolean isStreamingResponseBodyClass(final Class<?> candidateType) {
    if (Objects.isNull(candidateType)) {
      return false;
    }
    final Class<?> streamingType =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_STREAMING_RESPONSE_BODY);
    if (Objects.isNull(streamingType)) {
      return false;
    }
    return streamingType.isAssignableFrom(candidateType);
  }

  /** Checks whether {@code payload} implements Spring {@code StreamingResponseBody}. */
  public static boolean isStreamingResponseBodyInstance(final Object payload) {
    if (Objects.isNull(payload)) {
      return false;
    }
    final Class<?> streamingType =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_STREAMING_RESPONSE_BODY);
    if (Objects.isNull(streamingType)) {
      return false;
    }
    return streamingType.isInstance(payload);
  }

  /**
   * Checks whether an already constructed payload is a host {@code ResponseEntity} instance so
   * custom overrides are never double-wrapped inside {@link ApiResponse}.
   *
   * @param payload candidate return value
   * @return {@code true} when payload is already a {@code ResponseEntity}
   */
  public static boolean isResponseEntityInstance(final Object payload) {
    if (Objects.isNull(payload)) {
      return false;
    }
    return payload.getClass().getName().contains(CommonConstant.STR_RESPONSE_ENTITY);
  }

  /**
   * Checks if the method return type is String.
   *
   * @param method invoked method
   * @return true if return type is String
   */
  public static boolean isStringReturnType(final Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    return String.class.isAssignableFrom(method.getReturnType());
  }

  /**
   * Extracts string representation from payload or ApiResponse wrapper.
   *
   * @param payload payload object
   * @return string representation
   */
  public static String extractStringPayload(final Object payload) {
    if (payload instanceof ApiResponse<?> apiResponse) {
      return String.valueOf(apiResponse.getData());
    }
    return String.valueOf(payload);
  }

  /**
   * Normalizes raw payload into ApiResponse if not already wrapped.
   *
   * @param payload raw payload
   * @return ApiResponse instance
   */
  public static Object normalizeToApiResponse(final Object payload) {
    if (payload instanceof ApiResponse<?> apiResponse) {
      return apiResponse;
    }
    return ApiResponse.success(payload);
  }

  /**
   * Checks if the method return type is host ResponseEntity.
   *
   * @param method invoked method
   * @return true if return type simple name is ResponseEntity
   */
  public static boolean isResponseEntityReturnType(final Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    return Objects.equals(method.getReturnType().getSimpleName(), CommonConstant.STR_RESPONSE_ENTITY);
  }

  /**
   * Reflectively wraps payload into host ResponseEntity.ok(payload).
   *
   * @param body response body
   * @return ResponseEntity instance, or original body on failure
   */
  public static Object wrapInResponseEntityIfPresent(final Object body) {
    try {
      final Class<?> responseEntityClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RESPONSE_ENTITY);
      final Method okMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              responseEntityClass, CommonConstant.STR_OK, Object.class);
      if (Objects.isNull(okMethod)) {
        return body;
      }
      return okMethod.invoke(null, body);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_RESPONSE_ENTITY_OK_REFLECTION_FAILED, ex.getMessage(), ex);
      return body;
    }
  }
}
