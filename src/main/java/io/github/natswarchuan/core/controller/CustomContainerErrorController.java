package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ContainerErrorConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Controller standardizing Servlet container and Tomcat low-level errors (400, 404, 405, 413, 500).
 *
 * <p>Hidden from Swagger UI via {@link Hidden} as this endpoint is only invoked internally by the servlet container.
 * Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Hidden
@AutoComponent
@AutoRestController(path = ContainerErrorConstant.ERROR_PATH)
public class CustomContainerErrorController {

  /**
   * Catches redirected container error requests from {@code /error} and packages them into standardized {@link ApiResponse}.
   *
   * @param request servlet request containing container error attributes
   * @param response servlet response
   * @return standardized error response with correlation trace ID
   */
  @AutoGet
  @AutoPost
  public ApiResponse<Void> handleContainerError(
      final HttpServletRequest request,
      final HttpServletResponse response) {
    final StandardHttpStatus status = resolveHttpStatus(request);
    final String traceId = resolveTraceId();
    final String errorCode = resolveErrorCode(status);
    final String errorMessage = resolveErrorMessage(status);

    if (Objects.nonNull(response)) {
      response.setStatus(status.getCode());
      response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    }

    return ApiResponse.errorWithTraceId(
        errorCode,
        errorMessage,
        traceId
    );
  }

  /**
   * Resolves the {@link StandardHttpStatus} from the servlet error status attribute.
   *
   * @param request HTTP servlet request
   * @return resolved {@link StandardHttpStatus}, or 500 Internal Server Error if indeterminate
   */
  public StandardHttpStatus resolveHttpStatus(final HttpServletRequest request) {
    final String statusAttr = String.valueOf(
        request.getAttribute(ContainerErrorConstant.ATTR_STATUS_CODE)
    );
    if (Objects.isNull(request.getAttribute(ContainerErrorConstant.ATTR_STATUS_CODE))) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR;
    }
    try {
      final int code = Integer.parseInt(statusAttr);
      final StandardHttpStatus resolved = StandardHttpStatus.resolve(code);
      if (Objects.isNull(resolved)) {
        return StandardHttpStatus.INTERNAL_SERVER_ERROR;
      }
      return resolved;
    } catch (final NumberFormatException ex) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR;
    }
  }

  /**
   * Maps a {@link StandardHttpStatus} to a standardized business error code.
   *
   * @param status HTTP status
   * @return standardized business error code
   */
  public String resolveErrorCode(final StandardHttpStatus status) {
    if (Objects.equals(status, StandardHttpStatus.NOT_FOUND)) {
      return ErrorConstant.ERR_RESOURCE_NOT_FOUND;
    }
    if (Objects.equals(status, StandardHttpStatus.METHOD_NOT_ALLOWED)) {
      return ErrorConstant.ERR_METHOD_NOT_ALLOWED;
    }
    if (Objects.equals(status, StandardHttpStatus.PAYLOAD_TOO_LARGE)) {
      return ErrorConstant.ERR_PAYLOAD_TOO_LARGE;
    }
    if (Objects.equals(status, StandardHttpStatus.REQUEST_HEADER_FIELDS_TOO_LARGE)) {
      return ErrorConstant.ERR_HEADER_TOO_LARGE;
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_REQUEST)) {
      return ErrorConstant.ERR_VALIDATION_FAILED;
    }
    return ErrorConstant.ERR_INTERNAL_SERVER;
  }

  /**
   * Maps a {@link StandardHttpStatus} to a human-readable English message.
   *
   * @param status HTTP status
   * @return message string
   */
  public String resolveErrorMessage(final StandardHttpStatus status) {
    if (Objects.equals(status, StandardHttpStatus.NOT_FOUND)) {
      return ContainerErrorConstant.MSG_404;
    }
    if (Objects.equals(status, StandardHttpStatus.METHOD_NOT_ALLOWED)) {
      return ContainerErrorConstant.MSG_405;
    }
    if (Objects.equals(status, StandardHttpStatus.PAYLOAD_TOO_LARGE)) {
      return ContainerErrorConstant.MSG_413;
    }
    if (Objects.equals(status, StandardHttpStatus.REQUEST_HEADER_FIELDS_TOO_LARGE)) {
      return ContainerErrorConstant.MSG_431;
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_REQUEST)) {
      return ContainerErrorConstant.MSG_400;
    }
    return ContainerErrorConstant.MSG_500;
  }

  /**
   * Resolves the correlation trace ID from MDC or generates a new RFC 9562 UUIDv7.
   *
   * @return UUIDv7 string
   */
  public String resolveTraceId() {
    final String traceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(traceId)) {
      return traceId;
    }
    return UuidUtil.generateUuidV7().toString();
  }
}
