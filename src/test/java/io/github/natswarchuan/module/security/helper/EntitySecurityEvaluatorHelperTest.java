package io.github.natswarchuan.module.security.helper;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.exception.custom.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.custom.UnauthorizedBusinessException;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * test unit for {@link EntitySecurityEvaluatorHelper}.
 * @author NatswarChuan
 */
public class EntitySecurityEvaluatorHelperTest {

  private EntitySecurityEvaluatorHelper securityEvaluatorHelper;

  @BeforeEach
  public void setUp() {
    securityEvaluatorHelper = new EntitySecurityEvaluatorHelper(null);
    SecurityContextHolder.clearContext();
  }

  @AfterEach
  public void tearDown() {
    SecurityContextHolder.clearContext();
  }

  static class UnsecuredEntity {}

  @EntitySecurity(permitAll = true)
  static class PublicEntity {}

  @EntitySecurity(
      readRoles = {RoleConstant.ROLE_USER, RoleConstant.ROLE_ADMIN},
      writeRoles = {RoleConstant.ROLE_ADMIN},
      deleteRoles = {RoleConstant.ROLE_SUPER_ADMIN}
  )
  static class SecuredOrderEntity {}

  @Test
  @DisplayName("evaluateSecurity: Bo via check when entity not has @EntitySecurity or permitAll = true")
  public void evaluateSecurity_UnsecuredOrPublicEntity_AllowsAccess() {
    assertThatCode(() -> securityEvaluatorHelper.evaluateSecurity(
        UnsecuredEntity.class,
        CommonConstant.METHOD_GET_PAGE
    )).doesNotThrowAnyException();

    assertThatCode(() -> securityEvaluatorHelper.evaluateSecurity(
        PublicEntity.class,
        CommonConstant.METHOD_DELETE_BY_ID
    )).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("evaluateSecurity: Nem UnauthorizedBusinessException when chua authenticate truy cap entity security")
  public void evaluateSecurity_Unauthenticated_ThrowsUnauthorizedException() {
    assertThatThrownBy(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_GET_PAGE
    )).isInstanceOf(UnauthorizedBusinessException.class);

    final AnonymousAuthenticationToken anonymousToken = new AnonymousAuthenticationToken(
        "key",
        "anonymousUser",
        List.of(new SimpleGrantedAuthority(RoleConstant.ROLE_ANONYMOUS))
    );
    SecurityContextHolder.getContext().setAuthentication(anonymousToken);

    assertThatThrownBy(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_GET_PAGE
    )).isInstanceOf(UnauthorizedBusinessException.class);
  }

  @Test
  @DisplayName("evaluateSecurity: Nem AccessDeniedBusinessException when user thieu role request")
  public void evaluateSecurity_MissingRole_ThrowsAccessDeniedException() {
    final UsernamePasswordAuthenticationToken userAuth = new UsernamePasswordAuthenticationToken(
        "user1",
        null,
        List.of(new SimpleGrantedAuthority(RoleConstant.ROLE_USER))
    );
    SecurityContextHolder.getContext().setAuthentication(userAuth);

    // ROLE_USER is allowed for READ
    assertThatCode(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_GET_PAGE
    )).doesNotThrowAnyException();

    // ROLE_USER is NOT allowed for WRITE
    assertThatThrownBy(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_CREATE
    )).isInstanceOf(AccessDeniedBusinessException.class);

    // ROLE_USER is NOT allowed for DELETE
    assertThatThrownBy(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_DELETE_BY_ID
    )).isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("evaluateSecurity: allows truy cap when user has fully role valid")
  public void evaluateSecurity_WithSufficientRole_AllowsAccess() {
    final UsernamePasswordAuthenticationToken superAdminAuth = new UsernamePasswordAuthenticationToken(
        "superadmin",
        null,
        List.of(new SimpleGrantedAuthority(RoleConstant.ROLE_SUPER_ADMIN))
    );
    SecurityContextHolder.getContext().setAuthentication(superAdminAuth);

    assertThatCode(() -> securityEvaluatorHelper.evaluateSecurity(
        SecuredOrderEntity.class,
        CommonConstant.METHOD_DELETE_BY_ID
    )).doesNotThrowAnyException();
  }
}

