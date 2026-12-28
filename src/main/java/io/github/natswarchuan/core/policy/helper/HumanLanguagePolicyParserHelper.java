package io.github.natswarchuan.core.policy.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import io.github.natswarchuan.common.util.HumanLanguagePolicyTextUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Natural Language Policy Parser Helper.
 * Translates human-readable English business policy statements into strongly-typed executable definitions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class HumanLanguagePolicyParserHelper {

  /**
   * Parses an annotated {@link HumanPolicy} into a strongly-typed {@link HumanPolicyDefinitionDto}.
   *
   * @param entityClass target entity class
   * @param annotation policy annotation
   * @return parsed policy definition
   */
  public HumanPolicyDefinitionDto parsePolicy(
      final Class<?> entityClass, final HumanPolicy annotation) {
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        CommonConstant.STR_PARSE_POLICY,
        entityClass.getSimpleName());
    final String entityName = entityClass.getSimpleName();
    final HumanPolicyDefinitionDto dto = HumanPolicyDefinitionDto.builder()
        .entityName(entityName)
        .stateFieldName(resolveTargetStateField(entityClass, annotation.stateField()))
        .initialState(extractInitialState(annotation.lifecycle()))
        .allowedTransitions(extractTransitions(annotation.lifecycle()))
        .deletableStates(extractDeletableStates(annotation.lifecycle()))
        .readRoles(extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_READ_FOR, PolicyConstant.KEYWORD_CAN_READ))
        .writeRoles(extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_WRITE_FOR, PolicyConstant.KEYWORD_CAN_WRITE))
        .deleteRoles(extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_DELETE_FOR, PolicyConstant.KEYWORD_CAN_DELETE))
        .fieldMasks(extractMaskingPolicies(annotation.masking()))
        .build();
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, CommonConstant.STR_PARSE_POLICY, entityName);
    return dto;
  }

  /**
   * Resolves the target state field name from entity or defaults to common naming.
   *
   * @param entityClass entity class
   * @param explicitField explicitly configured field name
   * @return verified field name
   */
  public String resolveTargetStateField(final Class<?> entityClass, final String explicitField) {
    if (Objects.isNull(explicitField)) {
      return CommonConstant.FIELD_STATUS;
    }
    final String trimmed = explicitField.trim();
    if (!trimmed.isEmpty()) {
      return trimmed;
    }
    return CommonConstant.FIELD_STATUS;
  }

  /**
   * Extracts initial state from a natural language sentence.
   *
   * @param lifecycleText natural language lifecycle text
   * @return initial state string
   */
  public String extractInitialState(final String lifecycleText) {
    if (Objects.isNull(lifecycleText)) {
      return CommonConstant.STATUS_ACTIVE;
    }
    final String lower = lifecycleText.toLowerCase(Locale.ROOT);
    int startIndex = lower.indexOf(PolicyConstant.KEYWORD_STARTS_AT);
    int offset = PolicyConstant.KEYWORD_STARTS_AT.length();
    if (startIndex < CommonConstant.ZERO) {
      startIndex = lower.indexOf(PolicyConstant.KEYWORD_STARTS_WITH);
      offset = PolicyConstant.KEYWORD_STARTS_WITH.length();
    }
    if (startIndex < CommonConstant.ZERO) {
      return CommonConstant.STATUS_ACTIVE;
    }
    final String remainder = lifecycleText.substring(startIndex + offset).trim();
    final String[] tokens = remainder.split(PolicyConstant.REGEX_TOKEN_DELIMITER);
    if (tokens.length == CommonConstant.ZERO) {
      return CommonConstant.STATUS_ACTIVE;
    }
    return HumanLanguagePolicyTextUtil.cleanToken(tokens[CommonConstant.ZERO]);
  }

  /**
   * Extracts state transition mappings from natural language text.
   *
   * @param lifecycleText natural language lifecycle text
   * @return map of source state to allowed target states
   */
  public Map<String, Set<String>> extractTransitions(final String lifecycleText) {
    if (Objects.isNull(lifecycleText)) {
      return Collections.emptyMap();
    }
    final Map<String, Set<String>> transitions = new HashMap<>();
    for (final String sentence : lifecycleText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER)) {
      parseSingleTransitionSentence(sentence, transitions);
    }
    return transitions;
  }

  /**
   * Parses a single transition statement into the transition map.
   *
   * @param sentence natural language sentence
   * @param transitions target map
   */
  public void parseSingleTransitionSentence(
      final String sentence, final Map<String, Set<String>> transitions) {
    HumanLanguagePolicyTextUtil.parseSingleTransitionSentence(sentence, transitions);
  }

  /**
   * Extracts states in which deletion is permitted from natural language.
   *
   * @param lifecycleText natural language lifecycle text
   * @return set of deletable states
   */
  public Set<String> extractDeletableStates(final String lifecycleText) {
    if (Objects.isNull(lifecycleText)) {
      return Collections.emptySet();
    }
    final String lower = lifecycleText.toLowerCase(Locale.ROOT);
    int deleteIndex = lower.indexOf(PolicyConstant.KEYWORD_ALLOW_DELETION_ONLY);
    int offset = PolicyConstant.KEYWORD_ALLOW_DELETION_ONLY.length();
    if (deleteIndex < CommonConstant.ZERO) {
      deleteIndex = lower.indexOf(PolicyConstant.KEYWORD_CAN_ONLY_BE_DELETED);
      offset = PolicyConstant.KEYWORD_CAN_ONLY_BE_DELETED.length();
    }
    if (deleteIndex < CommonConstant.ZERO) {
      deleteIndex = lower.indexOf(PolicyConstant.KEYWORD_CAN_DELETE_ONLY);
      offset = PolicyConstant.KEYWORD_CAN_DELETE_ONLY.length();
    }
    if (deleteIndex < CommonConstant.ZERO) {
      return Collections.emptySet();
    }
    final String remainder = lifecycleText.substring(deleteIndex + offset).trim();
    final String targetSentence =
        remainder.split(PolicyConstant.REGEX_SENTENCE_DELIMITER)[CommonConstant.ZERO];
    final Set<String> result = new HashSet<>();
    for (final String token : targetSentence.split(CommonConstant.STR_S)) {
      HumanLanguagePolicyTextUtil.addDeletableStateTokenIfValid(result, token);
    }
    return result;
  }

  /**
   * Extracts authorized security roles for a given operation from natural language text.
   *
   * @param securityText security policy text
   * @param keyword primary keyword
   * @param altKeyword alternate keyword
   * @return normalized roles
   */
  public Set<String> extractRolesForOperation(
      final String securityText, final String keyword, final String altKeyword) {
    if (Objects.isNull(securityText)) {
      return Collections.emptySet();
    }
    final Set<String> roles = new HashSet<>();
    for (final String sentence : securityText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER)) {
      HumanLanguagePolicyTextUtil.collectRolesFromSentence(
          TextAndScannerContextDto.builder()
              .text(sentence)
              .keyword(keyword)
              .altKeyword(altKeyword)
              .roles(roles)
              .build());
    }
    return roles;
  }

  /**
   * Extracts attribute-level masking policies from natural language text.
   *
   * @param maskingText masking policy text
   * @return map of field name to mask policy DTO
   */
  public Map<String, HumanFieldMaskPolicyDto> extractMaskingPolicies(final String maskingText) {
    if (Objects.isNull(maskingText)) {
      return Collections.emptyMap();
    }
    final Map<String, HumanFieldMaskPolicyDto> masks = new HashMap<>();
    for (final String sentence : maskingText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER)) {
      parseSingleMaskingSentence(sentence, masks);
    }
    return masks;
  }

  /**
   * Parses a single masking statement into the field masks map.
   *
   * @param sentence natural language sentence
   * @param masks target map
   */
  public void parseSingleMaskingSentence(
      final String sentence, final Map<String, HumanFieldMaskPolicyDto> masks) {
    HumanLanguagePolicyTextUtil.parseSingleMaskingSentence(sentence, masks);
  }

  /**
   * Checks whether a parsed token represents a valid role identifier rather than a stopword.
   *
   * @param token cleaned token
   * @return true if valid role token
   */
  public boolean isValidRoleToken(final String token) {
    return HumanLanguagePolicyTextUtil.isValidRoleToken(token);
  }

  /**
   * Generates a comprehensive human-readable summary of the active policy definition.
   *
   * @param definition policy definition
   * @return human-readable summary DTO
   */
  public HumanPolicySummaryDto generateHumanReadableSummary(
      final HumanPolicyDefinitionDto definition) {
    return HumanLanguagePolicyTextUtil.generateHumanReadableSummary(definition);
  }

  /**
   * Cleans punctuation and whitespace from a string token.
   *
   * @param token raw token
   * @return cleaned alphanumeric uppercase or identifier token
   */
  public String cleanToken(final String token) {
    return HumanLanguagePolicyTextUtil.cleanToken(token);
  }

  /**
   * Normalizes role name to standard Spring Security convention (e.g. USER -> ROLE_USER).
   *
   * @param rawRole input role name
   * @return normalized role
   */
  public String normalizeRoleName(final String rawRole) {
    return HumanLanguagePolicyTextUtil.normalizeRoleName(rawRole);
  }
}
