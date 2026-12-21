package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.DevStudioProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/**
 * Unit tests verifying startup Fail-Fast diagnostics, ephemeral CSPRNG secret rotation, and
 * Secure-by-Default surface gating in {@link StartupDiagnosticsUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
class StartupDiagnosticsUtilTest {

  @Test
  @DisplayName("Should forbid reflective instantiation of StartupDiagnosticsUtil")
  void shouldForbidUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<StartupDiagnosticsUtil> ctor =
        StartupDiagnosticsUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should fail fast when defaultPageSize exceeds maxPageSize")
  void shouldFailFastWhenPageSizesInvalid() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.setDefaultPageSize(200);
    props.setMaxPageSize(50);

    assertThatThrownBy(() -> StartupDiagnosticsUtil.validateAndHardenProperties(props))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining(SecurityConstant.MSG_INVALID_PAGE_SIZE);
  }

  @Test
  @DisplayName("Should fail fast when configured JWT secret is shorter than 32 UTF-8 bytes")
  void shouldFailFastOnWeakJwtSecret() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setJwtSecret("too-short-secret");

    assertThatThrownBy(() -> StartupDiagnosticsUtil.validateAndHardenProperties(props))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining(SecurityConstant.MSG_WEAK_JWT_SECRET);
  }

  @Test
  @DisplayName("Should fail fast when configured JWT secret is null or blank")
  void shouldFailFastOnNullJwtSecret() {
    final SecurityPolicyProperties security = new SecurityPolicyProperties();
    security.setJwtSecret(null);

    assertThatThrownBy(() -> StartupDiagnosticsUtil.assertJwtSecretEntropy(security))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  @DisplayName("Should rotate default JWT secret with CSPRNG ephemeral key in production non-demo mode")
  void shouldRotateDefaultJwtSecretInNonDemoMode() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getStudio().setDemoTokenEndpointEnabled(false);

    StartupDiagnosticsUtil.validateAndHardenProperties(props);

    final String hardenedSecret = props.getSecurity().getJwtSecret();
    assertThat(hardenedSecret)
        .isNotEqualTo(SecurityConstant.DEFAULT_JWT_SECRET)
        .isNotBlank();
    assertThat(hardenedSecret.getBytes(StandardCharsets.UTF_8).length).isGreaterThanOrEqualTo(64);
  }

  @Test
  @DisplayName("Should preserve explicit >= 32-byte secret and default secret in demo mode")
  void shouldPreserveCustomSecretAndDemoModeSecret() {
    final ControllerToApiProperties customProps = new ControllerToApiProperties();
    final String customSecret = "Enterprise-Production-Explicit-Secret-Key-At-Least-32-Bytes!";
    customProps.getSecurity().setJwtSecret(customSecret);
    StartupDiagnosticsUtil.validateAndHardenProperties(customProps);
    assertThat(customProps.getSecurity().getJwtSecret()).isEqualTo(customSecret);

    final ControllerToApiProperties demoProps = new ControllerToApiProperties();
    demoProps.getStudio().setDemoTokenEndpointEnabled(true);
    StartupDiagnosticsUtil.validateAndHardenProperties(demoProps);
    assertThat(demoProps.getSecurity().getJwtSecret())
        .isEqualTo(SecurityConstant.DEFAULT_JWT_SECRET);
  }

  @Test
  @DisplayName("Should fail fast when entity class violates @Id compliance contract")
  void shouldFailFastOnNonCompliantEntity() {
    final DeveloperFriendlyDiagnosticsHelper helper = new DeveloperFriendlyDiagnosticsHelper();

    assertThatThrownBy(() -> StartupDiagnosticsUtil.assertEntityCompliant(String.class, helper))
        .isInstanceOf(InvalidConfigurationException.class);

    assertThatCode(() -> StartupDiagnosticsUtil.assertEntityCompliant(String.class, null))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should enforce opaque 404 when Studio or demo token endpoint is disabled")
  void shouldEnforceOpaque404WhenDisabled() {
    final ControllerToApiProperties disabledProps = new ControllerToApiProperties();
    assertThatThrownBy(() -> StartupDiagnosticsUtil.assertStudioEnabled(disabledProps))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex -> {
              final BaseBusinessException biz = (BaseBusinessException) ex;
              assertThat(biz.getHttpStatus()).isEqualTo(StandardHttpStatus.NOT_FOUND);
              assertThat(biz.getErrorCode()).isEqualTo(I18nContextConstant.KEY_ERR_CONTAINER_404);
            });

    assertThatThrownBy(() -> StartupDiagnosticsUtil.assertDemoTokenEndpointEnabled(disabledProps))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex -> {
              final BaseBusinessException biz = (BaseBusinessException) ex;
              assertThat(biz.getHttpStatus()).isEqualTo(StandardHttpStatus.NOT_FOUND);
              assertThat(biz.getErrorCode()).isEqualTo(I18nContextConstant.KEY_ERR_CONTAINER_404);
            });

    final DevStudioProperties enabledStudio = new DevStudioProperties();
    enabledStudio.setEnabled(true);
    enabledStudio.setDemoTokenEndpointEnabled(true);
    disabledProps.setStudio(enabledStudio);

    assertThatCode(() -> StartupDiagnosticsUtil.assertStudioEnabled(disabledProps))
        .doesNotThrowAnyException();
    assertThatCode(() -> StartupDiagnosticsUtil.assertDemoTokenEndpointEnabled(disabledProps))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should emit Logback warning events for permissive security defaults and ephemeral JWT rotation")
  void shouldEmitLogbackWarningsForPermissiveDefaultsAndEphemeralSecret() {
    final Logger logger = (Logger) LoggerFactory.getLogger(StartupDiagnosticsUtil.class);
    final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      final ControllerToApiProperties props = new ControllerToApiProperties();
      props.getSecurity().setEnabled(true);
      props.getSecurity().setDefaultDenyUnannotatedEntities(false);
      props.getStudio().setDemoTokenEndpointEnabled(false);

      StartupDiagnosticsUtil.validateAndHardenProperties(props);

      assertThat(appender.list)
          .extracting(ILoggingEvent::getFormattedMessage)
          .anyMatch(msg -> msg.contains("ephemeral") || msg.contains("CSPRNG") || msg.contains("JWT"))
          .anyMatch(msg -> msg.contains(SecurityConstant.STR_DEFAULT_DENY_UNANNOTATED));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
