package io.github.natswarchuan.core.hook;

/**
 * Lifecycle hook service provider interface (SPI) for entity operations.
 *
 * <p>Enables business customization before and after database persistence operations
 * without altering core framework code.
 *
 * @param <E> the supported entity type
 * @author NatswarChuan
 */
public interface EntityLifecycleHook<E> {

  /**
   * Executes custom business logic prior to persisting a new entity into the database.
   *
   * @param entity the entity instance about to be created
   */
  default void beforeCreate(final E entity) {
    // Default method allowing optional override
  }

  /**
   * Executes custom business logic after an entity has been successfully created.
   *
   * @param entity the persisted entity instance
   */
  default void afterCreate(final E entity) {
    // Default method allowing optional override
  }

  /**
   * Executes custom business logic prior to updating an existing entity.
   *
   * @param existingEntity the current managed entity record from the database
   * @param updatedEntity the entity object containing incoming updates
   */
  default void beforeUpdate(final E existingEntity, final E updatedEntity) {
    // Default method allowing optional override
  }

  /**
   * Executes custom business logic after an entity has been successfully updated.
   *
   * @param entity the entity instance after update
   */
  default void afterUpdate(final E entity) {
    // Default method allowing optional override
  }

  /**
   * Executes custom business logic prior to deleting an entity.
   *
   * @param entity the entity instance about to be deleted
   */
  default void beforeDelete(final E entity) {
    // Default method allowing optional override
  }

  /**
   * Executes custom business logic after an entity has been deleted.
   *
   * @param entity the deleted entity instance
   */
  default void afterDelete(final E entity) {
    // Default method allowing optional override
  }

  /**
   * Declares the entity class that this lifecycle hook handles.
   *
   * @return the target entity class
   */
  Class<E> getSupportedEntityClass();
}

