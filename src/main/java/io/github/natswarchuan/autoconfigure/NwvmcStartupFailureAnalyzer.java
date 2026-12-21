package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.StartupFailureAnalysisUtil;
import java.util.Objects;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.boot.diagnostics.FailureAnalyzer;

/**
 * Spring Boot {@link FailureAnalyzer} translating missing environment placeholders ({@code
 * JWT_SECRET}, {@code DB_PRIMARY_URL}), {@code InvalidConfigurationException}, and CGLIB {@code
 * final} proxy errors into actionable startup diagnostics.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class NwvmcStartupFailureAnalyzer implements FailureAnalyzer {

  /** {@inheritDoc} */
  @Override
  public FailureAnalysis analyze(final Throwable failure) {
    final String[] result = StartupFailureAnalysisUtil.analyzeFailure(failure);
    if (Objects.isNull(result)) {
      return null;
    }
    return new FailureAnalysis(result[CommonConstant.ZERO], result[CommonConstant.ONE], failure);
  }
}
