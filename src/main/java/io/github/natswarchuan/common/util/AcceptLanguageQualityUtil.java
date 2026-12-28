package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless RFC 9110 §12.4.2 {@code Accept-Language} quality-weight parser selecting the
 * highest-weighted supported {@link Locale} without allocating intermediate sort lists.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class AcceptLanguageQualityUtil {

  private AcceptLanguageQualityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Selects the best matching supported {@link Locale} from an {@code Accept-Language} header
   * ordered by descending {@code q=} quality weights, rejecting explicitly excluded {@code q=0}
   * ranges.
   *
   * @param headerValue raw {@code Accept-Language} header string
   * @param supportedTags configured supported BCP-47 tags
   * @return highest-weighted matching {@link Locale} or {@code null}
   */
  public static Locale resolveBestWeightedLocale(
      final String headerValue, final List<String> supportedTags) {
    if (Objects.isNull(headerValue)) {
      return null;
    }
    if (headerValue.isBlank()) {
      return null;
    }
    if (Objects.isNull(supportedTags)) {
      return null;
    }
    final int limit = Math.min(headerValue.length(), I18nContextConstant.MAX_ACCEPT_HEADER_LENGTH);
    final String bounded = headerValue.substring(CommonConstant.ZERO, limit);
    return scanWeightedRanges(bounded, supportedTags);
  }

  /**
   * Scans bounded comma-delimited language ranges keeping track of the highest matching quality.
   *
   * @param boundedHeader bounded header substring
   * @param supportedTags supported BCP-47 language tags
   * @return winning {@link Locale} or {@code null}
   */
  public static Locale scanWeightedRanges(
      final String boundedHeader, final List<String> supportedTags) {
    Locale bestLocale = null;
    double bestQuality = I18nContextConstant.INVALID_QUALITY_WEIGHT;
    int startIdx = CommonConstant.ZERO;
    int scanned = CommonConstant.ZERO;
    while (startIdx < boundedHeader.length()) {
      if (scanned >= I18nContextConstant.MAX_ACCEPT_RANGES) {
        return bestLocale;
      }
      final int commaIdx = boundedHeader.indexOf(I18nContextConstant.COMMA_DELIMITER, startIdx);
      final int endIdx = resolveSegmentEnd(boundedHeader, commaIdx);
      final String segment = boundedHeader.substring(startIdx, endIdx).trim();
      final double candidateWeight = extractQualityWeight(segment);
      startIdx = endIdx + CommonConstant.ONE;
      scanned = scanned + CommonConstant.ONE;
      if (candidateWeight <= bestQuality) {
        continue;
      }
      final Locale candidateLocale = matchSegmentLocale(segment, candidateWeight, supportedTags);
      if (Objects.nonNull(candidateLocale)) {
        bestQuality = candidateWeight;
        bestLocale = candidateLocale;
      }
    }
    return bestLocale;
  }

  /**
   * Resolves segment end index avoiding ternary operators.
   *
   * @param header bounded header string
   * @param commaIdx next comma offset or -1
   * @return inclusive end index
   */
  public static int resolveSegmentEnd(final String header, final int commaIdx) {
    if (commaIdx < CommonConstant.ZERO) {
      return header.length();
    }
    return commaIdx;
  }

  /**
   * Matches the tag portion of a range segment when its quality weight strictly exceeds zero.
   *
   * @param segment trimmed range token
   * @param quality parsed RFC 9110 weight
   * @param supportedTags supported language tags
   * @return matched {@link Locale} or {@code null}
   */
  public static Locale matchSegmentLocale(
      final String segment, final double quality, final List<String> supportedTags) {
    if (quality <= I18nContextConstant.MIN_QUALITY_WEIGHT) {
      return null;
    }
    if (segment.isEmpty()) {
      return null;
    }
    final int semiIdx = segment.indexOf(I18nContextConstant.QUALITY_DELIMITER);
    if (semiIdx >= CommonConstant.ZERO) {
      return LocaleResolutionUtil.resolveMatchTag(
          segment.substring(CommonConstant.ZERO, semiIdx), supportedTags);
    }
    return LocaleResolutionUtil.resolveMatchTag(segment, supportedTags);
  }

  /**
   * Parses the RFC 9110 quality parameter {@code q=} from an {@code Accept-Language} token.
   *
   * @param segment trimmed single language range
   * @return quality in {@code [0.0, 1.0]}, {@code 1.0} if omitted, or {@code -1.0} if invalid
   */
  public static double extractQualityWeight(final String segment) {
    if (segment.isEmpty()) {
      return I18nContextConstant.INVALID_QUALITY_WEIGHT;
    }
    final int semiIdx = segment.indexOf(I18nContextConstant.QUALITY_DELIMITER);
    if (semiIdx < CommonConstant.ZERO) {
      return I18nContextConstant.MAX_QUALITY_WEIGHT;
    }
    final String paramsPart = segment.substring(semiIdx + CommonConstant.ONE);
    for (final String param : paramsPart.split(I18nContextConstant.QUALITY_DELIMITER)) {
      final String normalized = param.trim().toLowerCase(Locale.ROOT);
      if (normalized.startsWith(I18nContextConstant.QUALITY_PARAM_PREFIX)) {
        return parseValidQualityNumber(
            normalized.substring(I18nContextConstant.QUALITY_PARAM_PREFIX.length()));
      }
    }
    return I18nContextConstant.MAX_QUALITY_WEIGHT;
  }

  /**
   * Parses and bounds-checks a {@code q=} floating point quality token.
   *
   * @param rawNumber substring after {@code q=}
   * @return validated quality weight or {@link I18nContextConstant#INVALID_QUALITY_WEIGHT}
   */
  public static double parseValidQualityNumber(final String rawNumber) {
    if (rawNumber.isBlank()) {
      return I18nContextConstant.INVALID_QUALITY_WEIGHT;
    }
    try {
      final double parsed = Double.parseDouble(rawNumber.trim());
      if (!Double.isFinite(parsed)) {
        return I18nContextConstant.INVALID_QUALITY_WEIGHT;
      }
      if (parsed < I18nContextConstant.MIN_QUALITY_WEIGHT) {
        return I18nContextConstant.INVALID_QUALITY_WEIGHT;
      }
      if (parsed > I18nContextConstant.MAX_QUALITY_WEIGHT) {
        return I18nContextConstant.INVALID_QUALITY_WEIGHT;
      }
      return parsed;
    } catch (final NumberFormatException ex) {
      return I18nContextConstant.INVALID_QUALITY_WEIGHT;
    }
  }
}
