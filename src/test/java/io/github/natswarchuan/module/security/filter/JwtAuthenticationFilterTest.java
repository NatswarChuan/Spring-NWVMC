package io.github.natswarchuan.module.security.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.DynamicDatabaseRbacProviderHelper;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * test unit for {@link JwtAuthenticationFilter}.
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class JwtAuthenticationFilterTest {

  private JwtAuthenticationFilter jwtAuthenticationFilter;

  @Mock
  private JwtTokenProviderHelper jwtTokenProviderHelper;

  @Mock
  private FilterChain filterChain;

  @BeforeEach
  public void setUp() {
    jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtTokenProviderHelper);
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  public void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("doFilterInternal: Tiep tuc string loc binh thuong when not has title Authorization")
  public void doFilterInternal_NoAuthorizationHeader_ProceedsThroughChain()
      throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    final MockHttpServletResponse response = new MockHttpServletResponse();

    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    then(filterChain).should().doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("doFilterInternal: authenticate successfully when has Bearer token valid")
  public void doFilterInternal_ValidBearerToken_EstablishesAuthentication()
      throws Exception {
    final String tokenValue = "valid.jwt.token";
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(
        HttpHeaderConstant.HEADER_AUTHORIZATION,
        SecurityConstant.TOKEN_PREFIX_BEARER + tokenValue
    );
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final EnterpriseUserPrincipal principal = EnterpriseUserPrincipal.builder()
        .username("john.doe")
        .userId("01a1a409-7046-7ce5-be11-df758432c071")
        .roles(Set.of(RoleConstant.ROLE_USER))
        .authorities(Collections.emptyList())
        .build();

    given(jwtTokenProviderHelper.extractPrincipalIfValid(tokenValue)).willReturn(principal);

    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    then(filterChain).should().doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("john.doe");
  }

  @Test
  @DisplayName("doFilterInternal resolves X-Tenant-ID header before DB RBAC lookup and clears context")
  public void doFilterInternal_TenantHeaderPresent_BindsTenantBeforeRbacAndClearsAfter()
      throws Exception {
    final DynamicDatabaseRbacProviderHelper rbacHelper =
        org.mockito.Mockito.mock(DynamicDatabaseRbacProviderHelper.class);
    final JwtAuthenticationFilter tenantAwareFilter =
        new JwtAuthenticationFilter(jwtTokenProviderHelper, rbacHelper, null);
    final String tokenValue = "valid.tenant.jwt.token";
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(
        HttpHeaderConstant.HEADER_AUTHORIZATION,
        SecurityConstant.TOKEN_PREFIX_BEARER + tokenValue);
    request.addHeader(TenantConstant.HEADER_TENANT_ID, TestSecurityRbacConstant.TENANT_ALPHA);
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final EnterpriseUserPrincipal principal = EnterpriseUserPrincipal.builder()
        .username(TestSecurityRbacConstant.SUBJECT_ALICE)
        .userId("01a1a409-7046-7ce5-be11-df758432c071")
        .roles(Set.of(RoleConstant.ROLE_USER))
        .authorities(Collections.emptyList())
        .build();

    given(jwtTokenProviderHelper.extractPrincipalIfValid(tokenValue)).willReturn(principal);
    given(rbacHelper.resolveAuthoritiesForSubject(
        TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA))
        .willReturn(Set.of(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER));

    tenantAwareFilter.doFilterInternal(request, response, filterChain);

    then(rbacHelper).should().resolveAuthoritiesForSubject(
        TestSecurityRbacConstant.SUBJECT_ALICE, TestSecurityRbacConstant.TENANT_ALPHA);
    assertThat(TenantContextHolder.isTenantBound()).isFalse();
    assertThat(TenantContextHolder.getTenantId()).isEqualTo(TenantConstant.DEFAULT_TENANT_ID);
    assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
        .extracting(Object::toString)
        .contains(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER);
  }

  @Test
  @DisplayName("doFilterInternal rejects mismatched X-Tenant-ID against signed JWT tenantId")
  public void doFilterInternal_TenantClaimMismatch_ThrowsAccessDenied403() throws Exception {
    final String tokenValue = "tenant-bound.jwt.token";
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(
        HttpHeaderConstant.HEADER_AUTHORIZATION,
        SecurityConstant.TOKEN_PREFIX_BEARER + tokenValue);
    request.addHeader(TenantConstant.HEADER_TENANT_ID, TestSecurityRbacConstant.TENANT_BETA);
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final EnterpriseUserPrincipal principal = EnterpriseUserPrincipal.builder()
        .username(TestSecurityRbacConstant.SUBJECT_ALICE)
        .userId("01a1a409-7046-7ce5-be11-df758432c071")
        .tenantId(TestSecurityRbacConstant.TENANT_ALPHA)
        .roles(Set.of(RoleConstant.ROLE_USER))
        .authorities(Collections.emptyList())
        .build();

    given(jwtTokenProviderHelper.extractPrincipalIfValid(tokenValue)).willReturn(principal);

    assertThatThrownBy(() -> jwtAuthenticationFilter.doFilterInternal(request, response, filterChain))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThat(TenantContextHolder.isTenantBound()).isFalse();
  }

  @Test
  @DisplayName("doFilterInternal binds signed JWT tenantId when header omitted and allows SUPER_ADMIN switch")
  public void doFilterInternal_JwtTenantBoundAndSuperAdminOverride_Works() throws Exception {
    final DynamicDatabaseRbacProviderHelper rbacHelper =
        org.mockito.Mockito.mock(DynamicDatabaseRbacProviderHelper.class);
    final JwtAuthenticationFilter tenantAwareFilter =
        new JwtAuthenticationFilter(jwtTokenProviderHelper, rbacHelper, null);
    final String tokenValue = "super.admin.jwt.token";
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(
        HttpHeaderConstant.HEADER_AUTHORIZATION,
        SecurityConstant.TOKEN_PREFIX_BEARER + tokenValue);
    request.addHeader(TenantConstant.HEADER_TENANT_ID, TestSecurityRbacConstant.TENANT_BETA);
    final MockHttpServletResponse response = new MockHttpServletResponse();

    final EnterpriseUserPrincipal superAdmin = EnterpriseUserPrincipal.builder()
        .username("super.admin")
        .userId("01a1a409-7046-7ce5-be11-df758432c072")
        .tenantId(TestSecurityRbacConstant.TENANT_ALPHA)
        .roles(Set.of(RoleConstant.ROLE_SUPER_ADMIN))
        .authorities(Collections.emptyList())
        .build();

    given(jwtTokenProviderHelper.extractPrincipalIfValid(tokenValue)).willReturn(superAdmin);
    given(rbacHelper.resolveAuthoritiesForSubject("super.admin", TestSecurityRbacConstant.TENANT_BETA))
        .willReturn(Collections.emptySet());

    tenantAwareFilter.doFilterInternal(request, response, filterChain);

    then(rbacHelper).should()
        .resolveAuthoritiesForSubject("super.admin", TestSecurityRbacConstant.TENANT_BETA);
    assertThat(TenantContextHolder.isTenantBound()).isFalse();
  }
}

