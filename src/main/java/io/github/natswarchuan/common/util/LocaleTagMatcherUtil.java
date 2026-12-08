package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure Java utility matching incoming BCP-47 subtags against configured locales and validating
 * resource bundle message keys.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class LocaleTagMatcherUtil {

  private LocaleTagMatcherUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Matches an incoming tag against supported regional tags whose primary subtag matches.
   *
   * @param candidate normalized incoming language tag
   * @param supportedTags configured supported language tags
   * @return matched {@link Locale} or {@code null}
   */
  public static Locale findBySupportedPrimarySubtag(
      final String candidate, final List<String> supportedTags) {
    final String normalizedCandidate = extractPrimarySubtag(candidate);
    for (final String supported : supportedTags) {
      if (Objects.isNull(supported)) {
        continue;
      }
      final String supportedPrimary = extractPrimarySubtag(supported);
      if (supportedPrimary.equalsIgnoreCase(normalizedCandidate)) {
        return LocaleResolutionUtil.getOrCacheLocale(supported.trim().toLowerCase(Locale.ROOT));
      }
    }
    return null;
  }

  /**
   * Extracts the lowercase primary language subtag preceding any hyphen or underscore delimiter.
   *
   * @param tag raw language tag
   * @return primary subtag string
   */
  public static String extractPrimarySubtag(final String tag) {
    final String cleaned =
        tag.trim().replace(I18nContextConstant.UNDERSCORE_STR, I18nContextConstant.HYPHEN_STR);
    final int hyphenIdx = cleaned.indexOf(I18nContextConstant.HYPHEN_STR);
    if (hyphenIdx > CommonConstant.ZERO) {
      return cleaned.substring(CommonConstant.ZERO, hyphenIdx);
    }
    return cleaned;
  }

  /**
   * Finds a case-insensitive supported locale tag match.
   *
   * @param candidate normalized BCP-47 language tag
   * @param supportedTags supported tags list
   * @return matched {@link Locale} or {@code null}
   */
  public static Locale findSupportedLocale(
      final String candidate, final List<String> supportedTags) {
    for (final String supported : supportedTags) {
      if (Objects.isNull(supported)) {
        continue;
      }
      if (supported.equalsIgnoreCase(candidate)) {
        return LocaleResolutionUtil.getOrCacheLocale(supported.trim().toLowerCase(Locale.ROOT));
      }
    }
    return null;
  }

  /**
   * Validates that an inbound i18n message key matches strict allowlist characters with zero
   * traversal or template injection tokens.
   *
   * @param code candidate message bundle key
   * @return {@code true} if safe for cache lookup and resource bundle resolution
   */
  public static boolean isSafeMessageKey(final String code) {
    if (Objects.isNull(code)) {
      return false;
    }
    if (code.isBlank()) {
      return false;
    }
    if (code.length() > I18nContextConstant.MAX_MESSAGE_CODE_LENGTH) {
      return false;
    }
    if (code.contains(I18nContextConstant.DOT_DOT_SEQUENCE)) {
      return false;
    }
    return I18nContextConstant.PATTERN_SAFE_MESSAGE_KEY.matcher(code).matches();
  }
}
