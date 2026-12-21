package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.util.Objects;

/**
 * Pure Java analyzer diagnosing common Spring-NWVMC startup failures ({@code JWT_SECRET}, {@code
 * DB_PRIMARY_URL}, {@link InvalidConfigurationException}, and CGLIB {@code final} AOP proxies).
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class StartupFailureAnalysisUtil {

  private StartupFailureAnalysisUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Produces a user-friendly description and remediation pair, or {@code null} when unrecognized.
   *
   * @param rootFailure startup failure root throwable
   * @return 2-element array {@code [description, action]}, or {@code null}
   */
  public static String[] analyzeFailure(final Throwable rootFailure) {
    Throwable current = rootFailure;
    for (int depth = CommonConstant.ZERO; depth < ErrorConstant.MAX_FAILURE_ANALYZER_DEPTH; depth++) {
      if (Objects.isNull(current)) {
        return null;
      }
      final String[] match = inspectSingleThrowable(current);
      if (Objects.nonNull(match)) {
        return match;
      }
      current = current.getCause();
    }
    return null;
  }

  /**
   * Evaluates a single throwable node against known Spring-NWVMC failure signatures.
   *
   * @param failure candidate throwable
   * @return 2-element {@code [description, action]} array or {@code null}
   */
  public static String[] inspectSingleThrowable(final Throwable failure) {
    if (failure instanceof InvalidConfigurationException) {
      return new String[] {
        ErrorConstant.MSG_INVALID_CONFIG_ANALYZER + failure.getMessage(),
        ErrorConstant.ACTION_INVALID_CONFIG_ANALYZER
      };
    }
    final String msg = failure.getMessage();
    if (Objects.isNull(msg)) {
      return null;
    }
    if (msg.contains(ErrorConstant.TOKEN_JWT_SECRET_PLACEHOLDER)) {
      return new String[] {
        ErrorConstant.DESC_MISSING_JWT_SECRET, ErrorConstant.ACTION_MISSING_JWT_SECRET
      };
    }
    if (msg.contains(ErrorConstant.TOKEN_DB_PRIMARY_URL_PLACEHOLDER)) {
      return new String[] {
        ErrorConstant.DESC_MISSING_DB_PRIMARY_URL, ErrorConstant.ACTION_MISSING_DB_PRIMARY_URL
      };
    }
    if (msg.contains(ErrorConstant.TOKEN_CGLIB_FINAL_CLASS)) {
      return new String[] {
        ErrorConstant.DESC_CGLIB_FINAL_CLASS + msg, ErrorConstant.ACTION_CGLIB_FINAL_CLASS
      };
    }
    return null;
  }
}
