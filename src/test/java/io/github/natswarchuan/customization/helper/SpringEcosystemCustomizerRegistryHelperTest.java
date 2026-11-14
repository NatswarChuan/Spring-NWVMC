package io.github.natswarchuan.customization.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.customization.architecture.ArchitectureExtensionCustomizer;
import io.github.natswarchuan.customization.cloud.SpringCloudCustomizer;
import io.github.natswarchuan.customization.core.SpringCoreCustomizer;
import io.github.natswarchuan.customization.data.DataAccessCustomizer;
import io.github.natswarchuan.customization.dto.ArchitectureCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CloudCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CoreCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.dto.DataCustomizerContextDto;
import io.github.natswarchuan.customization.dto.MessagingCustomizerContextDto;
import io.github.natswarchuan.customization.dto.PlatformAiCustomizerContextDto;
import io.github.natswarchuan.customization.dto.SecurityCustomizerContextDto;
import io.github.natswarchuan.customization.messaging.MessagingIntegrationCustomizer;
import io.github.natswarchuan.customization.platform.PlatformAiCustomizer;
import io.github.natswarchuan.customization.security.SecurityIdentityCustomizer;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link SpringEcosystemCustomizerRegistryHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class SpringEcosystemCustomizerRegistryHelperTest {

  @Test
  @DisplayName("Should handle null customizer lists gracefully with 0 counts")
  void shouldHandleNullCustomizerListsGracefully() {
    final SpringEcosystemCustomizerRegistryHelper registry = new SpringEcosystemCustomizerRegistryHelper(
        null, null, null, null, null, null, null
    );

    final CustomizerRegistrySummaryDto summary = registry.getSummary();
    assertThat(summary.getTotalCustomizerCount()).isZero();
    assertThat(summary.getCoreCustomizerCount()).isZero();
    assertThat(summary.getPlatformAiCustomizerCount()).isZero();
    assertThat(summary.getSecurityCustomizerCount()).isZero();
    assertThat(summary.getDataCustomizerCount()).isZero();
    assertThat(summary.getCloudCustomizerCount()).isZero();
    assertThat(summary.getMessagingCustomizerCount()).isZero();
    assertThat(summary.getArchitectureCustomizerCount()).isZero();
  }

  @Test
  @DisplayName("Should invoke all 7 customization groups cleanly")
  void shouldInvokeAll7CustomizationGroupsCleanly() {
    final AtomicBoolean coreInvoked = new AtomicBoolean(false);
    final AtomicBoolean platformAiInvoked = new AtomicBoolean(false);
    final AtomicBoolean securityInvoked = new AtomicBoolean(false);
    final AtomicBoolean dataInvoked = new AtomicBoolean(false);
    final AtomicBoolean cloudInvoked = new AtomicBoolean(false);
    final AtomicBoolean messagingInvoked = new AtomicBoolean(false);
    final AtomicBoolean architectureInvoked = new AtomicBoolean(false);

    final SpringCoreCustomizer coreCustomizer = new SpringCoreCustomizer() {
      @Override
      public void customizeCoreContext(final CoreCustomizerContextDto contextDto) {
        coreInvoked.set(true);
      }
    };

    final PlatformAiCustomizer platformAiCustomizer = new PlatformAiCustomizer() {
      @Override
      public void customizePlatformAiContext(final PlatformAiCustomizerContextDto contextDto) {
        platformAiInvoked.set(true);
      }
    };

    final SecurityIdentityCustomizer securityCustomizer = new SecurityIdentityCustomizer() {
      @Override
      public void customizeSecurityIdentityContext(final SecurityCustomizerContextDto contextDto) {
        securityInvoked.set(true);
      }
    };

    final DataAccessCustomizer dataCustomizer = new DataAccessCustomizer() {
      @Override
      public void customizeDataAccessContext(final DataCustomizerContextDto contextDto) {
        dataInvoked.set(true);
      }
    };

    final SpringCloudCustomizer cloudCustomizer = new SpringCloudCustomizer() {
      @Override
      public void customizeCloudContext(final CloudCustomizerContextDto contextDto) {
        cloudInvoked.set(true);
      }
    };

    final MessagingIntegrationCustomizer messagingCustomizer = new MessagingIntegrationCustomizer() {
      @Override
      public void customizeMessagingContext(final MessagingCustomizerContextDto contextDto) {
        messagingInvoked.set(true);
      }
    };

    final ArchitectureExtensionCustomizer architectureCustomizer = new ArchitectureExtensionCustomizer() {
      @Override
      public void customizeArchitectureContext(final ArchitectureCustomizerContextDto contextDto) {
        architectureInvoked.set(true);
      }
    };

    final SpringEcosystemCustomizerRegistryHelper registry = new SpringEcosystemCustomizerRegistryHelper(
        List.of(coreCustomizer),
        List.of(platformAiCustomizer),
        List.of(securityCustomizer),
        List.of(dataCustomizer),
        List.of(cloudCustomizer),
        List.of(messagingCustomizer),
        List.of(architectureCustomizer)
    );

    assertThat(registry.getSummary().getTotalCustomizerCount()).isEqualTo(7);

    registry.applyCoreCustomizers(CoreCustomizerContextDto.builder().build());
    registry.applyPlatformAiCustomizers(PlatformAiCustomizerContextDto.builder().build());
    registry.applySecurityCustomizers(SecurityCustomizerContextDto.builder().build());
    registry.applyDataAccessCustomizers(DataCustomizerContextDto.builder().build());
    registry.applyCloudCustomizers(CloudCustomizerContextDto.builder().build());
    registry.applyMessagingCustomizers(MessagingCustomizerContextDto.builder().build());
    registry.applyArchitectureCustomizers(ArchitectureCustomizerContextDto.builder().build());

    assertThat(coreInvoked.get()).isTrue();
    assertThat(platformAiInvoked.get()).isTrue();
    assertThat(securityInvoked.get()).isTrue();
    assertThat(dataInvoked.get()).isTrue();
    assertThat(cloudInvoked.get()).isTrue();
    assertThat(messagingInvoked.get()).isTrue();
    assertThat(architectureInvoked.get()).isTrue();
  }
}

