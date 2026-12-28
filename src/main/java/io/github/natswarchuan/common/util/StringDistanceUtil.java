package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.util.Collection;
import java.util.Objects;

/**
 * Pure Java string similarity utility computing Wagner-Fischer Levenshtein edit distance and
 * resolving closest configuration key matches without external dependencies.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class StringDistanceUtil {

  private StringDistanceUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Finds the closest candidate in {@code knownKeys} within {@code maxDistance} edits.
   *
   * @param candidate unknown input string
   * @param knownKeys known valid strings
   * @param maxDistance inclusive maximum edit distance threshold
   * @return closest match or {@code null} when no candidate is within threshold
   */
  public static String findClosestMatch(
      final String candidate, final Collection<String> knownKeys, final int maxDistance) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    if (Objects.isNull(knownKeys)) {
      return null;
    }
    String bestMatch = null;
    int bestDistance = maxDistance + CommonConstant.ONE;
    for (final String known : knownKeys) {
      final int dist = computeLevenshteinDistance(candidate, known);
      if (dist < bestDistance) {
        bestDistance = dist;
        bestMatch = known;
      }
    }
    return bestMatch;
  }

  /**
   * Computes standard Wagner-Fischer Levenshtein edit distance between two strings.
   *
   * @param left source string
   * @param right target string
   * @return edit distance integer
   */
  public static int computeLevenshteinDistance(final String left, final String right) {
    if (Objects.isNull(left)) {
      return resolveSafeLength(right);
    }
    if (Objects.isNull(right)) {
      return left.length();
    }
    final int leftLen = left.length();
    final int rightLen = right.length();
    final int[] prev = new int[rightLen + CommonConstant.ONE];
    for (int j = CommonConstant.ZERO; j <= rightLen; j++) {
      prev[j] = j;
    }
    for (int i = CommonConstant.ONE; i <= leftLen; i++) {
      final TextAndScannerContextDto rowCtx =
          TextAndScannerContextDto.builder()
              .leftChar(left.charAt(i - CommonConstant.ONE))
              .prevRow(prev)
              .index(i)
              .build();
      final int[] curr = computeRow(right, rowCtx);
      System.arraycopy(curr, CommonConstant.ZERO, prev, CommonConstant.ZERO, curr.length);
    }
    return prev[rightLen];
  }

  /** Returns string length or zero when null. */
  public static int resolveSafeLength(final String value) {
    if (Objects.isNull(value)) {
      return CommonConstant.ZERO;
    }
    return value.length();
  }

  /**
   * Computes one dynamic-programming row for Levenshtein distance calculation.
   *
   * @param right right comparison string
   * @param ctx DP row context holding left character, previous row costs, and 1-based row index
   * @return computed cost row array
   */
  public static int[] computeRow(final String right, final TextAndScannerContextDto ctx) {
    final int[] prev = ctx.getPrevRow();
    final char leftChar = ctx.getLeftChar();
    final int[] curr = new int[right.length() + CommonConstant.ONE];
    curr[CommonConstant.ZERO] = ctx.getIndex();
    for (int j = CommonConstant.ONE; j <= right.length(); j++) {
      int cost = CommonConstant.ONE;
      if (leftChar == right.charAt(j - CommonConstant.ONE)) {
        cost = CommonConstant.ZERO;
      }
      final int insertCost = curr[j - CommonConstant.ONE] + CommonConstant.ONE;
      final int deleteCost = prev[j] + CommonConstant.ONE;
      final int replaceCost = prev[j - CommonConstant.ONE] + cost;
      curr[j] = Math.min(Math.min(insertCost, deleteCost), replaceCost);
    }
    return curr;
  }
}
