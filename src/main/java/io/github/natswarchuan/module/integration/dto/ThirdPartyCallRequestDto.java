package io.github.natswarchuan.module.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Encapsulates the execution context and parameters for an outbound third-party API invocation.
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
@Schema(description = "Third-party HTTP client outbound request parameters")
public class ThirdPartyCallRequestDto {

  @Schema(description = "Logical third party partner name", example = "StripePaymentGateway")
  private String serviceName;

  @Schema(description = "Target complete URL endpoint", example = "https://api.stripe.com/v1/charges")
  private String targetUrl;

  @Schema(description = "HTTP Method: GET, POST, PUT, DELETE, PATCH", example = "POST")
  private String httpMethod;

  @Schema(description = "Custom HTTP headers", example = "{\"Authorization\": \"Bearer sk_test_123\"}")
  private Map<String, String> headers;

  @Schema(description = "Raw JSON or string request payload")
  private String payload;
}

