package io.github.natswarchuan.core.policy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.core.annotation.HumanPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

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
      final Class<?> entityClass,
      final HumanPolicy annotation) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, "parsePolicy", entityClass.getSimpleName());

    final String entityName = entityClass.getSimpleName();
    final String stateFieldName = resolveTargetStateField(entityClass, annotation.stateField());

    final String initial = extractInitialState(annotation.lifecycle());
    final Map<String, Set<String>> transitions = extractTransitions(annotation.lifecycle());
    final Set<String> deletableStates = extractDeletableStates(annotation.lifecycle());

    final Set<String> readRoles = extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_READ_FOR, PolicyConstant.KEYWORD_CAN_READ);
    final Set<String> writeRoles = extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_WRITE_FOR, PolicyConstant.KEYWORD_CAN_WRITE);
    final Set<String> deleteRoles = extractRolesForOperation(annotation.security(), PolicyConstant.KEYWORD_ALLOW_DELETE_FOR, PolicyConstant.KEYWORD_CAN_DELETE);

    final Map<String, HumanFieldMaskPolicyDto> masks = extractMaskingPolicies(annotation.masking());

    final HumanPolicyDefinitionDto dto = HumanPolicyDefinitionDto.builder()
        .entityName(entityName)
        .stateFieldName(stateFieldName)
        .initialState(initial)
        .allowedTransitions(transitions)
        .deletableStates(deletableStates)
        .readRoles(readRoles)
        .writeRoles(writeRoles)
        .deleteRoles(deleteRoles)
        .fieldMasks(masks)
        .build();

    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, "parsePolicy", entityName);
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
    if (Objects.nonNull(explicitField)) {
      if (!explicitField.trim().isEmpty()) {
        return explicitField.trim();
      }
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
    return cleanToken(tokens[CommonConstant.ZERO]);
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
    final String[] sentences = lifecycleText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER);

    for (final String sentence : sentences) {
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
      final String sentence,
      final Map<String, Set<String>> transitions) {
    final String trimmedSentence = sentence.trim();
    final String lower = trimmedSentence.toLowerCase(Locale.ROOT);
    final int fromIndex = lower.indexOf(PolicyConstant.KEYWORD_FROM);
    if (fromIndex < CommonConstant.ZERO) {
      return;
    }

    int transitionKeywordIndex = lower.indexOf(PolicyConstant.KEYWORD_CAN_TRANSITION_TO);
    int keywordLength = PolicyConstant.KEYWORD_CAN_TRANSITION_TO.length();
    if (transitionKeywordIndex < CommonConstant.ZERO) {
      transitionKeywordIndex = lower.indexOf(PolicyConstant.KEYWORD_CAN_MOVE_TO);
      keywordLength = PolicyConstant.KEYWORD_CAN_MOVE_TO.length();
    }
    if (transitionKeywordIndex < CommonConstant.ZERO) {
      transitionKeywordIndex = lower.indexOf(PolicyConstant.KEYWORD_MOVE_TO);
      keywordLength = PolicyConstant.KEYWORD_MOVE_TO.length();
    }
    if (transitionKeywordIndex < CommonConstant.ZERO) {
      return;
    }

    final int fromOffset = fromIndex + PolicyConstant.KEYWORD_FROM.length();
    final String fromPart = trimmedSentence.substring(fromOffset, transitionKeywordIndex).trim();
    final String fromState = cleanToken(fromPart);

    final String toPart = trimmedSentence.substring(transitionKeywordIndex + keywordLength).trim();
    final String[] targetTokens = toPart.split("[,\\s]+");
    final Set<String> targetStates = transitions.computeIfAbsent(fromState, k -> new HashSet<>());

    for (final String token : targetTokens) {
      final String cleaned = cleanToken(token);
      if (!cleaned.isEmpty()) {
        if (!cleaned.equalsIgnoreCase("or")) {
          if (!cleaned.equalsIgnoreCase("and")) {
            if (!cleaned.equalsIgnoreCase("to")) {
              targetStates.add(cleaned);
            }
          }
        }
      }
    }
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
    final String[] sentences = remainder.split(PolicyConstant.REGEX_SENTENCE_DELIMITER);
    final String targetSentence = sentences[CommonConstant.ZERO];
    final String[] tokens = targetSentence.split("[,\\s]+");
    final Set<String> result = new HashSet<>();
    for (final String token : tokens) {
      final String cleaned = cleanToken(token);
      if (!cleaned.isEmpty()) {
        if (!cleaned.equalsIgnoreCase("or")) {
          if (!cleaned.equalsIgnoreCase("and")) {
            result.add(cleaned);
          }
        }
      }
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
      final String securityText,
      final String keyword,
      final String altKeyword) {
    if (Objects.isNull(securityText)) {
      return Collections.emptySet();
    }
    final Set<String> roles = new HashSet<>();
    final String[] sentences = securityText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER);

    for (final String sentence : sentences) {
      final String lower = sentence.toLowerCase(Locale.ROOT).trim();
      int index = lower.indexOf(keyword);
      int length = keyword.length();
      if (index < CommonConstant.ZERO) {
        index = lower.indexOf(altKeyword);
        length = altKeyword.length();
      }
      if (index >= CommonConstant.ZERO) {
        final String rolePart = sentence.substring(index + length).trim();
        final String[] tokens = rolePart.split(PolicyConstant.REGEX_TOKEN_DELIMITER);
        for (final String token : tokens) {
          final String cleaned = cleanToken(token);
          if (!cleaned.isEmpty()) {
            roles.add(normalizeRoleName(cleaned));
          }
        }
      }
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
    final String[] sentences = maskingText.split(PolicyConstant.REGEX_SENTENCE_DELIMITER);

    for (final String sentence : sentences) {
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
      final String sentence,
      final Map<String, HumanFieldMaskPolicyDto> masks) {
    final String trimmedSentence = sentence.trim();
    final String lower = trimmedSentence.toLowerCase(Locale.ROOT);
    boolean isNullify = lower.startsWith(PolicyConstant.KEYWORD_NULLIFY);
    boolean isMask = lower.startsWith(PolicyConstant.KEYWORD_MASK) || lower.startsWith(PolicyConstant.KEYWORD_HIDE);

    if (!isNullify) {
      if (!isMask) {
        return;
      }
    }

    final String[] tokens = trimmedSentence.split("\\s+");
    if (tokens.length < 2) {
      return;
    }
    final String fieldName = cleanToken(tokens[1]);
    final Set<String> roles = new HashSet<>();
    for (int i = 2; i < tokens.length; i++) {
      String rawToken = tokens[i].trim();
      final String lowerToken = rawToken.toLowerCase(Locale.ROOT);
      if (lowerToken.startsWith("non-")) {
        rawToken = rawToken.substring(4);
      } else if (lowerToken.startsWith("non")) {
        rawToken = rawToken.substring(3);
      }
      final String token = cleanToken(rawToken);
      if (isValidRoleToken(token)) {
        roles.add(normalizeRoleName(token));
      }
    }

    final HumanFieldMaskPolicyDto maskDto = HumanFieldMaskPolicyDto.builder()
        .fieldName(fieldName)
        .viewRoles(roles)
        .maskPattern(PolicyConstant.DEFAULT_MASK_PATTERN)
        .nullifyInsteadOfMask(isNullify)
        .build();

    masks.put(fieldName, maskDto);
  }

  /**
   * Checks whether a parsed token represents a valid role identifier rather than a stopword.
   *
   * @param token cleaned token
   * @return true if valid role token
   */
  public boolean isValidRoleToken(final String token) {
    if (token.isEmpty()) {
      return false;
    }
    if (token.equalsIgnoreCase("for")) {
      return false;
    }
    if (token.equalsIgnoreCase("from")) {
      return false;
    }
    if (token.equalsIgnoreCase("with")) {
      return false;
    }
    if (token.equalsIgnoreCase("asterisks")) {
      return false;
    }
    return !token.equalsIgnoreCase("regular");
  }

  /**
   * Generates a comprehensive human-readable summary of the active policy definition.
   *
   * @param definition policy definition
   * @return human-readable summary DTO
   */
  public HumanPolicySummaryDto generateHumanReadableSummary(final HumanPolicyDefinitionDto definition) {
    final List<String> descriptions = new ArrayList<>();

    final StringBuilder lifecycleSummary = new StringBuilder();
    lifecycleSummary.append("Entity lifecycle commences in '").append(definition.getInitialState()).append("'. ");
    for (final Map.Entry<String, Set<String>> entry : definition.getAllowedTransitions().entrySet()) {
      lifecycleSummary.append("From '").append(entry.getKey()).append("', allowed transitions are ").append(entry.getValue()).append(". ");
    }
    if (!definition.getDeletableStates().isEmpty()) {
      lifecycleSummary.append("Deletion is strictly restricted to states: ").append(definition.getDeletableStates()).append(".");
    }
    descriptions.add(lifecycleSummary.toString());

    final StringBuilder securitySummary = new StringBuilder();
    securitySummary.append("Read access authorized for roles: ").append(definition.getReadRoles()).append(". ");
    securitySummary.append("Write/Update authorized for: ").append(definition.getWriteRoles()).append(". ");
    securitySummary.append("Deletion authorized for: ").append(definition.getDeleteRoles()).append(".");
    descriptions.add(securitySummary.toString());

    final StringBuilder dataPrivacySummary = new StringBuilder();
    if (definition.getFieldMasks().isEmpty()) {
      dataPrivacySummary.append("No sensitive field data masking configured.");
    } else {
      for (final Map.Entry<String, HumanFieldMaskPolicyDto> entry : definition.getFieldMasks().entrySet()) {
        dataPrivacySummary.append("Attribute '").append(entry.getKey()).append("' is protected for roles ").append(entry.getValue().getViewRoles()).append(". ");
      }
    }
    descriptions.add(dataPrivacySummary.toString());

    return HumanPolicySummaryDto.builder()
        .entityName(definition.getEntityName())
        .lifecycleSummary(lifecycleSummary.toString())
        .securitySummary(securitySummary.toString())
        .dataPrivacySummary(dataPrivacySummary.toString())
        .activeRuleDescriptions(descriptions)
        .build();
  }

  /**
   * Cleans punctuation and whitespace from a string token.
   *
   * @param token raw token
   * @return cleaned alphanumeric uppercase or identifier token
   */
  public String cleanToken(final String token) {
    if (Objects.isNull(token)) {
      return CommonConstant.EMPTY_STRING;
    }
    return token.replaceAll("[^a-zA-Z0-9_]", CommonConstant.EMPTY_STRING).trim();
  }

  /**
   * Normalizes role name to standard Spring Security convention (e.g. USER -> ROLE_USER).
   *
   * @param rawRole input role name
   * @return normalized role
   */
  public String normalizeRoleName(final String rawRole) {
    final String upper = rawRole.toUpperCase(Locale.ROOT);
    if (upper.startsWith(PolicyConstant.ROLE_PREFIX)) {
      return upper;
    }
    return PolicyConstant.ROLE_PREFIX + upper;
  }
}

