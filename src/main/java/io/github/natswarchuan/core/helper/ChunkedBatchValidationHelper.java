package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper executing granular row-level business preparation and Jakarta Bean Validation
 * for batch chunk operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@RequiredArgsConstructor
public final class ChunkedBatchValidationHelper {

  private final EntityBusinessRuleEngineHelper entityBusinessRuleEngineHelper;
  private final Validator validator;
  private final DynamicJpaExecutionHelper dynamicJpaExecutionHelper;

  /**
   * Validates and prepares a single entity payload before batch merging.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param item entity payload
   * @param rowIndex index of the row within submitted batch
   * @return {@link Optional} containing {@link BatchRowErrorDto} if invalid, or empty if valid
   */
  public <E> Optional<BatchRowErrorDto> validateAndPrepareItem(
      final Class<E> entityClass,
      final E item,
      final int rowIndex) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(item);

    try {
      dynamicJpaExecutionHelper.resolveSingularEntityReferences(entityClass, item);
      entityBusinessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, item);
    } catch (final Exception ex) {
      return Optional.of(BatchRowErrorDto.builder()
          .rowIndex(rowIndex)
          .fieldName(CommonConstant.FIELD_PAYLOAD)
          .errorCode(ErrorConstant.ERR_BATCH_VALIDATION)
          .errorMessage(ex.getMessage())
          .build());
    }

    final Set<ConstraintViolation<E>> violations = validator.validate(item);
    if (!violations.isEmpty()) {
      final ConstraintViolation<E> firstViolation = violations.iterator().next();
      return Optional.of(BatchRowErrorDto.builder()
          .rowIndex(rowIndex)
          .fieldName(firstViolation.getPropertyPath().toString())
          .errorCode(ErrorConstant.ERR_BATCH_VALIDATION)
          .errorMessage(firstViolation.getMessage())
          .build());
    }

    return Optional.empty();
  }
}
