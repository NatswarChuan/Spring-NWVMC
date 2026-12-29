package io.github.natswarchuan.core.helper;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DynamicJpaExecutionHelper#clearPersistenceContext()} clears without
 * flushing on non-transactional async streaming export threads.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class DynamicJpaExecutionClearContextTest {

  @Test
  @DisplayName("clearPersistenceContext invokes EntityManager.clear() and never flush()")
  public void testClearWithoutFlush() {
    final EntityManager em = mock(EntityManager.class);
    final DynamicCriteriaPredicateBuilderHelper builder =
        mock(DynamicCriteriaPredicateBuilderHelper.class);
    final DynamicJpaExecutionHelper helper = new DynamicJpaExecutionHelper(em, builder);

    helper.clearPersistenceContext();

    verify(em).clear();
    verify(em, never()).flush();
  }
}
