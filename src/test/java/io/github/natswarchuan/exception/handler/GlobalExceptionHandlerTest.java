package io.github.natswarchuan.exception.handler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.util.ExceptionClassificationUtil;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

/**
 * Unit tests for {@link GlobalExceptionHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@SuppressWarnings("unchecked")
public class GlobalExceptionHandlerTest {

  private GlobalExceptionHandler exceptionHandler;
  private MessageHelper messageHelper;

  @BeforeEach
  public void setUp() {
    messageHelper = mock(MessageHelper.class);
    when(messageHelper.getMessage(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
    exceptionHandler = new GlobalExceptionHandler(messageHelper);
  }

  @Test
  @DisplayName("handleBusinessException: ResourceNotFoundException maps to HTTP 404")
  public void handleBusinessException_ResourceNotFound_Returns404() {
    final ResourceNotFoundException ex = new ResourceNotFoundException("Product", "PROD-999");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleBusinessException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_RESOURCE_NOT_FOUND);
  }

  @Test
  @DisplayName("handleBusinessException: AccessDeniedBusinessException maps to HTTP 403")
  public void handleBusinessException_AccessDeniedBusiness_Returns403() {
    final AccessDeniedBusinessException ex = new AccessDeniedBusinessException("Product", "DELETE");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleBusinessException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(SecurityConstant.ERR_FORBIDDEN);
  }

  @Test
  @DisplayName("handleBusinessException: ConflictBusinessException maps to HTTP 409")
  public void handleBusinessException_Conflict_Returns409() {
    final ConflictBusinessException ex = new ConflictBusinessException("SKU", "SKU-001");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleBusinessException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_CONFLICT);
  }

  @Test
  @DisplayName("handleBusinessException: InvalidParameterException maps to HTTP 400")
  public void handleBusinessException_InvalidParameter_Returns400() {
    final InvalidParameterException ex = new InvalidParameterException("pageNumber", "must be positive");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleBusinessException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_INVALID_PARAMETER);
  }

  @Test
  @DisplayName("handleBusinessException: BusinessRuleViolationException maps to HTTP 422")
  public void handleBusinessException_BusinessRuleViolation_Returns422() {
    final BusinessRuleViolationException ex = new BusinessRuleViolationException("status", "Invalid state transition");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleBusinessException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_BUSINESS_RULE_VIOLATION);
  }

  @Test
  @DisplayName("handleAccessDeniedException: Spring Security AccessDeniedException maps to HTTP 403")
  public void handleAccessDeniedException_SpringSecurity_Returns403() {
    final AccessDeniedException ex = new AccessDeniedException("Access is denied");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleAccessDeniedException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(SecurityConstant.ERR_FORBIDDEN);
  }

  @Test
  @DisplayName("handleAuthenticationException: Spring Security AuthenticationException maps to HTTP 401")
  public void handleAuthenticationException_SpringSecurity_Returns401() {
    final BadCredentialsException ex = new BadCredentialsException("Bad credentials");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleAuthenticationException(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(SecurityConstant.ERR_UNAUTHORIZED);
  }

  @Test
  @DisplayName("handleHttpRequestMethodNotSupported: Maps to HTTP 405 Method Not Allowed")
  public void handleHttpRequestMethodNotSupported_UnsupportedMethod_Returns405() {
    final HttpRequestMethodNotSupportedException ex = new HttpRequestMethodNotSupportedException(
        HttpMethod.PATCH.name(),
        List.of(HttpMethod.GET.name(), HttpMethod.POST.name())
    );

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleHttpRequestMethodNotSupported(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_METHOD_NOT_ALLOWED);
  }

  @Test
  @DisplayName("handleHttpMediaTypeNotSupported: Maps to HTTP 415 Unsupported Media Type")
  public void handleHttpMediaTypeNotSupported_UnsupportedType_Returns415() {
    final HttpMediaTypeNotSupportedException ex = new HttpMediaTypeNotSupportedException(
        MediaType.APPLICATION_XML_VALUE
    );

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleHttpMediaTypeNotSupported(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE);
  }

  @Test
  @DisplayName("handleHttpMessageNotReadable: Maps to HTTP 400 Bad Request")
  public void handleHttpMessageNotReadable_MalformedJson_Returns400() {
    final HttpInputMessage dummyInput = mock(HttpInputMessage.class);
    when(dummyInput.getHeaders()).thenReturn(new HttpHeaders());
    final HttpMessageNotReadableException ex = new HttpMessageNotReadableException("JSON parse error", dummyInput);

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleHttpMessageNotReadable(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_MALFORMED_JSON);
  }

  @Test
  @DisplayName("handleConcurrencyFailure: Maps to HTTP 409 Conflict with Retry-After header")
  public void handleConcurrencyFailure_LockConflict_Returns409WithRetryAfterHeader() {
    final ConcurrencyFailureException ex = new ConcurrencyFailureException("Pessimistic lock conflict");

    final ResponseEntity<ApiResponse<Void>> response = (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleConcurrencyFailure(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getHeaders().getFirst(SecurityConstant.HEADER_RETRY_AFTER))
        .isEqualTo(SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo(ErrorConstant.ERR_CONCURRENCY_CONFLICT);
  }

  @Test
  @DisplayName("Security: Handler parameter mismatch & 404 responses hide internal class names")
  public void handleMalformedParameterAndNotFound_DoesNotLeakInternalDetails() {
    final Exception mismatch =
        new IllegalArgumentException("Failed to convert value of type 'java.lang.String' to 'java.util.UUID'");
    final ResponseEntity<ApiResponse<Void>> badRes =
        (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleMethodArgumentTypeMismatch(mismatch);
    assertThat(badRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(badRes.getBody().getMessage()).doesNotContain("java.util.UUID");

    final Exception notFound = new IllegalStateException("No static resource internal/secret/path");
    final ResponseEntity<ApiResponse<Void>> notFoundRes =
        (ResponseEntity<ApiResponse<Void>>) exceptionHandler.handleNoResourceFound(notFound);
    assertThat(notFoundRes.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(notFoundRes.getBody().getMessage())
        .doesNotContain("internal/secret/path")
        .doesNotContain("{0}")
        .doesNotContain("{1}");
  }

  @Test
  @DisplayName("Dispatcher routes missing param, optimistic lock, wrapped 413, and ConstraintViolation details with localization")
  public void dispatchThrowable_RoutesNewMappingsAndExtractsConstraintDetails() {
    when(messageHelper.getMessage(anyString(), any()))
        .thenAnswer(inv -> "localized:" + inv.getArgument(0));

    final ResponseEntity<ApiResponse<Void>> missingParamRes =
        (ResponseEntity<ApiResponse<Void>>)
            ExceptionClassificationUtil.dispatchThrowable(
                exceptionHandler, new MissingServletRequestParameterException("page", "int"));
    assertThat(missingParamRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(missingParamRes.getBody().getMessage())
        .isEqualTo("localized:" + ErrorConstant.ERR_INVALID_PARAMETER);

    final ResponseEntity<ApiResponse<Void>> optLockRes =
        (ResponseEntity<ApiResponse<Void>>)
            ExceptionClassificationUtil.dispatchThrowable(
                exceptionHandler, new OptimisticLockException("stale row"));
    assertThat(optLockRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(optLockRes.getBody().getMessage())
        .isEqualTo("localized:" + ErrorConstant.ERR_CONCURRENCY_CONFLICT);

    final ResponseEntity<ApiResponse<Void>> wrapped413 =
        (ResponseEntity<ApiResponse<Void>>)
            ExceptionClassificationUtil.dispatchThrowable(
                exceptionHandler,
                new MultipartException("Exceeded limit", new MaxUploadSizeExceededException(1024L)));
    assertThat(wrapped413.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
    assertThat(wrapped413.getBody().getMessage())
        .isEqualTo("localized:" + ErrorConstant.ERR_PAYLOAD_TOO_LARGE);

    final HttpInputMessage dummyInput = mock(HttpInputMessage.class);
    when(dummyInput.getHeaders()).thenReturn(new HttpHeaders());
    final ResponseEntity<ApiResponse<Void>> unreadableRes =
        (ResponseEntity<ApiResponse<Void>>)
            exceptionHandler.handleHttpMessageNotReadable(
                new HttpMessageNotReadableException("bad json", dummyInput));
    assertThat(unreadableRes.getBody().getMessage())
        .isEqualTo("localized:" + ErrorConstant.ERR_MALFORMED_JSON);

    final ResponseEntity<ApiResponse<Void>> dataIntRes =
        (ResponseEntity<ApiResponse<Void>>)
            exceptionHandler.handleDataIntegrityViolation(new IllegalStateException("unique"));
    assertThat(dataIntRes.getBody().getMessage())
        .isEqualTo("localized:" + ErrorConstant.ERR_DATA_INTEGRITY_VIOLATION);

    final ConstraintViolation<?> violation = mock(ConstraintViolation.class);
    final Path path = mock(Path.class);
    when(path.toString()).thenReturn("quantity");
    when(violation.getPropertyPath()).thenReturn(path);
    when(violation.getInvalidValue()).thenReturn(-5);
    when(violation.getMessage()).thenReturn("must be positive");
    final ConstraintViolationException cve = new ConstraintViolationException(Set.of(violation));

    final ResponseEntity<ApiResponse<List<ValidationErrorDetail>>> validationRes =
        (ResponseEntity<ApiResponse<List<ValidationErrorDetail>>>)
            ExceptionClassificationUtil.dispatchThrowable(exceptionHandler, cve);
    assertThat(validationRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(validationRes.getBody().getData()).hasSize(1);
    assertThat(validationRes.getBody().getData().get(0).getField()).isEqualTo("quantity");
    assertThat(validationRes.getBody().getData().get(0).getRejectedValue()).isEqualTo("-5");
  }
}

