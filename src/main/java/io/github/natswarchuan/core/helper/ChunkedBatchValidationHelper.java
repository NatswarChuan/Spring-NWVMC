package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;

/**
 * Helper executing ordered row-level batch preparation: (1) non-DB auto-generation, (2) Jakarta
 * Bean Validation, and (3) database reference &amp; unique constraint checks.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-07
 */
@AutoComponent
@RequiredArgsConstructor
public final class ChunkedBatchValidationHelper {

  private final EntityBusinessRuleEngineHelper entityBusinessRuleEngineHelper;
  private final Validator validator;
  private final DynamicJpaExecutionHelper dynamicJpaExecutionHelper;

  /** Validates and prepares one entity row in strict non-DB -> validation -> DB order. */
  public <E> Optional<BatchRowErrorDto> validateAndPrepareItem(
      final Class<E> entityClass, final E item, final int rowIndex) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(item);

    final Optional<BatchRowErrorDto> nonDbError = runNonDbPreparation(entityClass, item, rowIndex);
    if (nonDbError.isPresent()) {
      return nonDbError;
    }
    final Optional<BatchRowErrorDto> violationError = runBeanValidation(item, rowIndex);
    if (violationError.isPresent()) {
      return violationError;
    }
    return runDatabaseChecks(entityClass, item, rowIndex);
  }

  /** Phase 1: runs non-DB field generation, state init, and {@code onBeforeCreate} hook. */
  public <E> Optional<BatchRowErrorDto> runNonDbPreparation(
      final Class<E> entityClass, final E item, final int rowIndex) {
    try {
      entityBusinessRuleEngineHelper.prepareNonDbBeforeCreate(entityClass, item);
      return Optional.empty();
    } catch (final Exception ex) {
      return buildRowError(rowIndex, CommonConstant.FIELD_PAYLOAD, ex.getMessage());
    }
  }

  /** Phase 2: runs Jakarta Bean Validation before issuing any DB queries. */
  public <E> Optional<BatchRowErrorDto> runBeanValidation(final E item, final int rowIndex) {
    final Set<ConstraintViolation<E>> violations = validator.validate(item);
    if (violations.isEmpty()) {
      return Optional.empty();
    }
    final ConstraintViolation<E> first = violations.iterator().next();
    return buildRowError(rowIndex, first.getPropertyPath().toString(), first.getMessage());
  }

  /** Phase 3: resolves singular references and validates unique DB constraints. */
  public <E> Optional<BatchRowErrorDto> runDatabaseChecks(
      final Class<E> entityClass, final E item, final int rowIndex) {
    try {
      dynamicJpaExecutionHelper.resolveSingularEntityReferences(entityClass, item);
      entityBusinessRuleEngineHelper.validateDbConstraintsBeforeCreate(entityClass, item);
      return Optional.empty();
    } catch (final Exception ex) {
      return buildRowError(rowIndex, CommonConstant.FIELD_PAYLOAD, ex.getMessage());
    }
  }

  /** Builds a standardized {@link BatchRowErrorDto} wrapped in {@link Optional}. */
  public Optional<BatchRowErrorDto> buildRowError(
      final int rowIndex, final String fieldName, final String message) {
    return Optional.of(
        BatchRowErrorDto.builder()
            .rowIndex(rowIndex)
            .fieldName(fieldName)
            .errorCode(ErrorConstant.ERR_BATCH_VALIDATION)
            .errorMessage(message)
            .build());
  }
}
