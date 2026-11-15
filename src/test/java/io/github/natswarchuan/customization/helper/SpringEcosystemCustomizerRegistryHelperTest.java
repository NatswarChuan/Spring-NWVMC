package io.github.natswarchuan.customization.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.customization.customizer.ArchitectureExtensionCustomizer;
import io.github.natswarchuan.customization.customizer.SpringCloudCustomizer;
import io.github.natswarchuan.customization.customizer.SpringCoreCustomizer;
import io.github.natswarchuan.customization.customizer.DataAccessCustomizer;
import io.github.natswarchuan.customization.dto.ArchitectureCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CloudCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CoreCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.dto.DataCustomizerContextDto;
import io.github.natswarchuan.customization.dto.MessagingCustomizerContextDto;
import io.github.natswarchuan.customization.dto.PlatformAiCustomizerContextDto;
import io.github.natswarchuan.customization.dto.SecurityCustomizerContextDto;
import io.github.natswarchuan.customization.customizer.MessagingIntegrationCustomizer;
import io.github.natswarchuan.customization.customizer.PlatformAiCustomizer;
import io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer;
import java.util.List;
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
    final SpringCoreCustomizer coreCustomizer = mock(SpringCoreCustomizer.class);
    final PlatformAiCustomizer platformAiCustomizer = mock(PlatformAiCustomizer.class);
    final SecurityIdentityCustomizer securityCustomizer = mock(SecurityIdentityCustomizer.class);
    final DataAccessCustomizer dataCustomizer = mock(DataAccessCustomizer.class);
    final SpringCloudCustomizer cloudCustomizer = mock(SpringCloudCustomizer.class);
    final MessagingIntegrationCustomizer messagingCustomizer = mock(MessagingIntegrationCustomizer.class);
    final ArchitectureExtensionCustomizer architectureCustomizer = mock(ArchitectureExtensionCustomizer.class);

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

    verify(coreCustomizer).customizeCoreContext(any());
    verify(platformAiCustomizer).customizePlatformAiContext(any());
    verify(securityCustomizer).customizeSecurityIdentityContext(any());
    verify(dataCustomizer).customizeDataAccessContext(any());
    verify(cloudCustomizer).customizeCloudContext(any());
    verify(messagingCustomizer).customizeMessagingContext(any());
    verify(architectureCustomizer).customizeArchitectureContext(any());
  }
}
