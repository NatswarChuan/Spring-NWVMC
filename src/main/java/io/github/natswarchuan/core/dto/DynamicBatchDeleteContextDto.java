package io.github.natswarchuan.core.dto;

import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.hook.helper.EntityLifecycleHookRegistryHelper;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object grouping dependencies required for lifecycle-aware batch deletion without
 * exceeding method parameter limits.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Getter
@Builder
public final class DynamicBatchDeleteContextDto {

  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;
  private final EntityLifecycleHookRegistryHelper hooks;
  private final EntityEventPublisherHelper publisher;
}
