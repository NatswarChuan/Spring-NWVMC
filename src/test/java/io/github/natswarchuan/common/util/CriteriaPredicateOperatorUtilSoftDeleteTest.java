package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import jakarta.persistence.criteria.Root;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Unit tests verifying soft-delete override authorization on {@link EntitySecurity} entities.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CriteriaPredicateOperatorUtilSoftDeleteTest {

  @AfterEach
  public void tearDown() {
    SecurityRuntimeBridge.clearContext();
  }

  @Test
  @DisplayName("shouldFilterActiveOnly blocks ?deleted=true bypass for non-admin users on @EntitySecurity")
  @SuppressWarnings("unchecked")
  public void shouldFilterActiveOnly_NonAdminWithDeletedFilter_StillEnforcesActiveOnly() {
    SecurityRuntimeBridge.setAuthentication(
        "regular.user", null, List.of(new SimpleGrantedAuthority(RoleConstant.ROLE_USER)));
    final Root<SampleSecuredSoftDeleteEntity> root = mock(Root.class);
    doReturn(SampleSecuredSoftDeleteEntity.class).when(root).getJavaType();
    final DynamicQueryRequestDto req =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath(CommonConstant.FIELD_DELETED)
                        .operator(FilterOperatorConstant.OP_EQ)
                        .rawValue("true")
                        .build()))
            .build();

    assertThat(CriteriaPredicateOperatorUtil.shouldFilterActiveOnly(root, req)).isTrue();
  }

  @Test
  @DisplayName("shouldFilterActiveOnly permits ?deleted=true inspection for ROLE_ADMIN")
  @SuppressWarnings("unchecked")
  public void shouldFilterActiveOnly_AdminWithDeletedFilter_PermitsOverride() {
    SecurityRuntimeBridge.setAuthentication(
        "admin.user", null, List.of(new SimpleGrantedAuthority(RoleConstant.ROLE_ADMIN)));
    final Root<SampleSecuredSoftDeleteEntity> root = mock(Root.class);
    doReturn(SampleSecuredSoftDeleteEntity.class).when(root).getJavaType();
    final DynamicQueryRequestDto req =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath(CommonConstant.FIELD_DELETED)
                        .operator(FilterOperatorConstant.OP_EQ)
                        .rawValue("true")
                        .build()))
            .build();

    assertThat(CriteriaPredicateOperatorUtil.shouldFilterActiveOnly(root, req)).isFalse();
  }
}
