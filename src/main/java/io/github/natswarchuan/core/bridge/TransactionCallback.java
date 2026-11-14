package io.github.natswarchuan.core.bridge;

/**
 * Functional callback interface for transactional execution.
 *
 * @param <T> result type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@FunctionalInterface
public interface TransactionCallback<T> {

  /**
   * Executes business logic within active transaction boundary.
   *
   * @return computation result
   * @throws Throwable when transactional operation fails
   */
  T doInTransaction() throws Throwable;
}
