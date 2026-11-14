package io.github.natswarchuan.module.tracing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.extern.jackson.Jacksonized;

/**
 * Data transfer object encapsulating W3C TraceContext specification fields
 * (RFC 9110 / W3C Recommendation) for distributed cross-service observability.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Jacksonized
@ToString
public class W3cTraceContextDto implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("version")
  private String version;

  @JsonProperty("traceId")
  private String traceId;

  @JsonProperty("parentSpanId")
  private String parentSpanId;

  @JsonProperty("spanId")
  private String spanId;

  @JsonProperty("traceFlags")
  private String traceFlags;

  @JsonProperty("rawTraceparent")
  private String rawTraceparent;

  @JsonProperty("tracestate")
  private String tracestate;

  /**
   * Formats the context into a compliant W3C traceparent header string:
   * {@code {version}-{traceId}-{spanId}-{traceFlags}}.
   *
   * @return standard W3C traceparent formatted header value
   */
  public String toTraceparentHeader() {
    return version + CommonConstant.HYPHEN_SEPARATOR
        + traceId + CommonConstant.HYPHEN_SEPARATOR
        + spanId + CommonConstant.HYPHEN_SEPARATOR
        + traceFlags;
  }
}

