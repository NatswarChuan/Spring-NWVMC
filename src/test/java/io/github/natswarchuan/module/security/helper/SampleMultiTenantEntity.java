package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.annotation.MultiTenant;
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

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@MultiTenant(tenantField = "tenantId", bypassTenantRoles = {"ROLE_SUPER_ADMIN"})
public class SampleMultiTenantEntity {
  public String id;
  public String name;
  public String tenantId;
}
