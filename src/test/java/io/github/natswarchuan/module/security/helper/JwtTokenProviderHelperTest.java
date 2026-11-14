package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * test unit for {@link JwtTokenProviderHelper}.
 * @author NatswarChuan
 */
public class JwtTokenProviderHelperTest {

  private JwtTokenProviderHelper jwtTokenProviderHelper;

  @BeforeEach
  public void setUp() {
    jwtTokenProviderHelper = new JwtTokenProviderHelper();
  }

  @Test
  @DisplayName("generateToken: Tao code JWT valid and extract dung info user")
  public void generateToken_ValidParameters_ProducesVerifiableToken() {
    final String username = "enterprise-admin";
    final String userId = UuidUtil.generateUuidV7().toString();
    final Set<String> roles = Set.of(RoleConstant.ROLE_ADMIN, RoleConstant.ROLE_USER);

    final String token = jwtTokenProviderHelper.generateToken(username, userId, roles);
    System.out.println("GENERATED_TOKEN=" + token);

    assertThat(token).isNotBlank();
    assertThat(jwtTokenProviderHelper.validateToken(token)).isTrue();

    final EnterpriseUserPrincipal principal = jwtTokenProviderHelper.extractPrincipal(token);
    assertThat(principal.getUsername()).isEqualTo(username);
    assertThat(principal.getUserId()).isEqualTo(userId);
    assertThat(principal.getRoles()).containsExactlyInAnyOrder(RoleConstant.ROLE_ADMIN, RoleConstant.ROLE_USER);
    assertThat(principal.getAuthorities()).hasSize(2);
  }

  @Test
  @DisplayName("validateToken: returns false when token null or string not valid")
  public void validateToken_NullOrMalformedToken_ReturnsFalse() {
    assertThat(jwtTokenProviderHelper.validateToken(null)).isFalse();
    assertThat(jwtTokenProviderHelper.validateToken("invalid.token.structure")).isFalse();
  }

  @Test
  @DisplayName("extractAuthorities: handles safe when list role la null")
  public void extractAuthorities_NullRoles_ReturnsEmptyList() {
    assertThat(jwtTokenProviderHelper.extractAuthorities(null)).isEmpty();
  }
}

