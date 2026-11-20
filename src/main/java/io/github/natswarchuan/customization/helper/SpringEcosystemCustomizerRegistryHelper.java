package io.github.natswarchuan.customization.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.customization.customizer.ArchitectureExtensionCustomizer;
import io.github.natswarchuan.customization.customizer.SpringCloudCustomizer;
import io.github.natswarchuan.customization.constant.CustomizerGroupConstant;
import io.github.natswarchuan.customization.customizer.SpringCoreCustomizer;
import io.github.natswarchuan.customization.customizer.DataAccessCustomizer;
import io.github.natswarchuan.customization.dto.ArchitectureCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CloudCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CoreCustomizerContextDto;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.dto.DataCustomizerContextDto;
import io.github.natswarchuan.customization.dto.MessagingCustomizerContextDto;
import io.github.natswarchuan.customization.dto.PlatformAiCustomizerContextDto;
import io.github.natswarchuan.customization.dto.SecurityAuthorizationRequestDto;
import io.github.natswarchuan.customization.dto.SecurityCustomizerContextDto;
import io.github.natswarchuan.customization.customizer.MessagingIntegrationCustomizer;
import io.github.natswarchuan.customization.customizer.PlatformAiCustomizer;
import io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Enterprise Composite Registry managing and dispatching customizers across all 7 Spring Ecosystem Groups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class SpringEcosystemCustomizerRegistryHelper {

  private final List<SpringCoreCustomizer> coreCustomizers;
  private final List<PlatformAiCustomizer> platformAiCustomizers;
  private final List<SecurityIdentityCustomizer> securityCustomizers;
  private final List<DataAccessCustomizer> dataCustomizers;
  private final List<SpringCloudCustomizer> cloudCustomizers;
  private final List<MessagingIntegrationCustomizer> messagingCustomizers;
  private final List<ArchitectureExtensionCustomizer> architectureCustomizers;

  /**
   * Constructs the registry with autowired customizers from the Spring context.
   *
   * @param coreCustomizers Group 1 customizers
   * @param platformAiCustomizers Group 2 customizers
   * @param securityCustomizers Group 3 customizers
   * @param dataCustomizers Group 4 customizers
   * @param cloudCustomizers Group 5 customizers
   * @param messagingCustomizers Group 6 customizers
   * @param architectureCustomizers Group 7 customizers
   */
  public SpringEcosystemCustomizerRegistryHelper(
      final List<SpringCoreCustomizer> coreCustomizers,
      final List<PlatformAiCustomizer> platformAiCustomizers,
      final List<SecurityIdentityCustomizer> securityCustomizers,
      final List<DataAccessCustomizer> dataCustomizers,
      final List<SpringCloudCustomizer> cloudCustomizers,
      final List<MessagingIntegrationCustomizer> messagingCustomizers,
      final List<ArchitectureExtensionCustomizer> architectureCustomizers) {

    this.coreCustomizers = resolveSafeList(coreCustomizers);
    this.platformAiCustomizers = resolveSafeList(platformAiCustomizers);
    this.securityCustomizers = resolveSafeList(securityCustomizers);
    this.dataCustomizers = resolveSafeList(dataCustomizers);
    this.cloudCustomizers = resolveSafeList(cloudCustomizers);
    this.messagingCustomizers = resolveSafeList(messagingCustomizers);
    this.architectureCustomizers = resolveSafeList(architectureCustomizers);

    log.info(
        CustomizerGroupConstant.LOG_REGISTRY_INIT,
        this.coreCustomizers.size(),
        this.platformAiCustomizers.size(),
        this.securityCustomizers.size(),
        this.dataCustomizers.size(),
        this.cloudCustomizers.size(),
        this.messagingCustomizers.size(),
        this.architectureCustomizers.size());
  }

  /**
   * Returns an unmodifiable safe list if the input is null.
   *
   * @param <T> element type
   * @param inputList candidate list
   * @return safe immutable list
   */
  public <T> List<T> resolveSafeList(final List<T> inputList) {
    if (Objects.isNull(inputList)) {
      return Collections.emptyList();
    }
    return Collections.unmodifiableList(inputList);
  }

  /**
   * Dispatches context customization to all registered Group 1 customizers.
   *
   * @param contextDto core customization context
   */
  public void applyCoreCustomizers(final CoreCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_1_CORE);
    for (final SpringCoreCustomizer customizer : coreCustomizers) {
      customizer.customizeCoreContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_1_CORE, coreCustomizers.size());
  }

  /**
   * Dispatches context customization to all registered Group 2 customizers.
   *
   * @param contextDto platform and AI customization context
   */
  public void applyPlatformAiCustomizers(final PlatformAiCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_2_PLATFORM_AI);
    for (final PlatformAiCustomizer customizer : platformAiCustomizers) {
      customizer.customizePlatformAiContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_2_PLATFORM_AI, platformAiCustomizers.size());
  }

  /**
   * Dispatches context customization to all registered Group 3 customizers.
   *
   * @param contextDto security and identity customization context
   */
  public void applySecurityCustomizers(final SecurityCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_3_SECURITY);
    for (final SecurityIdentityCustomizer customizer : securityCustomizers) {
      customizer.customizeSecurityIdentityContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_3_SECURITY, securityCustomizers.size());
  }

  /**
   * Invokes registered {@link SecurityIdentityCustomizer#customizeSecurityFilterChain(Object)}
   * hooks on the host {@code HttpSecurity} builder prior to chain compilation.
   *
   * @param http host Spring Security {@code HttpSecurity} builder
   * @throws Exception if any customizer raises a security configuration exception
   */
  public void applySecurityFilterCustomizers(final Object http) throws Exception {
    if (Objects.isNull(http)) {
      return;
    }
    if (securityCustomizers.isEmpty()) {
      return;
    }
    log.info(CustomizerGroupConstant.LOG_FILTER_CHAIN_CUSTOMIZE_START, securityCustomizers.size());
    for (final SecurityIdentityCustomizer customizer : securityCustomizers) {
      customizer.customizeSecurityFilterChain(http);
    }
  }

  /**
   * Passes subject authorities sequentially through registered {@link SecurityIdentityCustomizer}
   * augmenters.
   *
   * @param subject authenticated principal subject
   * @param baseAuthorities authorities resolved from JWT claims and database RBAC
   * @return augmented immutable authority set
   */
  public Set<String> augmentSubjectAuthorities(
      final String subject, final Set<String> baseAuthorities) {
    final Set<String> working = new LinkedHashSet<>();
    if (Objects.nonNull(baseAuthorities)) {
      working.addAll(baseAuthorities);
    }
    for (final SecurityIdentityCustomizer customizer : securityCustomizers) {
      final Set<String> updated = customizer.augmentSubjectAuthorities(subject, working);
      if (Objects.nonNull(updated)) {
        working.addAll(updated);
      }
    }
    return Collections.unmodifiableSet(working);
  }

  /**
   * Queries registered {@link SecurityIdentityCustomizer} voters; explicit deny takes precedence.
   *
   * @param requestDto authorization evaluation context
   * @return {@code Boolean.FALSE} on explicit deny, {@code Boolean.TRUE} on grant, or {@code null}
   *     when all voters abstain
   */
  public Boolean evaluateCustomAuthorization(final SecurityAuthorizationRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      return null;
    }
    Boolean decision = null;
    for (final SecurityIdentityCustomizer customizer : securityCustomizers) {
      final Boolean vote = customizer.evaluateCustomAuthorization(requestDto);
      if (Boolean.FALSE.equals(vote)) {
        return Boolean.FALSE;
      }
      if (Boolean.TRUE.equals(vote)) {
        decision = Boolean.TRUE;
      }
    }
    return decision;
  }

  /**
   * Dispatches context customization to all registered Group 4 customizers.
   *
   * @param contextDto data access customization context
   */
  public void applyDataAccessCustomizers(final DataCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_4_DATA);
    for (final DataAccessCustomizer customizer : dataCustomizers) {
      customizer.customizeDataAccessContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_4_DATA, dataCustomizers.size());
  }

  /**
   * Dispatches context customization to all registered Group 5 customizers.
   *
   * @param contextDto cloud customization context
   */
  public void applyCloudCustomizers(final CloudCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_5_CLOUD);
    for (final SpringCloudCustomizer customizer : cloudCustomizers) {
      customizer.customizeCloudContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_5_CLOUD, cloudCustomizers.size());
  }

  /**
   * Dispatches context customization to all registered Group 6 customizers.
   *
   * @param contextDto messaging customization context
   */
  public void applyMessagingCustomizers(final MessagingCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_6_MESSAGING);
    for (final MessagingIntegrationCustomizer customizer : messagingCustomizers) {
      customizer.customizeMessagingContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_6_MESSAGING, messagingCustomizers.size());
  }

  /**
   * Dispatches context customization to all registered Group 7 customizers.
   *
   * @param contextDto architecture customization context
   */
  public void applyArchitectureCustomizers(final ArchitectureCustomizerContextDto contextDto) {
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START, CustomizerGroupConstant.GROUP_7_ARCHITECTURE);
    for (final ArchitectureExtensionCustomizer customizer : architectureCustomizers) {
      customizer.customizeArchitectureContext(contextDto);
    }
    log.info(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH, CustomizerGroupConstant.GROUP_7_ARCHITECTURE, architectureCustomizers.size());
  }

  /**
   * Aggregates and returns diagnostic counts for all 7 customization groups.
   *
   * @return summary diagnostic DTO
   */
  public CustomizerRegistrySummaryDto getSummary() {
    final int total = coreCustomizers.size() + platformAiCustomizers.size()
        + securityCustomizers.size() + dataCustomizers.size()
        + cloudCustomizers.size() + messagingCustomizers.size()
        + architectureCustomizers.size();

    return CustomizerRegistrySummaryDto.builder()
        .coreCustomizerCount(coreCustomizers.size())
        .platformAiCustomizerCount(platformAiCustomizers.size())
        .securityCustomizerCount(securityCustomizers.size())
        .dataCustomizerCount(dataCustomizers.size())
        .cloudCustomizerCount(cloudCustomizers.size())
        .messagingCustomizerCount(messagingCustomizers.size())
        .architectureCustomizerCount(architectureCustomizers.size())
        .totalCustomizerCount(total)
        .build();
  }
}

