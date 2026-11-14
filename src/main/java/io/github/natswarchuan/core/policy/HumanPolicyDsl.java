package io.github.natswarchuan.core.policy;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Entry point for the Human-Readable Declarative Business Policy DSL.
 * Provides a fluent, natural-language API for software engineers to declare business rules.
 *
 * <p>Example:
 * <pre>
 * HumanPolicyDsl.forEntity(CustomerOrder.class)
 *     .startsAt("CREATED")
 *     .whenStateIs("CREATED").allowMovingTo("PAID", "CANCELLED")
 *     .whenStateIs("PAID").allowMovingTo("SHIPPED")
 *     .allowDeletionOnlyWhenStateIs("CREATED", "CANCELLED")
 *     .allowViewingByRoles("ROLE_USER", "ROLE_ADMIN")
 *     .allowModificationsByRoles("ROLE_ADMIN")
 *     .allowDeletionByRoles("ROLE_SUPER_ADMIN")
 *     .maskField("costPrice", "ROLE_ADMIN")
 *     .buildAndRegister(registry);
 * </pre>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public final class HumanPolicyDsl {

  private HumanPolicyDsl() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Initiates a natural language policy builder for the target entity class.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @return fluent builder instance
   */
  public static <E> HumanPolicyBuilder<E> forEntity(final Class<E> entityClass) {
    return new HumanPolicyBuilder<>(entityClass);
  }
}

