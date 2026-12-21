package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.HumanFieldMaskPolicyDto;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure stateless utility parsing human-language masking/nullify clauses and role negation tokens.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class HumanLanguagePolicyMaskUtil {

  private HumanLanguagePolicyMaskUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Parses a single field-masking or nullifying statement into the target mask map. */
  public static void parseSingleMaskingSentence(
      final String sentence, final Map<String, HumanFieldMaskPolicyDto> masks) {
    final String trimmedSentence = sentence.trim();
    final String lower = trimmedSentence.toLowerCase(Locale.ROOT);
    if (!isMaskingOrNullifyStatement(lower)) {
      return;
    }
    final String[] tokens = trimmedSentence.split(CommonConstant.STR_S_2);
    if (tokens.length < CommonConstant.TWO) {
      return;
    }
    final String fieldName = HumanLanguagePolicyTextUtil.cleanToken(tokens[CommonConstant.ONE]);
    final Set<String> roles = new HashSet<>();
    for (int i = CommonConstant.TWO; i < tokens.length; i = i + CommonConstant.ONE) {
      collectMaskRoleToken(tokens[i], roles);
    }
    final HumanFieldMaskPolicyDto maskDto =
        HumanFieldMaskPolicyDto.builder()
            .fieldName(fieldName)
            .viewRoles(roles)
            .maskPattern(PolicyConstant.DEFAULT_MASK_PATTERN)
            .nullifyInsteadOfMask(lower.startsWith(PolicyConstant.KEYWORD_NULLIFY))
            .build();
    masks.put(fieldName, maskDto);
  }

  /** Checks whether a lowercase sentence begins with nullify, mask, or hide directives. */
  public static boolean isMaskingOrNullifyStatement(final String lowerSentence) {
    if (lowerSentence.startsWith(PolicyConstant.KEYWORD_NULLIFY)) {
      return true;
    }
    if (lowerSentence.startsWith(PolicyConstant.KEYWORD_MASK)) {
      return true;
    }
    return lowerSentence.startsWith(PolicyConstant.KEYWORD_HIDE);
  }

  /** Strips optional negation prefix from a role token and appends it when valid. */
  public static void collectMaskRoleToken(final String rawInput, final Set<String> roles) {
    final String token =
        HumanLanguagePolicyTextUtil.cleanToken(stripNegationPrefix(rawInput.trim()));
    if (HumanLanguagePolicyTextUtil.isValidRoleToken(token)) {
      roles.add(HumanLanguagePolicyTextUtil.normalizeRoleName(token));
    }
  }

  /** Removes leading {@code non-} or {@code non} prefix case-insensitively. */
  public static String stripNegationPrefix(final String token) {
    final String lowerToken = token.toLowerCase(Locale.ROOT);
    if (lowerToken.startsWith(CommonConstant.STR_NON)) {
      return token.substring(CommonConstant.FOUR);
    }
    if (lowerToken.startsWith(CommonConstant.STR_NON_2)) {
      return token.substring(CommonConstant.THREE);
    }
    return token;
  }
}
