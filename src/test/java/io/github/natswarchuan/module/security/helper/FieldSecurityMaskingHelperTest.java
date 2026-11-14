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

/**
 * Unit tests for {@link FieldSecurityMaskingHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class FieldSecurityMaskingHelperTest {

  private FieldSecurityMaskingHelper maskingHelper;

  public static class SampleMaskTarget {
    public String publicField = "Public Value";

    @FieldSecurity(viewRoles = {"ROLE_ADMIN"}, maskPattern = "******")
    public String sensitiveField = "Secret Data";

    @FieldSecurity(viewRoles = {"ROLE_FINANCE"}, nullifyInsteadOfMask = true)
    public BigDecimal confidentialAmount = new BigDecimal("50000.00");
  }

  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    maskingHelper = new FieldSecurityMaskingHelper(properties, null);
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("applyMasking: Masks sensitive string field and nullifies amount when user lacks roles")
  public void applyMasking_UserLacksRoles_MasksSensitiveAttributes() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "regular-user",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_USER"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleMaskTarget target = new SampleMaskTarget();
    final SampleMaskTarget result = maskingHelper.applyMasking(target);

    assertThat(result.publicField).isEqualTo("Public Value");
    assertThat(result.sensitiveField).isEqualTo("******");
    assertThat(result.confidentialAmount).isNull();
  }

  @Test
  @DisplayName("applyMasking: Preserves raw values when user possesses required authorized roles")
  public void applyMasking_AuthorizedUser_RetainsRawValues() {
    final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
        "admin-user",
        "N/A",
        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_FINANCE"))
    );
    SecurityContextHolder.getContext().setAuthentication(auth);

    final SampleMaskTarget target = new SampleMaskTarget();
    final SampleMaskTarget result = maskingHelper.applyMasking(target);

    assertThat(result.publicField).isEqualTo("Public Value");
    assertThat(result.sensitiveField).isEqualTo("Secret Data");
    assertThat(result.confidentialAmount).isEqualTo(new BigDecimal("50000.00"));
  }

  @Test
  @DisplayName("applyMasking: Safely handles null payload")
  public void applyMasking_NullPayload_ReturnsNull() {
    final SampleMaskTarget nullTarget = null;
    assertThat(maskingHelper.applyMasking(nullTarget)).isNull();
  }
}

