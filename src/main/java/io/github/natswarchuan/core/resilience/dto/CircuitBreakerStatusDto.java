package io.github.natswarchuan.core.resilience.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating runtime health, metrics and state of a Resilience4j Circuit Breaker.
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
@Schema(description = "Resilience circuit breaker runtime state and error rate metrics")
public class CircuitBreakerStatusDto {

  @Schema(description = "Logical circuit breaker identifier", example = "ProductController_customCheckout")
  private String circuitBreakerName;

  @Schema(description = "Current circuit breaker state: CLOSED, OPEN, HALF_OPEN", example = "CLOSED")
  private String state;

  @Schema(description = "Failure rate percentage across recent sliding window", example = "0.0")
  private float failureRate;

  @Schema(description = "Configured failure rate threshold percentage", example = "50.0")
  private float failureRateThreshold;

  @Schema(description = "Total number of successful calls in the window", example = "120")
  private int numberOfSuccessfulCalls;

  @Schema(description = "Total number of failed calls in the window", example = "0")
  private int numberOfFailedCalls;

  @Schema(description = "Total number of rejected calls when circuit was OPEN", example = "0")
  private long numberOfNotPermittedCalls;
}

