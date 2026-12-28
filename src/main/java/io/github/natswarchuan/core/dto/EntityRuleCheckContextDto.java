package io.github.natswarchuan.core.dto;

import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.common.dto.RateLimitBucketDto;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying state transition, diff, unique-field, and rate-limit bucket inputs.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class EntityRuleCheckContextDto {

  /** Reflected entity field descriptor. */
  private final Field field;

  /** Existing or source entity instance. */
  private final Object source;

  /** Target entity instance for comparison. */
  private final Object target;

  /** Destination diff accumulation list. */
  private final List<EntityFieldDiffDto> diffs;

  /** Previous state string label. */
  private final String oldState;

  /** Target state string label. */
  private final String newState;

  /** JPA execution helper for unique-field checks. */
  private final DynamicJpaExecutionHelper jpaExecutionHelper;

  /** Target entity class for unique-field checks. */
  private final Class<?> entityClass;

  /** Attribute name for unique-field checks. */
  private final String fieldName;

  /** Candidate attribute value. */
  private final String value;

  /** Existing record identifier (nullable on create). */
  private final UUID currentId;

  /** Existing rate-limit bucket state. */
  private final RateLimitBucketDto existingBucket;

  /** Current monotonic timestamp in nanoseconds. */
  private final long currentNano;

  /** Window duration in nanoseconds. */
  private final long windowNanos;

  /** Single-element array capturing incremented count under lock. */
  private final int[] observedCount;
}
