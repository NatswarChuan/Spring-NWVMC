package io.github.natswarchuan.core.policy.helper;


import io.github.natswarchuan.config.properties.HumanPolicyConfigurationProperties;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Central runtime registry for Human-Language Business Policies.
 * Caches and resolves declarative business policies across all domain entities.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class HumanPolicyRegistryHelper {

  private final HumanLanguagePolicyParserHelper parserHelper;
  private final HumanPolicyConfigurationProperties configProperties;
  private final Map<Class<?>, HumanPolicyDefinitionDto> policyCache = new ConcurrentHashMap<>();

  /**
   * Registers a fully parsed policy definition for an entity class.
   *
   * @param entityClass target entity class
   * @param definition policy definition
   */
  public void registerPolicy(final Class<?> entityClass, final HumanPolicyDefinitionDto definition) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_REGISTER_POLICY, entityClass.getSimpleName());
    policyCache.put(entityClass, definition);
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, CommonConstant.STR_REGISTER_POLICY, entityClass.getSimpleName());
  }

  /**
   * Resolves the active policy definition for an entity, scanning annotations and application properties.
   *
   * @param entityClass target entity class
   * @return optional policy definition
   */
  public Optional<HumanPolicyDefinitionDto> resolvePolicy(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return Optional.empty();
    }
    final HumanPolicyDefinitionDto existing = policyCache.get(entityClass);
    if (Objects.nonNull(existing)) {
      return Optional.of(existing);
    }

    final HumanPolicy annotation = entityClass.getAnnotation(HumanPolicy.class);
    final io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto yamlEntry =
        findYamlPolicyEntry(entityClass);
    if (Objects.isNull(annotation)) {
      return resolveYamlOnlyPolicy(entityClass, yamlEntry);
    }
    final HumanPolicyDefinitionDto fromAnnotation = parserHelper.parsePolicy(entityClass, annotation);
    if (Objects.isNull(yamlEntry)) {
      policyCache.put(entityClass, fromAnnotation);
      return Optional.of(fromAnnotation);
    }
    final HumanPolicyDefinitionDto merged =
        mergeAnnotationAndYaml(fromAnnotation, parseFromConfigEntry(entityClass, yamlEntry), yamlEntry);
    policyCache.put(entityClass, merged);
    return Optional.of(merged);
  }

  /** Resolves and caches a YAML-only policy definition when no annotation is declared. */
  public Optional<HumanPolicyDefinitionDto> resolveYamlOnlyPolicy(
      final Class<?> entityClass,
      final io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto yamlEntry) {
    if (Objects.isNull(yamlEntry)) {
      return Optional.empty();
    }
    final HumanPolicyDefinitionDto parsedFromConfig = parseFromConfigEntry(entityClass, yamlEntry);
    policyCache.put(entityClass, parsedFromConfig);
    return Optional.of(parsedFromConfig);
  }

  /** Looks up optional YAML policy entry matching {@code entityClass} simple name. */
  public io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto findYamlPolicyEntry(
      final Class<?> entityClass) {
    if (Objects.isNull(configProperties)) {
      return null;
    }
    final Map<String, io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto> policies =
        configProperties.getHumanPolicies();
    if (Objects.isNull(policies)) {
      return null;
    }
    return policies.get(entityClass.getSimpleName());
  }

  /** Merges annotation baseline with YAML overrides taking precedence for non-blank sections. */
  public HumanPolicyDefinitionDto mergeAnnotationAndYaml(
      final HumanPolicyDefinitionDto base,
      final HumanPolicyDefinitionDto yaml,
      final io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto rawYaml) {
    final HumanPolicyDefinitionDto.HumanPolicyDefinitionDtoBuilder builder = base.toBuilder();
    if (hasNonBlankText(rawYaml.getStateField())) {
      builder.stateFieldName(yaml.getStateFieldName());
    }
    if (hasNonBlankText(rawYaml.getLifecycle())) {
      builder.initialState(yaml.getInitialState())
          .allowedTransitions(yaml.getAllowedTransitions())
          .deletableStates(yaml.getDeletableStates());
    }
    if (hasNonBlankText(rawYaml.getSecurity())) {
      builder.readRoles(yaml.getReadRoles())
          .writeRoles(yaml.getWriteRoles())
          .deleteRoles(yaml.getDeleteRoles());
    }
    if (hasNonBlankText(rawYaml.getMasking())) {
      builder.fieldMasks(yaml.getFieldMasks());
    }
    return builder.build();
  }

  /** Returns {@code true} when {@code text} is non-null and non-blank. */
  public boolean hasNonBlankText(final String text) {
    if (Objects.isNull(text)) {
      return false;
    }
    return !text.isBlank();
  }

  /**
   * Parses a policy definition from an external configuration properties entry.
   *
   * @param entityClass target entity class
   * @param entry configuration properties entry
   * @return compiled policy definition
   */
  public HumanPolicyDefinitionDto parseFromConfigEntry(
      final Class<?> entityClass,
      final io.github.natswarchuan.common.dto.HumanEntityPolicyEntryDto entry) {
    final String initial = parserHelper.extractInitialState(entry.getLifecycle());
    final Map<String, Set<String>> transitions = parserHelper.extractTransitions(entry.getLifecycle());
    final Set<String> deletable = parserHelper.extractDeletableStates(entry.getLifecycle());
    final Set<String> readRoles = parserHelper.extractRolesForOperation(entry.getSecurity(), PolicyConstant.KEYWORD_ALLOW_READ_FOR, PolicyConstant.KEYWORD_CAN_READ);
    final Set<String> writeRoles = parserHelper.extractRolesForOperation(entry.getSecurity(), PolicyConstant.KEYWORD_ALLOW_WRITE_FOR, PolicyConstant.KEYWORD_CAN_WRITE);
    final Set<String> deleteRoles = parserHelper.extractRolesForOperation(entry.getSecurity(), PolicyConstant.KEYWORD_ALLOW_DELETE_FOR, PolicyConstant.KEYWORD_CAN_DELETE);
    final Map<String, HumanFieldMaskPolicyDto> masks = parserHelper.extractMaskingPolicies(entry.getMasking());

    return HumanPolicyDefinitionDto.builder()
        .entityName(entityClass.getSimpleName())
        .stateFieldName(parserHelper.resolveTargetStateField(entityClass, entry.getStateField()))
        .initialState(initial)
        .allowedTransitions(transitions)
        .deletableStates(deletable)
        .readRoles(readRoles)
        .writeRoles(writeRoles)
        .deleteRoles(deleteRoles)
        .fieldMasks(masks)
        .build();
  }

  /**
   * Checks whether an entity is governed by a declarative human policy.
   *
   * @param entityClass target entity class
   * @return true if policy is present
   */
  public boolean hasPolicy(final Class<?> entityClass) {
    return resolvePolicy(entityClass).isPresent();
  }

  /**
   * Validates if a state transition is allowed under human policy rules.
   *
   * @param entityClass target entity class
   * @param oldState current state
   * @param newState destination state
   * @return true if permitted
   */
  public boolean isTransitionPermitted(
      final Class<?> entityClass,
      final String oldState,
      final String newState) {
    final Optional<HumanPolicyDefinitionDto> opt = resolvePolicy(entityClass);
    if (opt.isEmpty()) {
      return true;
    }
    final Map<String, Set<String>> transitions = opt.get().getAllowedTransitions();
    if (transitions.isEmpty()) {
      return true;
    }
    final Set<String> allowedTargets = transitions.get(oldState);
    if (Objects.isNull(allowedTargets)) {
      return false;
    }
    return allowedTargets.contains(newState);
  }

  /**
   * Validates if entity deletion is allowed in the current state.
   *
   * @param entityClass target entity class
   * @param currentState current entity status
   * @return true if deletable
   */
  public boolean isDeletionPermitted(final Class<?> entityClass, final String currentState) {
    final Optional<HumanPolicyDefinitionDto> opt = resolvePolicy(entityClass);
    if (opt.isEmpty()) {
      return true;
    }
    final Set<String> deletable = opt.get().getDeletableStates();
    if (deletable.isEmpty()) {
      return true;
    }
    return deletable.contains(currentState);
  }

  /**
   * Retrieves the initial state specified in the entity's human policy.
   *
   * @param entityClass target entity class
   * @return initial state string
   */
  public String resolveInitialState(final Class<?> entityClass) {
    final Optional<HumanPolicyDefinitionDto> opt = resolvePolicy(entityClass);
    if (opt.isEmpty()) {
      return CommonConstant.STATUS_ACTIVE;
    }
    return opt.get().getInitialState();
  }

  /**
   * Resolves field masking policy for a specific entity attribute.
   *
   * @param entityClass target entity class
   * @param fieldName attribute name
   * @return optional masking policy DTO
   */
  public Optional<HumanFieldMaskPolicyDto> resolveFieldMask(
      final Class<?> entityClass,
      final String fieldName) {
    final Optional<HumanPolicyDefinitionDto> opt = resolvePolicy(entityClass);
    if (opt.isEmpty()) {
      return Optional.empty();
    }
    final HumanFieldMaskPolicyDto mask = opt.get().getFieldMasks().get(fieldName);
    if (Objects.isNull(mask)) {
      return Optional.empty();
    }
    return Optional.of(mask);
  }

  /**
   * Generates a human-readable summary of the active policy for an entity.
   *
   * @param entityClass target entity class
   * @return policy summary DTO
   */
  public HumanPolicySummaryDto getPolicySummary(final Class<?> entityClass) {
    final Optional<HumanPolicyDefinitionDto> opt = resolvePolicy(entityClass);
    if (opt.isPresent()) {
      return parserHelper.generateHumanReadableSummary(opt.get());
    }
    return HumanPolicySummaryDto.builder()
        .entityName(entityClass.getSimpleName())
        .lifecycleSummary(CommonConstant.STR_DEFAULT_ENTERPRISE_CRUD_LIFECYCLE_AC)
        .securitySummary(CommonConstant.STR_STANDARD_RBAC_GOVERNANCE)
        .dataPrivacySummary(CommonConstant.STR_STANDARD_DATA_PRIVACY)
        .activeRuleDescriptions(Collections.singletonList(CommonConstant.STR_NO_CUSTOM_HUMAN_POLICY_DECLARED))
        .build();
  }
}
