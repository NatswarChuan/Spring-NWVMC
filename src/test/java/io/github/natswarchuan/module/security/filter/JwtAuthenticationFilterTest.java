package io.github.natswarchuan.module.security.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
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

    given(jwtTokenProviderHelper.validateToken(tokenValue)).willReturn(true);
    given(jwtTokenProviderHelper.extractPrincipal(tokenValue)).willReturn(principal);

    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    then(filterChain).should().doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("john.doe");
  }
}

