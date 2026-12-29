package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.bridge.SecurityFilterChainBridge;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests verifying {@link io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer}
 * integration across filter-chain hooks, JWT authentication enrichment, custom voters, and DB
 * {@code @PermissionFieldMask} un-masking.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SecurityCustomizerAndFieldMaskTest {

  private DatabaseRbacMockEnvironment env;
  private SampleTestSecurityIdentityCustomizer securityCustomizer;
  private SpringEcosystemCustomizerRegistryHelper customizerRegistry;

  @BeforeEach
  public void setUp() {
    this.env = new DatabaseRbacMockEnvironment();
    this.securityCustomizer = new SampleTestSecurityIdentityCustomizer();
    this.customizerRegistry =
        new SpringEcosystemCustomizerRegistryHelper(
            null, null, List.of(securityCustomizer), null, null, null, null);
  }

  @AfterEach
  public void tearDown() {
    SecurityRuntimeBridge.clearContext();
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("JwtAuthenticationFilter enriches JWT authorities with DB RBAC and customizer hooks")
  public void jwtFilter_EnrichesPrincipalWithDbRbacAndCustomizerAuthorities() throws Exception {
    final JwtTokenProviderHelper jwtHelper = new JwtTokenProviderHelper(env.getProperties());
    final JwtAuthenticationFilter filter =
        new JwtAuthenticationFilter(jwtHelper, env.getProviderHelper(), customizerRegistry);

    final String token =
        jwtHelper.generateToken(
            TestSecurityRbacConstant.SUBJECT_ALICE,
            UuidUtil.generateUuidV7().toString(),
            Set.of(TestSecurityRbacConstant.ROLE_USER),
            TestSecurityRbacConstant.TENANT_ALPHA);
    TenantContextHolder.setTenantId(TestSecurityRbacConstant.TENANT_ALPHA);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(
        HttpHeaderConstant.HEADER_AUTHORIZATION, SecurityConstant.TOKEN_PREFIX_BEARER + token);

    filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

    assertThat(SecurityRuntimeBridge.getCurrentPrincipal())
        .isEqualTo(TestSecurityRbacConstant.SUBJECT_ALICE);
    assertThat(SecurityRuntimeBridge.getCurrentAuthorities())
        .contains(
            TestSecurityRbacConstant.ROLE_USER,
            TestSecurityRbacConstant.ROLE_FINANCE_MANAGER,
            TestSecurityRbacConstant.PERM_DOC_EXPORT,
            TestSecurityRbacConstant.PERM_PII_SSN_UNMASK,
            TestSecurityRbacConstant.PERM_CUSTOM_AUGMENTED);
  }

  @Test
  @DisplayName("EntitySecurityEvaluatorHelper respects customizer TRUE/FALSE voters and abstention")
  public void evaluatorHelper_HonorsCustomizerVotePrecedenceAndFallback() {
    final EntitySecurityEvaluatorHelper evaluator =
        new EntitySecurityEvaluatorHelper(null, env.getProviderHelper(), customizerRegistry);

    SecurityRuntimeBridge.setAuthentication(
        TestSecurityRbacConstant.SUBJECT_BOB,
        null,
        List.of(new SecurityGrantedAuthority(TestSecurityRbacConstant.ROLE_USER)));

    assertThatCode(
            () ->
                evaluator.evaluateSecurity(
                    SampleDbProtectedEntity.class, TestSecurityRbacConstant.OP_CUSTOM_GRANT))
        .doesNotThrowAnyException();

    assertThatThrownBy(
            () ->
                evaluator.evaluateSecurity(
                    SampleDbPermitAllEntity.class, TestSecurityRbacConstant.OP_CUSTOM_DENY))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("FieldSecurityMaskingHelper unlocks @FieldSecurity when caller holds DB @PermissionFieldMask")
  public void fieldMasking_UnlocksFieldViaDatabasePermissionAndMasksWithoutIt() {
    final FieldMaskingExecutionHelper executionHelper =
        new FieldMaskingExecutionHelper(null, env.getProviderHelper());
    final FieldSecurityMaskingHelper maskingHelper =
        new FieldSecurityMaskingHelper(
            env.getProperties(), executionHelper, env.getProviderHelper());

    SecurityRuntimeBridge.setAuthentication(
        TestSecurityRbacConstant.SUBJECT_ALICE,
        null,
        List.of(new SecurityGrantedAuthority(TestSecurityRbacConstant.PERM_PII_SSN_UNMASK)));
    final SampleDbProtectedEntity unmasked =
        maskingHelper.applyMasking(
            SampleDbProtectedEntity.builder().ssn(TestSecurityRbacConstant.RAW_SSN_VALUE).build());
    assertThat(unmasked.getSsn()).isEqualTo(TestSecurityRbacConstant.RAW_SSN_VALUE);

    SecurityRuntimeBridge.setAuthentication(
        TestSecurityRbacConstant.SUBJECT_BOB,
        null,
        List.of(new SecurityGrantedAuthority(TestSecurityRbacConstant.ROLE_USER)));
    final SampleDbProtectedEntity masked =
        maskingHelper.applyMasking(
            SampleDbProtectedEntity.builder().ssn(TestSecurityRbacConstant.RAW_SSN_VALUE).build());
    assertThat(masked.getSsn()).isNotEqualTo(TestSecurityRbacConstant.RAW_SSN_VALUE);
  }

  @Test
  @DisplayName("SecurityFilterChainBridge invokes registered SecurityIdentityCustomizer hooks")
  public void securityFilterChainBridge_InvokesCustomizerFilterChainHooks() throws Exception {
    try (GenericApplicationContext context = new GenericApplicationContext()) {
      context.registerBean(
          TestSecurityRbacConstant.BEAN_CUSTOMIZER_REGISTRY,
          SpringEcosystemCustomizerRegistryHelper.class,
          () -> customizerRegistry);
      context.refresh();

      final SampleHttpSecurityStub httpStub = new SampleHttpSecurityStub(context);
      SecurityFilterChainBridge.applyRegisteredSecurityCustomizers(httpStub);

      assertThat(securityCustomizer.getFilterChainHookCount()).isEqualTo(1);
      assertThat(securityCustomizer.getLastCapturedHttpSecurity()).isSameAs(httpStub);
    }
  }
}
