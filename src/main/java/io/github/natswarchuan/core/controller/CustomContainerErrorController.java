package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ContainerErrorConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoPut;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Objects;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.error.ErrorController;

/**
 * Controller standardizing Servlet container and Tomcat low-level errors (400, 404, 405, 413, 500).
 *
 * <p>Hidden from Swagger UI via {@link Hidden} as this endpoint is only invoked internally by the servlet container.
 * Implements Spring Boot {@link ErrorController} so default Whitelabel/BasicErrorController beans yield cleanly.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-02
 */
@Hidden
@AutoComponent
@AutoRestController(path = ContainerErrorConstant.ERROR_PATH)
public class CustomContainerErrorController implements ErrorController {

  private final MessageHelper messageHelper;

  /**
   * Default zero-argument constructor initializing a standalone {@link MessageHelper} for direct
   * unit testing.
   */
  public CustomContainerErrorController() {
    this(new MessageHelper());
  }

  /**
   * Primary dependency-injection constructor receiving the host-managed {@link MessageHelper}.
   *
   * @param messageHelper localized message helper bean
   */
  public CustomContainerErrorController(final MessageHelper messageHelper) {
    if (Objects.isNull(messageHelper)) {
      this.messageHelper = new MessageHelper();
    } else {
      this.messageHelper = messageHelper;
    }
  }

  /**
   * Catches redirected container error requests from {@code /error} across all HTTP verbs and
   * packages them into standardized {@link ApiResponse}.
   *
   * @param request servlet request containing container error attributes
   * @param response servlet response
   * @return standardized error response with correlation trace ID
   */
  @AutoGet
  @AutoPost
  @AutoPut
  @AutoPatch
  @AutoDelete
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
    if (Objects.isNull(request)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR;
    }
    final Object rawStatus = request.getAttribute(ContainerErrorConstant.ATTR_STATUS_CODE);
    if (Objects.isNull(rawStatus)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR;
    }
    try {
      final int code = Integer.parseInt(String.valueOf(rawStatus));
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
    if (Objects.equals(status, StandardHttpStatus.UNAUTHORIZED)) {
      return ErrorConstant.ERR_UNAUTHORIZED;
    }
    if (Objects.equals(status, StandardHttpStatus.FORBIDDEN)) {
      return ErrorConstant.ERR_FORBIDDEN;
    }
    if (Objects.equals(status, StandardHttpStatus.NOT_FOUND)) {
      return ErrorConstant.ERR_RESOURCE_NOT_FOUND;
    }
    if (Objects.equals(status, StandardHttpStatus.METHOD_NOT_ALLOWED)) {
      return ErrorConstant.ERR_METHOD_NOT_ALLOWED;
    }
    if (Objects.equals(status, StandardHttpStatus.PAYLOAD_TOO_LARGE)) {
      return ErrorConstant.ERR_PAYLOAD_TOO_LARGE;
    }
    if (Objects.equals(status, StandardHttpStatus.UNSUPPORTED_MEDIA_TYPE)) {
      return ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE;
    }
    if (Objects.equals(status, StandardHttpStatus.TOO_MANY_REQUESTS)) {
      return ErrorConstant.ERR_TOO_MANY_REQUESTS;
    }
    if (Objects.equals(status, StandardHttpStatus.REQUEST_HEADER_FIELDS_TOO_LARGE)) {
      return ErrorConstant.ERR_HEADER_TOO_LARGE;
    }
    if (Objects.equals(status, StandardHttpStatus.SERVICE_UNAVAILABLE)) {
      return ErrorConstant.ERR_SERVICE_UNAVAILABLE;
    }
    if (Objects.equals(status, StandardHttpStatus.NOT_ACCEPTABLE)) {
      return ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode();
    }
    if (Objects.equals(status, StandardHttpStatus.CONFLICT)) {
      return ErrorConstant.ERR_CONFLICT;
    }
    if (Objects.equals(status, StandardHttpStatus.PRECONDITION_FAILED)) {
      return ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode();
    }
    if (Objects.equals(status, StandardHttpStatus.UNPROCESSABLE_ENTITY)) {
      return ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode();
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_GATEWAY)) {
      return ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode();
    }
    if (Objects.equals(status, StandardHttpStatus.GATEWAY_TIMEOUT)) {
      return ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode();
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_REQUEST)) {
      return ErrorConstant.ERR_VALIDATION_FAILED;
    }
    return ErrorConstant.ERR_INTERNAL_SERVER;
  }

  /** Maps a {@link StandardHttpStatus} to a localized message with English fallback. */
  public String resolveErrorMessage(final StandardHttpStatus status) {
    final String clientMsg = resolveClientErrorMessage(status);
    if (Objects.nonNull(clientMsg)) {
      return clientMsg;
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_GATEWAY)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode(), ContainerErrorConstant.MSG_502);
    }
    if (Objects.equals(status, StandardHttpStatus.GATEWAY_TIMEOUT)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode(), ContainerErrorConstant.MSG_504);
    }
    if (Objects.equals(status, StandardHttpStatus.SERVICE_UNAVAILABLE)) {
      return resolveLocalizedMessageWithArgs(ErrorConstant.ERR_SERVICE_UNAVAILABLE, new String[] {ContainerErrorConstant.MSG_503}, ContainerErrorConstant.MSG_503);
    }
    return resolveLocalizedMessage(I18nContextConstant.KEY_ERR_CONTAINER_500, ContainerErrorConstant.MSG_500);
  }

  /** Maps 4xx {@link StandardHttpStatus} codes to localized messages or {@code null}. */
  public String resolveClientErrorMessage(final StandardHttpStatus status) {
    if (Objects.equals(status, StandardHttpStatus.UNAUTHORIZED)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_UNAUTHORIZED, ContainerErrorConstant.MSG_401);
    }
    if (Objects.equals(status, StandardHttpStatus.FORBIDDEN)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_FORBIDDEN, ContainerErrorConstant.MSG_403);
    }
    if (Objects.equals(status, StandardHttpStatus.NOT_FOUND)) {
      return resolveLocalizedMessage(I18nContextConstant.KEY_ERR_CONTAINER_404, ContainerErrorConstant.MSG_404);
    }
    if (Objects.equals(status, StandardHttpStatus.METHOD_NOT_ALLOWED)) {
      return resolveLocalizedMessage(I18nContextConstant.KEY_ERR_CONTAINER_405, ContainerErrorConstant.MSG_405);
    }
    if (Objects.equals(status, StandardHttpStatus.NOT_ACCEPTABLE)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode(), ContainerErrorConstant.MSG_406);
    }
    if (Objects.equals(status, StandardHttpStatus.CONFLICT)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_CONFLICT, ContainerErrorConstant.MSG_409);
    }
    if (Objects.equals(status, StandardHttpStatus.PRECONDITION_FAILED)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode(), ContainerErrorConstant.MSG_412);
    }
    if (Objects.equals(status, StandardHttpStatus.PAYLOAD_TOO_LARGE)) {
      return resolveLocalizedMessage(I18nContextConstant.KEY_ERR_CONTAINER_413, ContainerErrorConstant.MSG_413);
    }
    if (Objects.equals(status, StandardHttpStatus.UNSUPPORTED_MEDIA_TYPE)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE, ContainerErrorConstant.MSG_415);
    }
    if (Objects.equals(status, StandardHttpStatus.UNPROCESSABLE_ENTITY)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_HTTP_STATUS_PREFIX + status.getCode(), ContainerErrorConstant.MSG_422);
    }
    if (Objects.equals(status, StandardHttpStatus.TOO_MANY_REQUESTS)) {
      return resolveLocalizedMessage(ErrorConstant.ERR_TOO_MANY_REQUESTS, ContainerErrorConstant.MSG_429);
    }
    if (Objects.equals(status, StandardHttpStatus.REQUEST_HEADER_FIELDS_TOO_LARGE)) {
      return resolveLocalizedMessage(I18nContextConstant.KEY_ERR_CONTAINER_431, ContainerErrorConstant.MSG_431);
    }
    if (Objects.equals(status, StandardHttpStatus.BAD_REQUEST)) {
      return resolveLocalizedMessage(
          I18nContextConstant.KEY_ERR_CONTAINER_400, ContainerErrorConstant.MSG_400);
    }
    return null;
  }

  /**
   * Resolves a container error message with interpolation arguments or falls back cleanly.
   *
   * @param messageKey i18n message bundle key
   * @param args message format arguments
   * @param defaultMessage English default text
   * @return localized or default text
   */
  public String resolveLocalizedMessageWithArgs(
      final String messageKey, final String[] args, final String defaultMessage) {
    return this.messageHelper.getMessageOrDefault(messageKey, args, defaultMessage);
  }

  /**
   * Resolves a container error message using the active request locale or falls back cleanly.
   *
   * @param messageKey i18n message bundle key
   * @param defaultMessage English default text
   * @return localized or default text
   */
  public String resolveLocalizedMessage(final String messageKey, final String defaultMessage) {
    return this.messageHelper.getMessageOrDefault(
        messageKey, new String[CommonConstant.ZERO], defaultMessage);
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
