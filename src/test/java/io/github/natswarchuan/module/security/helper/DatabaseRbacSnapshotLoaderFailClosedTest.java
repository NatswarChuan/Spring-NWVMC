package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.exception.DatabaseRbacUnavailableException;
import jakarta.persistence.PersistenceException;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying fail-closed cold-start and last-known-good snapshot fallback behavior inside
 * {@link DatabaseRbacSnapshotLoaderHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class DatabaseRbacSnapshotLoaderFailClosedTest {

  @Test
  @DisplayName("Cold-start DB failure throws 503 DatabaseRbacUnavailableException instead of fail-open")
  public void loadFreshSnapshot_ColdStartFailure_Throws503Unavailable() {
    final DatabaseRbacMockEnvironment env = new DatabaseRbacMockEnvironment();
    when(env.getRoleQuery().getResultList()).thenThrow(new PersistenceException("DB offline"));

    assertThatThrownBy(
            () -> env.getSnapshotLoaderHelper().loadFreshSnapshot(env.getSnapshotLoaderHelper().resolveDescriptor()))
        .isInstanceOf(DatabaseRbacUnavailableException.class);
  }

  @Test
  @DisplayName("Subsequent DB outage falls back safely to last-known-good RBAC snapshot")
  public void loadFreshSnapshot_StaleOutage_ReturnsLastKnownGoodSnapshot() {
    final DatabaseRbacMockEnvironment env = new DatabaseRbacMockEnvironment();
    final Set<String> warmRoles =
        env.getProviderHelper()
            .resolveAuthoritiesForSubject(
                TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);
    assertThat(warmRoles).contains(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER);

    when(env.getRoleQuery().getResultList()).thenThrow(new PersistenceException("Replica timeout"));
    env.getSnapshotLoaderHelper().invalidateAll();

    final DatabaseRbacSnapshotDto fallback =
        env.getSnapshotLoaderHelper()
            .loadFreshSnapshot(env.getSnapshotLoaderHelper().resolveDescriptor());
    assertThat(fallback.getSubjectAssignments()).isNotEmpty();
    assertThat(
            env.getProviderHelper()
                .resolveAuthoritiesForSubject(
                    TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA))
        .contains(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER);
  }
}
