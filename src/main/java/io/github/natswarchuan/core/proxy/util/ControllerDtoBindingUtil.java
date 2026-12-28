package io.github.natswarchuan.core.proxy.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java stateless utility supporting Bean Validation resolution and response unwrapping for
 * {@link ControllerDtoContractUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class ControllerDtoBindingUtil {

  private ControllerDtoBindingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
   * Unwraps an {@link ApiResponse} directly or from inside a host {@code ResponseEntity} wrapper.
   *
   * @param responseObj raw controller return value
   * @return contained {@link ApiResponse}, or {@code null} when absent
   */
  public static ApiResponse<?> unwrapApiResponse(final Object responseObj) {
    if (responseObj instanceof ApiResponse<?> directResponse) {
      return directResponse;
    }
    final Object body = PureJavaBeanAccessorUtil.getPropertyValue(responseObj, CommonConstant.STR_BODY);
    if (body instanceof ApiResponse<?> wrappedResponse) {
      return wrappedResponse;
    }
    return null;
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

  /**
   * Converts raw input into {@code dtoClass} using host {@link ObjectMapper} and validates it.
   *
   * @param <D> DTO type
   * @param <T> raw request payload type
   * @param rawArg incoming request argument
   * @param context coercion context carrying target DTO class, validator, and host ObjectMapper
   * @return validated DTO instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <D, T> D convertToValidatedDtoWithContext(
      final T rawArg,
      final io.github.natswarchuan.core.proxy.dto.DtoCoercionContextDto context) {
    if (Objects.isNull(context)) {
      return null;
    }
    if (Objects.isNull(context.getTargetClass())) {
      return null;
    }
    if (Objects.isNull(rawArg)) {
      return null;
    }
    final ObjectMapper effectiveMapper =
        io.github.natswarchuan.common.util.ObjectMapperFactoryUtil.resolveOrDefault(
            context.getObjectMapper());
    final D dtoInstance = (D) effectiveMapper.convertValue(rawArg, context.getTargetClass());
    validateDtoPayload(dtoInstance, context.getValidator());
    return dtoInstance;
  }

  /**
   * Maps a validated DTO onto {@code entityClass} using host {@link ObjectMapper} when present.
   *
   * @param <E> entity type
   * @param <D> DTO type
   * @param <T> raw request payload type
   * @param rawArg raw incoming request argument
   * @param validatedDto validated DTO instance or {@code null}
   * @param context coercion context carrying target entity class and host ObjectMapper
   * @return coerced entity instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E, D, T> E finalizeEntityCoercionWithContext(
      final T rawArg,
      final D validatedDto,
      final io.github.natswarchuan.core.proxy.dto.DtoCoercionContextDto context) {
    if (Objects.isNull(rawArg)) {
      return null;
    }
    final Class<E> entityClass = (Class<E>) context.getTargetClass();
    final ObjectMapper effectiveMapper =
        io.github.natswarchuan.common.util.ObjectMapperFactoryUtil.resolveOrDefault(
            context.getObjectMapper());
    if (Objects.nonNull(validatedDto)) {
      return effectiveMapper.convertValue(validatedDto, entityClass);
    }
    if (rawArg instanceof java.util.Map<?, ?> rawMap) {
      return effectiveMapper.convertValue(rawMap, entityClass);
    }
    return io.github.natswarchuan.common.util.ControllerProxyWriteCoercionUtil.coerceToEntity(
        rawArg, entityClass);
  }
}
