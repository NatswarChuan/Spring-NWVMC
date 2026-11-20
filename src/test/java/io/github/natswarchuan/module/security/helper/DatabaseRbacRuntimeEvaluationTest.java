package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.common.util.SamplePlainUnsecuredEntity;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import io.github.natswarchuan.module.security.util.SampleRbacPermissionEntity;
import io.github.natswarchuan.module.security.util.SampleRbacRoleEntity;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying runtime DB RBAC caching, selective mutation invalidation, tenant-scoped
 * authority resolution, and policy deny precedence over {@code permitAll}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class DatabaseRbacRuntimeEvaluationTest {

  private DatabaseRbacMockEnvironment env;

  @BeforeEach
  public void setUp() {
    this.env = new DatabaseRbacMockEnvironment();
  }

  @AfterEach
  public void tearDown() {
    SecurityRuntimeBridge.clearContext();
  }

  @Test
  @DisplayName("resolveAuthoritiesForSubject uses Caffeine cache and isolates tenant assignments")
  public void resolveAuthoritiesForSubject_UsesCacheAndScopesByTenant() {
    final Set<String> alphaFirst =
        env.getProviderHelper()
            .resolveAuthoritiesForSubject(
                TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);
    final Set<String> alphaSecond =
        env.getProviderHelper()
            .resolveAuthoritiesForSubject(
                TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);
    final Set<String> beta =
        env.getProviderHelper()
            .resolveAuthoritiesForSubject(
                TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_BETA);

    assertThat(alphaFirst)
        .containsExactlyInAnyOrder(
            TestSecurityRbacConstant.ROLE_FINANCE_MANAGER,
            TestSecurityRbacConstant.PERM_DOC_EXPORT,
            TestSecurityRbacConstant.PERM_PII_SSN_UNMASK);
    assertThat(alphaSecond).containsExactlyInAnyOrderElementsOf(alphaFirst);
    assertThat(beta).containsExactly(TestSecurityRbacConstant.ROLE_AUDITOR);
    verify(env.getRoleQuery(), times(1)).getResultList();
  }

  @Test
  @DisplayName("onEntityMutation invalidates cache selectively only for tracked RBAC entities")
  public void onEntityMutation_SelectiveCacheInvalidationReloadsSnapshot() {
    env.getProviderHelper()
        .resolveAuthoritiesForSubject(
            TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);

    env.getProviderHelper().onEntityMutation(SamplePlainUnsecuredEntity.class);
    env.getProviderHelper()
        .resolveAuthoritiesForSubject(
            TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);
    verify(env.getRoleQuery(), times(1)).getResultList();

    final SampleRbacPermissionEntity updatedPerm =
        SampleRbacPermissionEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.PERM_ORDER_EXPORT)
            .build();
    final SampleRbacRoleEntity updatedRole =
        SampleRbacRoleEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER)
            .permissions(Set.of(updatedPerm))
            .build();
    when(env.getRoleQuery().getResultList()).thenReturn(List.of(updatedRole));

    env.getProviderHelper().onEntityMutation(SampleRbacRoleEntity.class);
    final Set<String> reloaded =
        env.getProviderHelper()
            .resolveAuthoritiesForSubject(
                TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);

    verify(env.getRoleQuery(), times(2)).getResultList();
    assertThat(reloaded)
        .containsExactlyInAnyOrder(
            TestSecurityRbacConstant.ROLE_FINANCE_MANAGER,
            TestSecurityRbacConstant.PERM_ORDER_EXPORT);
  }

  @Test
  @DisplayName("Provider resolves DB policy requirements, explicit deny, and field mask perms")
  public void providerHelper_ResolvesPolicyRulesAndFieldMaskPermissions() {
    assertThat(
            env.getProviderHelper()
                .hasExplicitPolicyDeny(
                    SampleDbPermitAllEntity.class,
                    TestSecurityRbacConstant.OP_DELETE,
                    List.of(TestSecurityRbacConstant.ROLE_USER)))
        .isTrue();
    assertThat(
            env.getProviderHelper()
                .resolveDatabaseRequiredAuthorities(
                    SampleDbProtectedEntity.class, CommonConstant.METHOD_GET_ALL))
        .contains(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER);
    assertThat(
            env.getProviderHelper()
                .resolveDatabaseFieldMaskPermissions(
                    SampleDbProtectedEntity.class, TestSecurityRbacConstant.FIELD_SSN))
        .containsExactly(TestSecurityRbacConstant.PERM_PII_SSN_UNMASK);
  }

  @Test
  @DisplayName("EntitySecurityEvaluatorHelper grants DB-expanded permission and honors DB DENY")
  public void evaluateSecurity_GrantsPermissionAndEnforcesDatabaseDenyOverPermitAll() {
    final EntitySecurityEvaluatorHelper evaluator =
        new EntitySecurityEvaluatorHelper(null, env.getProviderHelper(), null);

    SecurityRuntimeBridge.setAuthentication(
        TestSecurityRbacConstant.SUBJECT_ALICE,
        null,
        List.of(
            new SecurityGrantedAuthority(TestSecurityRbacConstant.PERM_DOC_EXPORT),
            new SecurityGrantedAuthority(TestSecurityRbacConstant.ROLE_USER)));

    assertThatCode(
            () ->
                evaluator.evaluateSecurity(
                    SampleDbProtectedEntity.class, CommonConstant.METHOD_GET_ALL))
        .doesNotThrowAnyException();

    assertThatThrownBy(
            () ->
                evaluator.evaluateSecurity(
                    SampleDbPermitAllEntity.class, TestSecurityRbacConstant.OP_DELETE))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }
}
