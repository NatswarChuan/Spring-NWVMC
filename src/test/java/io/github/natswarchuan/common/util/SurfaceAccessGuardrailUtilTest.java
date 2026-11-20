package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.SecurityExposurePolicyBridge;
import io.github.natswarchuan.core.resilience.controller.CircuitBreakerTelemetryApiController;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.customization.controller.CustomizerTelemetryApiController;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.module.studio.controller.DevEjectionController;
import io.github.natswarchuan.module.studio.controller.DevStudioController;
import io.github.natswarchuan.module.studio.helper.ControllerEjectionHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests verifying Stage 3 Secure-by-Default Studio/Telemetry RBAC and production exposure.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SurfaceAccessGuardrailUtilTest {

  @AfterEach
  public void tearDownSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should expose only /actuator/health and hide /system/** in production mode")
  public void testResolvePublicPaths_ProductionMode_ExcludesWildcardActuatorAndSystem() {
    final String[] prodPaths = SecurityExposurePolicyBridge.resolvePublicPaths(false);

    assertThat(prodPaths).contains(SecurityConstant.PATH_ACTUATOR_HEALTH);
    assertThat(prodPaths)
        .doesNotContain(SecurityConstant.PATH_ACTUATOR_ALL, SecurityConstant.PATH_SYSTEM_ALL);
  }

  @Test
  @DisplayName("Should return 404 on DevStudioController and DevEjectionController when studio disabled")
  public void testStudioEndpoints_DisabledInProd_Throw404() {
    final ControllerToApiProperties prodProps = new ControllerToApiProperties();
    prodProps.getStudio().setEnabled(false);

    final DevStudioController studioController =
        new DevStudioController(
            Mockito.mock(DevStudioHtmlBuilderHelper.class),
            Mockito.mock(DevStudioRegistryHelper.class),
            prodProps);
    final DevEjectionController ejectionController =
        new DevEjectionController(Mockito.mock(ControllerEjectionHelper.class), prodProps);

    assertThatThrownBy(studioController::renderDevStudio)
        .isInstanceOf(BaseBusinessException.class)
        .extracting("statusCode")
        .isEqualTo(404);
    assertThatThrownBy(() -> ejectionController.ejectControllerCode("Product"))
        .isInstanceOf(BaseBusinessException.class)
        .extracting("statusCode")
        .isEqualTo(404);
  }

  @Test
  @DisplayName("Should enforce 401/403 and allow ROLE_ADMIN on telemetry controllers in prod")
  public void testTelemetryControllers_ProdMode_EnforcesAdminRbac() {
    final ControllerToApiProperties prodProps = new ControllerToApiProperties();
    prodProps.getStudio().setEnabled(false);

    final SpringEcosystemCustomizerRegistryHelper customizerHelper =
        Mockito.mock(SpringEcosystemCustomizerRegistryHelper.class);
    Mockito.when(customizerHelper.getSummary())
        .thenReturn(CustomizerRegistrySummaryDto.builder().totalCustomizerCount(2).build());
    final DeclarativeCircuitBreakerHelper cbHelper =
        Mockito.mock(DeclarativeCircuitBreakerHelper.class);
    Mockito.when(cbHelper.getAllCircuitBreakerStatuses()).thenReturn(Collections.emptyList());

    final CustomizerTelemetryApiController customizerCtrl =
        new CustomizerTelemetryApiController(customizerHelper, prodProps);
    final CircuitBreakerTelemetryApiController cbCtrl =
        new CircuitBreakerTelemetryApiController(cbHelper, prodProps);

    assertThatThrownBy(customizerCtrl::getCustomizersTelemetry)
        .isInstanceOf(UnauthorizedBusinessException.class);
    assertThatThrownBy(cbCtrl::getCircuitBreakersTelemetry)
        .isInstanceOf(UnauthorizedBusinessException.class);

    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "regularUser", "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    assertThatThrownBy(customizerCtrl::getCustomizersTelemetry)
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(cbCtrl::getCircuitBreakersTelemetry)
        .isInstanceOf(AccessDeniedBusinessException.class);

    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "opsAdmin", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    assertThat(customizerCtrl.getCustomizersTelemetry().getData().getTotalCustomizerCount())
        .isEqualTo(2);
    assertThat(cbCtrl.getCircuitBreakersTelemetry().getData()).isEmpty();
  }
}
