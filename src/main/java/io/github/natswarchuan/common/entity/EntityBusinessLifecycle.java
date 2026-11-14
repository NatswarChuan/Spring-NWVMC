package io.github.natswarchuan.common.entity;

/**
 * Domain-driven business lifecycle interface allowing JPA entities to encapsulate
 * calculation rules, data normalization, and constraint checks via default methods.
 *
 * <p>Enforces clean architecture by using an interface with {@code default} methods
 * rather than abstract base classes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public interface EntityBusinessLifecycle {

  /**
   * Invoked automatically by the framework prior to persisting a new entity ({@code POST},
   * {@code POST /batch}, {@code POST /{id}/clone}).
   *
   * <p>Subclasses can override this method to calculate subtotals, validate cross-field business
   * constraints, or populate default attributes.
   */
  default void onBeforeCreate() {
    // Default no-op for implementors
  }

  /**
   * Invoked automatically by the framework prior to updating an existing entity ({@code PUT},
   * {@code PATCH}, {@code POST /{id}/transition}, {@code PATCH /{id}/increment}, {@code PATCH /batch-update}).
   *
   * <p>Subclasses can override this method to perform pre-update state checks or recalculations.
   */
  default void onBeforeUpdate() {
    // Default no-op for implementors
  }

  /**
   * Invoked automatically by the framework prior to deleting an entity ({@code DELETE}).
   *
   * <p>Subclasses can override this method to prevent deletion of protected records or clean up external resources.
   */
  default void onBeforeDelete() {
    // Default no-op for implementors
  }
}
