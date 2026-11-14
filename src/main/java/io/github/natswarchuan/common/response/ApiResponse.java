package io.github.natswarchuan.common.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.context.TimeZoneContextHolder;
import io.github.natswarchuan.common.util.UuidUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.slf4j.MDC;

/**
 * Standardized response envelope wrapping all RESTful API results across the framework.
 *
 * <p>Contains status code, localized message, strongly-typed data payload,
 * unique UUIDv7 trace identifier, and ISO-8601 UTC timestamp.
 *
 * @param <T> response payload type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = OpenApiConstant.SCHEMA_DATA_DESC)
public class ApiResponse<T> {

  @Schema(
      description = OpenApiConstant.SCHEMA_CODE_DESC,
      example = OpenApiConstant.SCHEMA_CODE_EXAMPLE
  )
  private String code;

  @Schema(
      description = OpenApiConstant.SCHEMA_MESSAGE_DESC,
      example = OpenApiConstant.SCHEMA_MESSAGE_EXAMPLE
  )
  private String message;

  @Schema(description = OpenApiConstant.SCHEMA_DATA_DESC)
  private T data;

  @Schema(
      description = OpenApiConstant.SCHEMA_TRACE_ID_DESC,
      example = OpenApiConstant.SCHEMA_TRACE_ID_EXAMPLE
  )
  private String traceId;

  @Schema(
      description = OpenApiConstant.SCHEMA_TIMESTAMP_DESC,
      example = OpenApiConstant.SCHEMA_TIMESTAMP_EXAMPLE
  )
  private LocalDateTime timestamp;

  /**
   * Evaluates whether this response signifies a successful operation.
   *
   * @return {@code true} if status code equals {@link CommonConstant#CODE_SUCCESS}, {@code false} otherwise
   */
  @JsonIgnore
  public boolean isSuccess() {
    return Objects.equals(this.code, CommonConstant.CODE_SUCCESS);
  }

  /**
   * Creates a successful API response wrapping the provided data payload.
   *
   * @param <T> payload data type
   * @param data payload data to return
   * @return standardized {@link ApiResponse} containing active UUIDv7 traceId and timestamp
   */
  public static <T> ApiResponse<T> success(final T data) {
    return ApiResponse.<T>builder()
        .code(CommonConstant.CODE_SUCCESS)
        .message(CommonConstant.MSG_SUCCESS)
        .data(data)
        .traceId(resolveCurrentTraceId())
        .timestamp(resolveCurrentTimestamp())
        .build();
  }

  /**
   * Creates an error API response with an error code and message.
   *
   * @param <T> payload data type
   * @param errorCode unique business error code
   * @param errorMessage localized human-readable error description
   * @return standardized {@link ApiResponse} containing error details
   */
  public static <T> ApiResponse<T> error(final String errorCode, final String errorMessage) {
    return ApiResponse.<T>builder()
        .code(errorCode)
        .message(errorMessage)
        .traceId(resolveCurrentTraceId())
        .timestamp(resolveCurrentTimestamp())
        .build();
  }

  /**
   * Creates an error API response with error code, message, and structured error details.
   *
   * @param <T> error details data type
   * @param errorCode unique business error code
   * @param errorMessage localized human-readable error description
   * @param errorData structured error details payload
   * @return standardized {@link ApiResponse} containing error details
   */
  public static <T> ApiResponse<T> errorWithData(
      final String errorCode,
      final String errorMessage,
      final T errorData) {
    return ApiResponse.<T>builder()
        .code(errorCode)
        .message(errorMessage)
        .data(errorData)
        .traceId(resolveCurrentTraceId())
        .timestamp(resolveCurrentTimestamp())
        .build();
  }

  /**
   * Creates an error API response with an explicitly provided trace identifier.
   *
   * @param <T> payload data type
   * @param errorCode unique business error code
   * @param errorMessage localized human-readable error description
   * @param explicitTraceId explicit UUIDv7 trace identifier
   * @return standardized {@link ApiResponse} containing error details
   */
  public static <T> ApiResponse<T> errorWithTraceId(
      final String errorCode,
      final String errorMessage,
      final String explicitTraceId) {
    return ApiResponse.<T>builder()
        .code(errorCode)
        .message(errorMessage)
        .traceId(explicitTraceId)
        .timestamp(resolveCurrentTimestamp())
        .build();
  }

  /**
   * Resolves the current timestamp adjusted to the active thread-local TimeZone.
   *
   * @return current timestamp in active TimeZone
   */
  public static LocalDateTime resolveCurrentTimestamp() {
    return LocalDateTime.now(TimeZoneContextHolder.getTimeZone());
  }

  /**
   * Retrieves the current correlation trace identifier from SLF4J MDC, or generates a new UUIDv7 if absent.
   *
   * @return UUIDv7 trace identifier string
   */
  public static String resolveCurrentTraceId() {
    final String mdcTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(mdcTraceId)) {
      return mdcTraceId;
    }
    return UuidUtil.generateUuidV7String();
  }
}
