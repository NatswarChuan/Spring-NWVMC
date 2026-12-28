package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure stateless text parsing, token normalization, and summary formatting utility for
 * human-language policy expressions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class HumanLanguagePolicyTextUtil {

  private HumanLanguagePolicyTextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Parses a single transition statement into the allowed transitions map.
   *
   * @param sentence natural language sentence
   * @param transitions target state transition map
   */
  public static void parseSingleTransitionSentence(
      final String sentence, final Map<String, Set<String>> transitions) {
    final String trimmedSentence = sentence.trim();
    final String lower = trimmedSentence.toLowerCase(Locale.ROOT);
    final int fromIndex = lower.indexOf(PolicyConstant.KEYWORD_FROM);
    if (fromIndex < CommonConstant.ZERO) {
      return;
    }
    final int[] keywordSlice = resolveTransitionKeywordSlice(lower);
    if (keywordSlice.length == CommonConstant.ZERO) {
      return;
    }
    final int transitionKeywordIndex = keywordSlice[CommonConstant.ZERO];
    final int keywordLength = keywordSlice[CommonConstant.ONE];
    final int fromOffset = fromIndex + PolicyConstant.KEYWORD_FROM.length();
    final String fromState =
        cleanToken(trimmedSentence.substring(fromOffset, transitionKeywordIndex).trim());
    final String toPart =
        trimmedSentence.substring(transitionKeywordIndex + keywordLength).trim();
    final Set<String> targetStates =
        transitions.computeIfAbsent(fromState, k -> new HashSet<>());
    for (final String token : toPart.split(CommonConstant.STR_S)) {
      addTransitionTargetIfValid(targetStates, token);
    }
  }

  /**
   * Finds the index and character length of the first transition keyword present in a sentence.
   *
   * @param lower lowercase sentence text
   * @return two-element array {@code [index, length]} or empty array if absent
   */
  public static int[] resolveTransitionKeywordSlice(final String lower) {
    int idx = lower.indexOf(PolicyConstant.KEYWORD_CAN_TRANSITION_TO);
    if (idx >= CommonConstant.ZERO) {
      return new int[] {idx, PolicyConstant.KEYWORD_CAN_TRANSITION_TO.length()};
    }
    idx = lower.indexOf(PolicyConstant.KEYWORD_CAN_MOVE_TO);
    if (idx >= CommonConstant.ZERO) {
      return new int[] {idx, PolicyConstant.KEYWORD_CAN_MOVE_TO.length()};
    }
    idx = lower.indexOf(PolicyConstant.KEYWORD_MOVE_TO);
    if (idx >= CommonConstant.ZERO) {
      return new int[] {idx, PolicyConstant.KEYWORD_MOVE_TO.length()};
    }
    return new int[CommonConstant.ZERO];
  }

  /**
   * Adds a cleaned transition target token when it is not an English connector stopword.
   *
   * @param targetStates destination state set
   * @param rawToken raw token candidate
   */
  public static void addTransitionTargetIfValid(
      final Set<String> targetStates, final String rawToken) {
    final String cleaned = cleanToken(rawToken);
    if (cleaned.isEmpty()) {
      return;
    }
    if (cleaned.equalsIgnoreCase(CommonConstant.STR_OR)) {
      return;
    }
    if (cleaned.equalsIgnoreCase(CommonConstant.STR_AND)) {
      return;
    }
    if (cleaned.equalsIgnoreCase(CommonConstant.STR_TO)) {
      return;
    }
    targetStates.add(cleaned);
  }

  /**
   * Adds a cleaned deletable-state token when it is not an English connector stopword.
   *
   * @param result destination deletable states set
   * @param rawToken raw token candidate
   */
  public static void addDeletableStateTokenIfValid(
      final Set<String> result, final String rawToken) {
    final String cleaned = cleanToken(rawToken);
    if (cleaned.isEmpty()) {
      return;
    }
    if (cleaned.equalsIgnoreCase(CommonConstant.STR_OR)) {
      return;
    }
    if (cleaned.equalsIgnoreCase(CommonConstant.STR_AND)) {
      return;
    }
    result.add(cleaned);
  }

  /**
   * Extracts role identifiers from a sentence matching a security keyword or fallback keyword.
   *
   * @param ctx text scanning context holding sentence, keywords, and target role set
   */
  public static void collectRolesFromSentence(final TextAndScannerContextDto ctx) {
    final String sentence = ctx.getText();
    final String keyword = ctx.getKeyword();
    final String altKeyword = ctx.getAltKeyword();
    final String lower = sentence.toLowerCase(Locale.ROOT).trim();
    int index = lower.indexOf(keyword);
    int length = keyword.length();
    if (index < CommonConstant.ZERO) {
      index = lower.indexOf(altKeyword);
      length = altKeyword.length();
    }
    if (index < CommonConstant.ZERO) {
      return;
    }
    final String rolePart = sentence.substring(index + length).trim();
    for (final String token : rolePart.split(PolicyConstant.REGEX_TOKEN_DELIMITER)) {
      final String cleaned = cleanToken(token);
      if (isValidRoleToken(cleaned)) {
        ctx.getRoles().add(normalizeRoleName(cleaned));
      }
    }
  }

  /** Parses a single field-masking or nullifying statement into the target mask map. */
  public static void parseSingleMaskingSentence(
      final String sentence, final Map<String, HumanFieldMaskPolicyDto> masks) {
    HumanLanguagePolicyMaskUtil.parseSingleMaskingSentence(sentence, masks);
  }

  /** Checks whether a lowercase sentence begins with nullify, mask, or hide directives. */
  public static boolean isMaskingOrNullifyStatement(final String lowerSentence) {
    return HumanLanguagePolicyMaskUtil.isMaskingOrNullifyStatement(lowerSentence);
  }

  /** Strips optional negation prefix from a role token and appends it when valid. */
  public static void collectMaskRoleToken(final String rawInput, final Set<String> roles) {
    HumanLanguagePolicyMaskUtil.collectMaskRoleToken(rawInput, roles);
  }

  /** Removes leading {@code non-} or {@code non} prefix case-insensitively. */
  public static String stripNegationPrefix(final String token) {
    return HumanLanguagePolicyMaskUtil.stripNegationPrefix(token);
  }

  /**
   * Checks whether a parsed token represents a valid role identifier rather than a stopword.
   *
   * @param token cleaned token
   * @return {@code true} if valid role token
   */
  public static boolean isValidRoleToken(final String token) {
    if (token.isEmpty()) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_FOR)) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_FROM)) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_WITH_2)) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_AND)) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_OR)) {
      return false;
    }
    if (token.equalsIgnoreCase(CommonConstant.STR_ASTERISKS)) {
      return false;
    }
    if (isStopwordToken(token)) {
      return false;
    }
    return !token.equalsIgnoreCase(CommonConstant.STR_REGULAR);
  }

  /** Rejects common English filler words parsed out of human-language security sentences. */
  public static boolean isStopwordToken(final String token) {
    final String lower = token.toLowerCase(Locale.ROOT);
    if (Objects.equals(lower, PolicyConstant.STOPWORD_ONLY)) {
      return true;
    }
    if (Objects.equals(lower, PolicyConstant.STOPWORD_THE)) {
      return true;
    }
    if (Objects.equals(lower, PolicyConstant.STOPWORD_BY)) {
      return true;
    }
    return Objects.equals(lower, PolicyConstant.STOPWORD_USERS);
  }

  /**
   * Builds a human-readable summary DTO from a compiled policy definition.
   *
   * @param definition compiled policy definition
   * @return summary DTO
   */
  public static HumanPolicySummaryDto generateHumanReadableSummary(
      final HumanPolicyDefinitionDto definition) {
    return HumanLanguagePolicySummaryUtil.generateHumanReadableSummary(definition);
  }

  /**
   * Strips punctuation and surrounding whitespace from a policy token.
   *
   * @param token raw token text
   * @return cleaned token text
   */
  public static String cleanToken(final String token) {
    if (Objects.isNull(token)) {
      return CommonConstant.EMPTY_STRING;
    }
    return token.replaceAll(CommonConstant.STR_A_Z_A_Z0_9, CommonConstant.EMPTY_STRING).trim();
  }

  /**
   * Normalizes a role name to standard uppercase {@code ROLE_} format.
   *
   * @param rawRole raw role token
   * @return normalized Spring Security role string
   */
  public static String normalizeRoleName(final String rawRole) {
    final String upper = rawRole.toUpperCase(Locale.ROOT);
    if (upper.startsWith(PolicyConstant.ROLE_PREFIX)) {
      return upper;
    }
    return PolicyConstant.ROLE_PREFIX + upper;
  }
}
