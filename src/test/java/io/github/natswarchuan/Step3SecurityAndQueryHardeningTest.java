package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.core.helper.DynamicCriteriaJoinAndSortHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.core.util.CsvImportSecurityGuardUtil;
import io.github.natswarchuan.core.util.EntityBusinessRuleUtil;
import io.github.natswarchuan.core.util.JpaAssociationReferenceUtil;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.fixture.SampleStep3ChildFixture;
import io.github.natswarchuan.fixture.SampleStep3SecuredFixture;
import io.github.natswarchuan.module.ai.helper.AiNaturalLanguageQueryParserHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.dto.JwtTokenIssueRequestDto;
import io.github.natswarchuan.module.security.exception.DatabaseRbacUnavailableException;
import io.github.natswarchuan.module.security.helper.DatabaseRbacMockEnvironment;
import io.github.natswarchuan.module.security.helper.DatabaseRbacRowMapperHelper;
import io.github.natswarchuan.module.security.helper.DatabaseRbacRuleMatcherHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import io.github.natswarchuan.module.security.service.impl.JwtTokenServiceImpl;
import io.github.natswarchuan.module.security.util.FieldSecurityQueryGuardUtil;
import io.github.natswarchuan.module.security.util.JwtTenantClaimUtil;
import io.github.natswarchuan.subresource.util.SubResourceSecurityGuardUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Query;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Step 3 AppSec verification suite covering DB-RBAC, RLS, JWT tenant enforcement, BOLA restore
 * guards, FieldSecurity filter/sort/AI checks, SubResource traversal, FK proxies, and CSV guards.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 3 Security, RBAC, Tenant, SubResource & Query Guardrail Tests")
public class Step3SecurityAndQueryHardeningTest {

  @AfterEach
  public void cleanUpSecurityAndTenantContexts() {
    SecurityContextHolderBridge.clearContext();
    TenantContextHolder.clear();
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("DatabaseRbacRowMapperHelper excludes soft-deleted BaseAuditEntity rows")
  public void databaseRbacRowMapper_FiltersSoftDeletedAuditEntities() {
    final EntityManager em = mock(EntityManager.class);
    final Query query = mock(Query.class);
    when(em.createQuery(anyString())).thenReturn(query);
    when(query.getResultList()).thenReturn(List.of());

    new DatabaseRbacRowMapperHelper().executeEntitySelect(em, SampleStep3ChildFixture.class);

    final ArgumentCaptor<String> jpqlCaptor = ArgumentCaptor.forClass(String.class);
    verify(em).createQuery(jpqlCaptor.capture());
    assertThat(jpqlCaptor.getValue()).contains("WHERE e.deleted = false");
  }

  @Test
  @DisplayName("DB-RBAC rule matcher fails closed on blank tenant and normalizes ROLE_ prefixes")
  public void databaseRbacRuleMatcher_FailsClosedOnBlankTenantAndNormalizesRolePrefix() {
    final DatabaseRbacRuleMatcherHelper matcher = new DatabaseRbacRuleMatcherHelper();
    assertThat(matcher.matchesTenantScope("tenant-a", null)).isFalse();
    assertThat(matcher.matchesTenantScope("tenant-a", "   ")).isFalse();
    assertThat(matcher.matchesTenantScope("tenant-a", "tenant-a")).isTrue();

    final DatabaseRbacSnapshotDto snapshot =
        DatabaseRbacSnapshotDto.builder()
            .loadedAtEpochMillis(System.currentTimeMillis())
            .ttlSeconds(60L)
            .roleToPermissions(Map.of("ROLE_AUDITOR", Set.of("order:read")))
            .build();
    assertThat(matcher.lookupRolePermissionsNormalized(snapshot, "AUDITOR"))
        .containsExactly("order:read");
  }

  @Test
  @DisplayName("DB-RBAC snapshot loader rejects stale LKG fallback once grace window expires")
  public void databaseRbacSnapshotLoader_FailsClosedAfterStaleGraceExpiry() {
    final DatabaseRbacMockEnvironment env = new DatabaseRbacMockEnvironment();
    env.getProperties().getSecurity().setDatabaseRbacCacheTtlSeconds(1L);
    env.getProperties().getSecurity().setDatabaseRbacStaleGraceSeconds(2L);

    final DatabaseRbacSnapshotDto expiredGrace =
        DatabaseRbacSnapshotDto.builder()
            .loadedAtEpochMillis(System.currentTimeMillis() - 10_000L)
            .ttlSeconds(1L)
            .build();
    assertThat(env.getSnapshotLoaderHelper().isWithinStaleGraceWindow(expiredGrace)).isFalse();

    env.getSnapshotLoaderHelper().invalidateAll();
    when(env.getRoleQuery().getResultList()).thenThrow(new PersistenceException("DB offline"));
    assertThatThrownBy(() -> env.getSnapshotLoaderHelper().getOrLoadSnapshot())
        .isInstanceOf(DatabaseRbacUnavailableException.class);
  }

  @Test
  @DisplayName("RowLevelSecurityFilterHelper fails closed on unauthenticated caller or blank owner")
  public void rowLevelSecurity_FailsClosedOnBlankPrincipalOrOwner() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final RowLevelSecurityFilterHelper rlsHelper = new RowLevelSecurityFilterHelper(props, null);
    final SampleStep3SecuredFixture sample =
        SampleStep3SecuredFixture.builder().ownerUsername("alice").tenantId("t-1").build();

    assertThatThrownBy(() -> rlsHelper.assertOwnership(sample, SampleStep3SecuredFixture.class))
        .isInstanceOf(UnauthorizedBusinessException.class);

    SecurityContextHolderBridge.setAuthentication("bob", null, Set.of("ROLE_USER"));
    final SampleStep3SecuredFixture blankOwner =
        SampleStep3SecuredFixture.builder().ownerUsername("  ").tenantId("t-1").build();
    assertThatThrownBy(() -> rlsHelper.assertOwnership(blankOwner, SampleStep3SecuredFixture.class))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("JwtTokenService encodes tenantId and rejects missing tenant when strict mode active")
  public void jwtToken_EncodesTenantClaimAndRejectsMissingTenantWhenStrict() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setJwtSecret("step3-enterprise-testing-hmac-sha256-secret-key-2026!!");
    final JwtTokenServiceImpl jwtService =
        new JwtTokenServiceImpl(new JwtTokenProviderHelper(props));

    final String userUuid = UuidUtil.generateUuidV7().toString();
    final String token =
        jwtService.generateToken(
            JwtTokenIssueRequestDto.builder()
                .username("alice")
                .userId(userUuid)
                .roles(Set.of("ROLE_USER"))
                .tenantId("tenant-alpha")
                .build());
    final EnterpriseUserPrincipal principal = jwtService.extractPrincipal(token);
    assertThat(principal.getTenantId()).isEqualTo("tenant-alpha");

    final EnterpriseUserPrincipal noTenant =
        EnterpriseUserPrincipal.builder()
            .userId(userUuid)
            .username("alice")
            .roles(Set.of("ROLE_USER"))
            .build();
    assertThatThrownBy(() -> JwtTenantClaimUtil.assertTenantClaimPresentIfRequired(noTenant, true))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("Restore ownership guard denies cross-owner restore by non-admin caller")
  public void entityRestore_DeniesCrossOwnerNonAdminRestore() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final FieldSecurityMaskingHelper masking = new FieldSecurityMaskingHelper(props, null, null);
    final RowLevelSecurityFilterHelper rlsHelper = new RowLevelSecurityFilterHelper(props, masking);
    final EntityBusinessRuleEngineHelper rulesHelper =
        new EntityBusinessRuleEngineHelper(null, null, null, rlsHelper);
    final SampleStep3SecuredFixture ownedByAlice =
        SampleStep3SecuredFixture.builder().ownerUsername("alice").deleted(true).build();

    SecurityContextHolderBridge.setAuthentication("bob", null, Set.of("ROLE_USER"));
    assertThatThrownBy(
            () ->
                rulesHelper.assertRestoreOwnershipAllowed(
                    ownedByAlice, SampleStep3SecuredFixture.class))
        .isInstanceOf(AccessDeniedBusinessException.class);

    SecurityContextHolderBridge.setAuthentication("alice", null, Set.of("ROLE_USER"));
    rulesHelper.assertRestoreOwnershipAllowed(ownedByAlice, SampleStep3SecuredFixture.class);
  }

  @Test
  @DisplayName("FieldSecurity query & AI guards block unauthorized filter, nested join, and AI paths")
  public void fieldSecurityQueryAndAiGuards_BlockRestrictedPaths() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setDataMaskingEnabled(true);
    final FieldSecurityMaskingHelper masking = new FieldSecurityMaskingHelper(props, null, null);
    SecurityContextHolderBridge.setAuthentication("bob", null, Set.of("ROLE_USER"));

    assertThatThrownBy(
            () ->
                FieldSecurityQueryGuardUtil.assertFieldPathReadable(
                    masking, SampleStep3SecuredFixture.class, "internalSecret"))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                FieldSecurityQueryGuardUtil.assertFieldPathReadable(
                    masking, SampleStep3SecuredFixture.class, "childRef.secretNote"))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThat(
            FieldSecurityQueryGuardUtil.canQueryAiField(
                masking, SampleStep3SecuredFixture.class, "internalSecret"))
        .isFalse();
    assertThat(
            FieldSecurityQueryGuardUtil.canQueryAiField(
                masking, SampleStep3SecuredFixture.class, "plainTitle"))
        .isTrue();

    final DynamicCriteriaJoinAndSortHelper sortHelper =
        new DynamicCriteriaJoinAndSortHelper(null, props, masking);
    assertThat(sortHelper).isNotNull();
    assertThat(new AiNaturalLanguageQueryParserHelper(null, null, props, null, null, masking))
        .isNotNull();
  }

  @Test
  @DisplayName("SubResource and JPA association guards reject scalar traversal, deleted refs, and cross-tenant links")
  public void subResourceAndAssociationGuards_BlockUnsafeAccess() {
    final SampleStep3SecuredFixture parent =
        SampleStep3SecuredFixture.builder().plainTitle("Public").tenantId("tenant-a").build();
    assertThatThrownBy(
            () -> SubResourceSecurityGuardUtil.assertTraversableAssociation(parent, "plainTitle"))
        .isInstanceOf(SubResourceNotFoundException.class);

    final SampleStep3ChildFixture activeChild =
        SampleStep3ChildFixture.builder().label("Active").deleted(false).tenantId("tenant-b").build();
    final SampleStep3ChildFixture deletedChild =
        SampleStep3ChildFixture.builder().label("Gone").deleted(true).tenantId("tenant-a").build();
    assertThat(SubResourceSecurityGuardUtil.filterActiveElements(List.of(activeChild, deletedChild)))
        .containsExactly(activeChild);

    assertThatThrownBy(
            () ->
                JpaAssociationReferenceUtil.validateManagedAssociationTarget(
                    SampleStep3ChildFixture.class, deletedChild, UuidUtil.generateUuidV7()))
        .isInstanceOf(ResourceNotFoundException.class);

    TenantContextHolder.setTenantId("tenant-a");
    assertThatThrownBy(
            () ->
                JpaAssociationReferenceUtil.assertAssociationTenantAlignment(
                    SampleStep3ChildFixture.class, activeChild))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("UniqueField tenant scoping and CSV guards block mass assignment & over-limit imports")
  public void uniqueFieldAndCsvGuards_EnforceScopeRowCapAndProtectedFields() throws Exception {
    TenantContextHolder.setTenantId("tenant-a");
    final SampleStep3SecuredFixture entity =
        SampleStep3SecuredFixture.builder().tenantId("tenant-a").skuCode("SKU-1").build();
    final DynamicQueryRequestDto base = DynamicQueryRequestDto.builder().build();
    final DynamicQueryRequestDto scoped =
        EntityBusinessRuleUtil.appendTenantScopeIfPresent(entity, base);
    assertThat(scoped.getFilters()).extracting("fieldPath").contains("tenantId");

    assertThatThrownBy(
            () ->
                CsvImportSecurityGuardUtil.validateImportRowLimit(
                    CommonConstant.DEFAULT_MAX_IMPORT_ROWS + CommonConstant.ONE))
        .isInstanceOf(InvalidParameterException.class);

    final Field secretField = SampleStep3SecuredFixture.class.getDeclaredField("internalSecret");
    final Field tenantField = SampleStep3SecuredFixture.class.getDeclaredField("tenantId");
    assertThatThrownBy(
            () ->
                CsvImportSecurityGuardUtil.assertImportableTargetFields(
                    SampleStep3SecuredFixture.class, List.of(secretField)))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                CsvImportSecurityGuardUtil.assertImportableTargetFields(
                    SampleStep3SecuredFixture.class, List.of(tenantField)))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }
}
