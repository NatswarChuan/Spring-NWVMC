package io.github.natswarchuan.module.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Encapsulates the response result from an outbound third-party API invocation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Third-party HTTP client outbound response payload")
public class ThirdPartyCallResponseDto {

  @Schema(description = "Logical third party partner name", example = "StripePaymentGateway")
  private String serviceName;

  @Schema(description = "HTTP Status Code returned by external partner", example = "200")
  private int statusCode;

  @Schema(description = "Response payload body returned by external partner")
  private String responseBody;

  @Schema(description = "Response headers returned by external partner")
  private Map<String, String> responseHeaders;

  @Schema(description = "Round-trip network latency in milliseconds", example = "128")
  private long executionTimeMs;
}

