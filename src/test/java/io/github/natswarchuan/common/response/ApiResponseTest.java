package io.github.natswarchuan.common.response;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/**
 * Unit tests verifying {@link ApiResponse} factory methods, MDC trace binding, and payload wrapping.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ApiResponseTest {

  @BeforeEach
  void setUp() {
    MDC.clear();
  }

  @AfterEach
  void tearDown() {
    MDC.clear();
  }

  @Test
  @DisplayName("Should generate successful ApiResponse with payload and UUIDv7 traceId when MDC is empty")
  void testSuccess_WithoutMdc_GeneratesUuidV7TraceId() {
    final String payload = "Test Payload Data";
    final ApiResponse<String> response = ApiResponse.success(payload);

    assertThat(response.getCode()).isEqualTo(CommonConstant.CODE_SUCCESS);
    assertThat(response.getMessage()).isEqualTo(CommonConstant.MSG_SUCCESS);
    assertThat(response.getData()).isEqualTo(payload);
    assertThat(response.getTraceId()).isNotBlank();
    assertThat(response.getTimestamp()).isNotNull();
  }

  @Test
  @DisplayName("Should preserve existing MDC traceId when building successful ApiResponse")
  void testSuccess_WithMdc_PreservesMdcTraceId() {
    final String customTrace = "custom-mdc-trace-uuidv7";
    MDC.put(CommonConstant.KEY_TRACE_ID, customTrace);

    final ApiResponse<Integer> response = ApiResponse.success(42);

    assertThat(response.getTraceId()).isEqualTo(customTrace);
    assertThat(response.getData()).isEqualTo(42);
  }

  @Test
  @DisplayName("Should construct error ApiResponse with code and message")
  void testError_ConstructsValidErrorPayload() {
    final ApiResponse<Void> response = ApiResponse.error("error.test.not_found", "Item missing");

    assertThat(response.getCode()).isEqualTo("error.test.not_found");
    assertThat(response.getMessage()).isEqualTo("Item missing");
    assertThat(response.getData()).isNull();
    assertThat(response.getTraceId()).isNotBlank();
  }

  @Test
  @DisplayName("Should construct error ApiResponse with nested details data")
  void testErrorWithData_ContainsDetailPayload() {
    final ValidationErrorDetail detail = ValidationErrorDetail.builder()
        .field("email")
        .rejectedValue("invalid-email")
        .message("Email must be valid")
        .build();

    final ApiResponse<ValidationErrorDetail> response = ApiResponse.errorWithData(
        "error.validation",
        "Validation failed",
        detail
    );

    assertThat(response.getCode()).isEqualTo("error.validation");
    assertThat(response.getData()).isNotNull();
    assertThat(response.getData().getField()).isEqualTo("email");
  }

  @Test
  @DisplayName("Should construct error ApiResponse with explicitly assigned traceId")
  void testErrorWithTraceId_OverridesTraceId() {
    final String explicitId = "explicit-trace-id-12345";
    final ApiResponse<Void> response = ApiResponse.errorWithTraceId(
        "error.filter",
        "Filter dropped",
        explicitId
    );

    assertThat(response.getTraceId()).isEqualTo(explicitId);
  }

  @Test
  @DisplayName("Should support toBuilder immutability modification")
  void testToBuilder_ModifiesFieldsSafely() {
    final ApiResponse<String> original = ApiResponse.success("Hello");
    final ApiResponse<String> modified = original.toBuilder()
        .message("Customized Message")
        .build();

    assertThat(modified.getData()).isEqualTo("Hello");
    assertThat(modified.getMessage()).isEqualTo("Customized Message");
  }
}

