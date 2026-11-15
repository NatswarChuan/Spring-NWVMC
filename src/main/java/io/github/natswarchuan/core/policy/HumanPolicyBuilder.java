package io.github.natswarchuan.core.policy;


import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Fluent Human-Readable Business Policy Builder.
 * Enables software engineers to declare complex lifecycle workflows, security rules,
 * and data masking policies in intuitive, human-like language syntax.
 *
 * @param <E> entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class HumanPolicyBuilder<E> {

  private final Class<E> entityClass;
  private String stateFieldName = CommonConstant.FIELD_STATUS;
  private String initialState = CommonConstant.STATUS_ACTIVE;
  private final Map<String, Set<String>> allowedTransitions = new HashMap<>();
  private final Set<String> deletableStates = new HashSet<>();
  private final Set<String> readRoles = new HashSet<>();
  private final Set<String> writeRoles = new HashSet<>();
  private final Set<String> deleteRoles = new HashSet<>();
  private final Map<String, HumanFieldMaskPolicyDto> fieldMasks = new HashMap<>();

  private String currentStateScope;

  /**
   * Constructs a new policy builder for the target entity class.
   *
   * @param entityClass target entity class
   */
  public HumanPolicyBuilder(final Class<E> entityClass) {
    this.entityClass = entityClass;
  }

  /**
   * Sets the target status field name.
   *
   * @param fieldName state field name
   * @return builder instance
   */
  public HumanPolicyBuilder<E> stateField(final String fieldName) {
    this.stateFieldName = fieldName;
    return this;
  }

  /**
   * Specifies the initial lifecycle state for new entities in plain human terminology.
   *
   * @param state initial state
   * @return builder instance
   */
  public HumanPolicyBuilder<E> startsAt(final String state) {
    this.initialState = state;
    return this;
  }

  /**
   * Scopes subsequent transition declarations to begin from this source state.
   *
   * @param state origin state
   * @return builder instance
   */
  public HumanPolicyBuilder<E> whenStateIs(final String state) {
    this.currentStateScope = state;
    return this;
  }

  /**
   * Declares permitted target states from the current scoped state in plain English.
   *
   * @param targetStates allowed destination states
   * @return builder instance
   */
  public HumanPolicyBuilder<E> allowMovingTo(final String... targetStates) {
    if (Objects.nonNull(this.currentStateScope)) {
      final Set<String> set = this.allowedTransitions.computeIfAbsent(this.currentStateScope, k -> new HashSet<>());
      set.addAll(Arrays.asList(targetStates));
    }
    return this;
  }

  /**
   * Declares state transition from source to destination states in a single fluent statement.
   *
   * @param fromState source state
   * @param toStates destination states
   * @return builder instance
   */
  public HumanPolicyBuilder<E> transitionFrom(final String fromState, final String... toStates) {
    final Set<String> set = this.allowedTransitions.computeIfAbsent(fromState, k -> new HashSet<>());
    set.addAll(Arrays.asList(toStates));
    return this;
  }

  /**
   * Specifies the only states in which an entity is allowed to be deleted.
   *
   * @param states deletable states
   * @return builder instance
   */
  public HumanPolicyBuilder<E> allowDeletionOnlyWhenStateIs(final String... states) {
    this.deletableStates.addAll(Arrays.asList(states));
    return this;
  }

  /**
   * Grants viewing / reading permissions to the specified roles in plain English.
   *
   * @param roles authorized roles
   * @return builder instance
   */
  public HumanPolicyBuilder<E> allowViewingByRoles(final String... roles) {
    this.readRoles.addAll(Arrays.asList(roles));
    return this;
  }

  /**
   * Grants modification / write permissions to the specified roles in plain English.
   *
   * @param roles authorized roles
   * @return builder instance
   */
  public HumanPolicyBuilder<E> allowModificationsByRoles(final String... roles) {
    this.writeRoles.addAll(Arrays.asList(roles));
    return this;
  }

  /**
   * Grants deletion permissions to the specified roles in plain English.
   *
   * @param roles authorized roles
   * @return builder instance
   */
  public HumanPolicyBuilder<E> allowDeletionByRoles(final String... roles) {
    this.deleteRoles.addAll(Arrays.asList(roles));
    return this;
  }

  /**
   * Protects a sensitive field by masking its value for the specified viewing roles.
   *
   * @param fieldName attribute name
   * @param authorizedViewRoles roles permitted to see unmasked raw data
   * @return builder instance
   */
  public HumanPolicyBuilder<E> maskField(final String fieldName, final String... authorizedViewRoles) {
    final HumanFieldMaskPolicyDto dto = HumanFieldMaskPolicyDto.builder()
        .fieldName(fieldName)
        .viewRoles(new HashSet<>(Arrays.asList(authorizedViewRoles)))
        .maskPattern(PolicyConstant.DEFAULT_MASK_PATTERN)
        .nullifyInsteadOfMask(false)
        .build();
    this.fieldMasks.put(fieldName, dto);
    return this;
  }

  /**
   * Protects a sensitive field by setting it to null for unauthorized viewing roles.
   *
   * @param fieldName attribute name
   * @param authorizedViewRoles roles permitted to see unmasked raw data
   * @return builder instance
   */
  public HumanPolicyBuilder<E> nullifyField(final String fieldName, final String... authorizedViewRoles) {
    final HumanFieldMaskPolicyDto dto = HumanFieldMaskPolicyDto.builder()
        .fieldName(fieldName)
        .viewRoles(new HashSet<>(Arrays.asList(authorizedViewRoles)))
        .maskPattern(PolicyConstant.DEFAULT_MASK_PATTERN)
        .nullifyInsteadOfMask(true)
        .build();
    this.fieldMasks.put(fieldName, dto);
    return this;
  }

  /**
   * Builds the policy definition DTO.
   *
   * @return compiled policy definition
   */
  public HumanPolicyDefinitionDto build() {
    return HumanPolicyDefinitionDto.builder()
        .entityName(this.entityClass.getSimpleName())
        .stateFieldName(this.stateFieldName)
        .initialState(this.initialState)
        .allowedTransitions(this.allowedTransitions)
        .deletableStates(this.deletableStates)
        .readRoles(this.readRoles)
        .writeRoles(this.writeRoles)
        .deleteRoles(this.deleteRoles)
        .fieldMasks(this.fieldMasks)
        .build();
  }

  /**
   * Builds and immediately registers this policy into the framework runtime registry.
   *
   * @param registry central policy registry
   * @return compiled policy definition
   */
  public HumanPolicyDefinitionDto buildAndRegister(final HumanPolicyRegistryHelper registry) {
    final HumanPolicyDefinitionDto dto = build();
    registry.registerPolicy(this.entityClass, dto);
    return dto;
  }
}

