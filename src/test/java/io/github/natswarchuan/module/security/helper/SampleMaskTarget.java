package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public class SampleMaskTarget {
  public String publicField = "Public Value";

  @FieldSecurity(viewRoles = {"ROLE_ADMIN"}, maskPattern = "******")
  public String sensitiveField = "Secret Data";

  @FieldSecurity(viewRoles = {"ROLE_FINANCE"}, nullifyInsteadOfMask = true)
  public BigDecimal confidentialAmount = new BigDecimal("50000.00");
}
