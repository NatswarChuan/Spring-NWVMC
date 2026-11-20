package io.github.natswarchuan.core.proxy.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ControllerProxyWriteCoercionUtil;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility enforcing optional {@link AutoRestController} DTO contracts ({@code readDto},
 * {@code createDto}, and {@code updateDto}) during dynamic proxy inbound coercion and outbound
 * serialization.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Slf4j
public final class ControllerDtoContractUtil {

  private ControllerDtoContractUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Binds the active proxy controller interface onto the current dispatch thread.
   *
   * @param controllerInterface active proxy interface class
   */
  public static void bindControllerInterface(final Class<?> controllerInterface) {
    ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.set(controllerInterface);
  }

  /** Clears the thread-local controller interface binding after proxy dispatch finishes. */
  public static void clearControllerInterface() {
    ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.remove();
  }

  /**
   * Resolves the currently bound proxy controller interface for the active dispatch thread.
   *
   * @return bound controller interface or {@code null}
   */
  public static Class<?> resolveActiveControllerInterface() {
    return ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.get();
  }

  /**
   * Resolves the configured DTO class for {@code mode} on the bound controller interface.
   *
   * @param mode contract mode ({@code read}, {@code create}, or {@code update})
   * @return configured DTO class or {@code null}
   */
  public static Class<?> resolveDtoClassForMode(final String mode) {
    return resolveConfiguredDtoClass(resolveActiveControllerInterface(), mode);
  }

  /**
   * Resolves a DTO class from {@link AutoRestController}, returning {@code null} when unset.
   *
   * @param controllerInterface proxy controller interface
   * @param mode contract mode ({@code read}, {@code create}, or {@code update})
   * @return configured DTO class or {@code null}
   */
  public static Class<?> resolveConfiguredDtoClass(
      final Class<?> controllerInterface, final String mode) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    final AutoRestController annotation = controllerInterface.getAnnotation(AutoRestController.class);
    if (Objects.isNull(annotation)) {
      return null;
    }
    final Class<?> candidate = extractModeDtoClass(annotation, mode);
    if (Objects.isNull(candidate)) {
      return null;
    }
    if (Objects.equals(candidate, Void.class)) {
      return null;
    }
    return candidate;
  }

  /**
   * Extracts the matching annotation DTO attribute for the supplied mode token.
   *
   * @param annotation resolved {@link AutoRestController} metadata
   * @param mode contract mode token
   * @return raw configured attribute class or {@code null}
   */
  public static Class<?> extractModeDtoClass(
      final AutoRestController annotation, final String mode) {
    if (Objects.equals(mode, CommonConstant.DTO_MODE_READ)) {
      return annotation.readDto();
    }
    if (Objects.equals(mode, CommonConstant.DTO_MODE_CREATE)) {
      return annotation.createDto();
    }
    if (Objects.equals(mode, CommonConstant.DTO_MODE_UPDATE)) {
      return annotation.updateDto();
    }
    return null;
  }

  /**
   * Converts and validates an inbound create payload via {@code createDto} when configured.
   *
   * @param <E> entity type
   * @param <T> raw request payload type
   * @param rawArg incoming request argument
   * @param entityClass target domain entity class
   * @param validator active Jakarta validator or {@code null}
   * @return coerced domain entity
   */
  public static <E, T> E coerceCreatePayload(
      final T rawArg, final Class<E> entityClass, final Validator validator) {
    final Class<?> dtoClass = resolveDtoClassForMode(CommonConstant.DTO_MODE_CREATE);
    return finalizeEntityCoercion(rawArg, convertToValidatedDto(rawArg, dtoClass, validator), entityClass);
  }

  /**
   * Converts and validates an inbound update/patch payload via {@code updateDto} when configured.
   *
   * @param <E> entity type
   * @param <T> raw request payload type
   * @param rawArg incoming request argument
   * @param entityClass target domain entity class
   * @param validator active Jakarta validator or {@code null}
   * @return coerced domain entity
   */
  public static <E, T> E coerceUpdatePayload(
      final T rawArg, final Class<E> entityClass, final Validator validator) {
    final Class<?> dtoClass = resolveDtoClassForMode(CommonConstant.DTO_MODE_UPDATE);
    return finalizeEntityCoercion(rawArg, convertToValidatedDto(rawArg, dtoClass, validator), entityClass);
  }

  /**
   * Executes inbound DTO conversion and Bean Validation before mapping onto {@code entityClass}.
   *
   * @param <E> entity type
   * @param <D> DTO type
   * @param <T> raw request payload type
   * @param rawArg incoming request argument
   * @param entityClass target domain entity class
   * @param dtoClass explicit inbound DTO class
   * @return coerced domain entity
   */
  public static <E, D, T> E coerceInboundWithDto(
      final T rawArg, final Class<E> entityClass, final Class<D> dtoClass) {
    return finalizeEntityCoercion(rawArg, convertToValidatedDto(rawArg, dtoClass, null), entityClass);
  }

  /**
   * Converts raw input into {@code dtoClass} and enforces Jakarta Bean Validation.
   *
   * @param <D> DTO type
   * @param <T> raw request payload type
   * @param rawArg incoming request argument
   * @param dtoClass target validation DTO class
   * @param validator Jakarta validator or {@code null}
   * @return validated DTO instance or {@code null} when unconfigured
   */
  public static <D, T> D convertToValidatedDto(
      final T rawArg, final Class<D> dtoClass, final Validator validator) {
    if (Objects.isNull(dtoClass)) {
      return null;
    }
    if (Objects.isNull(rawArg)) {
      return null;
    }
    log.debug(LogConstant.START_METHOD, dtoClass.getSimpleName());
    final D dtoInstance = ObjectMapperFactoryUtil.resolveOrDefault(null).convertValue(rawArg, dtoClass);
    validateDtoPayload(dtoInstance, validator);
    log.debug(LogConstant.FINISH_METHOD, dtoClass.getSimpleName());
    return dtoInstance;
  }

  /**
   * Maps a validated DTO onto {@code entityClass}, or coerces raw input directly when unset.
   *
   * @param <E> entity type
   * @param <D> DTO type
   * @param <T> raw request payload type
   * @param rawArg raw incoming request argument
   * @param validatedDto validated DTO instance or {@code null}
   * @param entityClass target entity class
   * @return coerced entity instance or {@code null}
   */
  public static <E, D, T> E finalizeEntityCoercion(
      final T rawArg, final D validatedDto, final Class<E> entityClass) {
    if (Objects.isNull(rawArg)) {
      return null;
    }
    if (Objects.isNull(validatedDto)) {
      return ControllerProxyWriteCoercionUtil.coerceToEntity(rawArg, entityClass);
    }
    return ObjectMapperFactoryUtil.resolveOrDefault(null).convertValue(validatedDto, entityClass);
  }

  /**
   * Validates a DTO instance with injected or lazily cached default Jakarta Validator.
   *
   * @param <D> DTO type
   * @param dtoInstance DTO instance to validate
   * @param validator Jakarta validator or {@code null}
   */
  public static <D> void validateDtoPayload(final D dtoInstance, final Validator validator) {
    if (Objects.isNull(dtoInstance)) {
      return;
    }
    final Validator resolved = resolveValidator(validator);
    if (Objects.isNull(resolved)) {
      return;
    }
    final Set<ConstraintViolation<D>> violations = resolved.validate(dtoInstance);
    if (!violations.isEmpty()) {
      throw new ConstraintViolationException(violations);
    }
  }

  /**
   * Returns the explicit validator or lazily initializes the cached default validator.
   *
   * @param validator optional injected Spring validator
   * @return active Jakarta validator
   */
  public static Validator resolveValidator(final Validator validator) {
    if (Objects.nonNull(validator)) {
      return validator;
    }
    final Validator cached = ReflectionCacheConstant.FALLBACK_VALIDATOR.get();
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Validator created = Validation.buildDefaultValidatorFactory().getValidator();
    ReflectionCacheConstant.FALLBACK_VALIDATOR.compareAndSet(null, created);
    return ReflectionCacheConstant.FALLBACK_VALIDATOR.get();
  }

  /**
   * Projects outbound {@link ApiResponse} payloads onto configured {@code readDto} contracts when
   * the payload holds entity instances rather than scalar counters or framework telemetry DTOs.
   *
   * @param <R> proxy response type
   * @param responseObj invocation return value
   * @param deps proxy runtime dependencies
   */
  public static <R> void applyReadDtoIfPresent(
      final R responseObj, final ProxyInvocationDependenciesHelper deps) {
    final Class<?> controllerInterface = resolveActiveControllerInterface();
    final Class<?> readDtoClass =
        resolveConfiguredDtoClass(controllerInterface, CommonConstant.DTO_MODE_READ);
    if (Objects.isNull(readDtoClass)) {
      return;
    }
    if (!(responseObj instanceof ApiResponse<?> apiResponse)) {
      return;
    }
    if (Objects.isNull(apiResponse.getData())) {
      return;
    }
    log.debug(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.DTO_MODE_READ, readDtoClass.getSimpleName());
    ControllerReadDtoProjectionUtil.assignMappedReadPayload(
        apiResponse, readDtoClass, resolveMapper(deps));
    log.debug(LogConstant.FINISH_METHOD, CommonConstant.DTO_MODE_READ);
  }

  /**
   * Resolves Jackson mapper from proxy dependencies or ISO-8601 fallback mapper.
   *
   * @param deps proxy runtime dependencies or {@code null}
   * @return active configured {@link ObjectMapper}
   */
  public static ObjectMapper resolveMapper(final ProxyInvocationDependenciesHelper deps) {
    return ControllerReadDtoProjectionUtil.resolveMapper(deps);
  }
}
