package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests for {@link TenantSecurityFilterHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class TenantSecurityFilterHelperTest {

  private TenantSecurityFilterHelper tenantHelper;


  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final FieldSecurityMaskingHelper maskingHelper = new FieldSecurityMaskingHelper(properties, null);
    tenantHelper = new TenantSecurityFilterHelper(maskingHelper);
    TenantContextHolder.setTenantId("TENANT-ACME-CORP");
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  public void tearDown() {
    TenantContextHolder.clear();
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("applyTenantSecurity: Appends active tenant filter for standard tenant user")
  public void applyTenantSecurity_StandardUser_AppendsTenantFilter() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "alice_operator",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final DynamicQueryRequestDto inputDto = DynamicQueryRequestDto.builder()
        .filters(new ArrayList<>())
        .build();

    final DynamicQueryRequestDto securedDto = tenantHelper.applyTenantSecurity(SampleMultiTenantEntity.class, inputDto);

    assertThat(securedDto.getFilters()).hasSize(1);
    final FilterCriteriaDto filter = securedDto.getFilters().get(0);
    assertThat(filter.getFieldPath()).isEqualTo("tenantId");
    assertThat(filter.getOperator()).isEqualTo("eq");
    assertThat(filter.getRawValue()).isEqualTo("TENANT-ACME-CORP");
  }

  @Test
  @DisplayName("applyTenantSecurity: Bypasses tenant filter when caller holds bypass role")
  public void applyTenantSecurity_SuperAdminUser_BypassesTenantFilter() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "super_admin",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final DynamicQueryRequestDto inputDto = DynamicQueryRequestDto.builder()
        .filters(new ArrayList<>())
        .build();

    final DynamicQueryRequestDto securedDto = tenantHelper.applyTenantSecurity(SampleMultiTenantEntity.class, inputDto);

    assertThat(securedDto.getFilters()).isEmpty();
  }

  @Test
  @DisplayName("injectTenantId: Injects active tenant identifier when entity field is null")
  public void injectTenantId_NullTenantId_InjectsActiveTenant() {
    final SampleMultiTenantEntity entity = SampleMultiTenantEntity.builder()
        .id("ENT-001")
        .name("Tenant Asset")
        .tenantId(null)
        .build();

    tenantHelper.injectTenantId(entity);

    assertThat(entity.getTenantId()).isEqualTo("TENANT-ACME-CORP");
  }

  @Test
  @DisplayName("injectTenantId: Overwrites client-supplied tenantId for non-bypass callers to block spoofing")
  public void injectTenantId_StandardUserSpoofAttempt_OverwritesWithActiveTenant() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "alice_operator",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleMultiTenantEntity entity = SampleMultiTenantEntity.builder()
        .id("ENT-002")
        .name("Tenant Asset 2")
        .tenantId("TENANT-LEGACY-007")
        .build();

    tenantHelper.injectTenantId(entity);

    assertThat(entity.getTenantId()).isEqualTo("TENANT-ACME-CORP");
  }

  @Test
  @DisplayName("injectTenantId: Preserves explicit tenantId for bypass role SUPER_ADMIN")
  public void injectTenantId_SuperAdminUser_PreservesExplicitTenant() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "super_admin",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleMultiTenantEntity entity = SampleMultiTenantEntity.builder()
        .id("ENT-003")
        .name("Admin Provisioned Asset")
        .tenantId("TENANT-LEGACY-007")
        .build();

    tenantHelper.injectTenantId(entity);

    assertThat(entity.getTenantId()).isEqualTo("TENANT-LEGACY-007");
  }

  @Test
  @DisplayName("Fail-Closed & IDOR: Throws HTTP 403 AccessDeniedBusinessException on missing context or tenant mismatch")
  public void failClosedAndCrossTenantOwnership_ThrowsAccessDenied() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "alice_operator",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleMultiTenantEntity sameTenant = SampleMultiTenantEntity.builder()
        .id("ENT-004")
        .tenantId("TENANT-ACME-CORP")
        .build();
    tenantHelper.assertTenantOwnership(sameTenant, SampleMultiTenantEntity.class);

    final SampleMultiTenantEntity otherTenant = SampleMultiTenantEntity.builder()
        .id("ENT-005")
        .tenantId("TENANT-BETA")
        .build();
    assertThatThrownBy(
            () -> tenantHelper.assertTenantOwnership(otherTenant, SampleMultiTenantEntity.class))
        .isInstanceOf(AccessDeniedBusinessException.class);

    TenantContextHolder.clear();
    assertThatThrownBy(
            () -> tenantHelper.applyTenantSecurity(SampleMultiTenantEntity.class, null))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(() -> tenantHelper.injectTenantId(sameTenant))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () -> tenantHelper.assertTenantOwnership(sameTenant, SampleMultiTenantEntity.class))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }
}

