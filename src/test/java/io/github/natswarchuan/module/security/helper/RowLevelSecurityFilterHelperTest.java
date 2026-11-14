package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.custom.AccessDeniedBusinessException;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests for {@link RowLevelSecurityFilterHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class RowLevelSecurityFilterHelperTest {

  private RowLevelSecurityFilterHelper rlsHelper;

  @EntitySecurity(ownerField = "createdBy", bypassOwnerRoles = {"ROLE_ADMIN"})
  public static class SampleSecuredEntity {
    public String createdBy = "john_doe";
    public String title = "Test Record";
  }

  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final FieldSecurityMaskingHelper maskingHelper = new FieldSecurityMaskingHelper(properties, null);
    rlsHelper = new RowLevelSecurityFilterHelper(properties, maskingHelper);
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("applyRowLevelSecurity: Appends owner filter for regular user")
  public void applyRowLevelSecurity_RegularUser_AppendsOwnerFilterCriteria() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "alice_smith",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final DynamicQueryRequestDto inputDto = DynamicQueryRequestDto.builder()
        .filters(new ArrayList<>())
        .build();

    final DynamicQueryRequestDto securedDto = rlsHelper.applyRowLevelSecurity(SampleSecuredEntity.class, inputDto);

    assertThat(securedDto.getFilters()).hasSize(1);
    final FilterCriteriaDto filter = securedDto.getFilters().get(0);
    assertThat(filter.getFieldPath()).isEqualTo("createdBy");
    assertThat(filter.getOperator()).isEqualTo("eq");
    assertThat(filter.getRawValue()).isEqualTo("alice_smith");
  }

  @Test
  @DisplayName("applyRowLevelSecurity: Bypasses owner filter when caller is administrator")
  public void applyRowLevelSecurity_AdminUser_BypassesOwnerFilter() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "admin_user",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final DynamicQueryRequestDto inputDto = DynamicQueryRequestDto.builder()
        .filters(new ArrayList<>())
        .build();

    final DynamicQueryRequestDto securedDto = rlsHelper.applyRowLevelSecurity(SampleSecuredEntity.class, inputDto);

    assertThat(securedDto.getFilters()).isEmpty();
  }

  @Test
  @DisplayName("assertOwnership: Throws AccessDeniedBusinessException when caller does not own record")
  public void assertOwnership_NotRecordOwner_ThrowsException() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "intruder_user",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleSecuredEntity entity = new SampleSecuredEntity();

    assertThatThrownBy(() -> rlsHelper.assertOwnership(entity, SampleSecuredEntity.class))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("assertOwnership: Succeeds when caller is the owner of the record")
  public void assertOwnership_RecordOwner_Succeeds() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "john_doe",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleSecuredEntity entity = new SampleSecuredEntity();
    rlsHelper.assertOwnership(entity, SampleSecuredEntity.class);
  }
}

