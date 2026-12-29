package io.github.natswarchuan.module.tracing.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.tracing.dto.W3cTraceContextDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying W3C {@code tracestate} 512-character capping and CRLF stripping.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class W3cTracestateCapTest {

  @Test
  @DisplayName("Caps tracestate at MAX_TRACESTATE_LENGTH (512) and strips control characters")
  public void testTracestateLengthCapAndControlStrip() {
    final W3cTraceContextPropagatorHelper helper = new W3cTraceContextPropagatorHelper();
    final String oversized = "k=" + "a".repeat(800) + "\r\nEvil: true";
    final W3cTraceContextDto ctx =
        helper.parseOrGenerateContext(null, oversized, "0123456789abcdef0123456789abcdef");
    assertThat(ctx.getTracestate()).hasSize(CommonConstant.MAX_TRACESTATE_LENGTH);
    assertThat(ctx.getTracestate()).doesNotContain("\r").doesNotContain("\n");
    assertThat(helper.sanitizeHeaderControlChars(null)).isNull();
  }
}
