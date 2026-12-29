package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.SecurityConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Secure-by-Default route exposure decisions in {@link
 * SecurityExposurePolicyBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
class SecurityExposurePolicyBridgeTest {

  @Test
  @DisplayName("Should forbid reflective instantiation of bridge utility class")
  void shouldForbidUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<SecurityExposurePolicyBridge> ctor =
        SecurityExposurePolicyBridge.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should omit /system/** from public paths when Studio is disabled")
  void shouldLockSystemStudioRouteWhenDisabled() {
    final String[] lockedPaths = SecurityExposurePolicyBridge.resolvePublicPaths(false);
    assertThat(lockedPaths)
        .doesNotContain(SecurityConstant.PATH_SYSTEM_ALL)
        .contains(SecurityConstant.PATH_API_V1_ALL, SecurityConstant.PATH_SWAGGER_UI);
  }

  @Test
  @DisplayName("Should include /system/** in public paths only when Studio is explicitly enabled")
  void shouldExposeSystemStudioRouteWhenEnabled() {
    final String[] openPaths = SecurityExposurePolicyBridge.resolvePublicPaths(true);
    assertThat(openPaths)
        .contains(SecurityConstant.PATH_SYSTEM_ALL, SecurityConstant.PATH_API_V1_ALL);
  }

  @Test
  @DisplayName("Should default resolveStudioEnabled securely to false when HttpSecurity is null")
  void shouldDefaultStudioEnabledToFalseOnNullHttpSecurity() {
    assertThat(SecurityExposurePolicyBridge.resolveStudioEnabled(null)).isFalse();
  }

  @Test
  @DisplayName(
      "Should default resolveRequireAuthenticatedApiPaths fail-closed to true when HttpSecurity is null")
  void shouldDefaultRequireAuthenticatedApiPathsToTrueOnNullHttpSecurity() {
    assertThat(SecurityExposurePolicyBridge.resolveRequireAuthenticatedApiPaths(null)).isTrue();
  }
}
