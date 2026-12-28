package io.github.natswarchuan.common.constant;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Pure Java reflection and scalar-conversion constants for dynamic Web MVC, validation,
 * and multipart adapters.
 *
 * <p>Eliminates inline method names, framework class names, and repeated type-converter allocations
 * across resolver, return-value handler, exception handler, and storage adapters.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ReflectionBridgeConstant {

  /** Standard UTF-8 character encoding name. */
  public static final String CHARSET_UTF8 = "UTF-8";

  /** Default HTTP client connection timeout in seconds. */
  public static final long DEFAULT_CONNECT_TIMEOUT_SECONDS = 10L;

  /** Default per-request HTTP read/response timeout in seconds. */
  public static final long DEFAULT_REQUEST_TIMEOUT_SECONDS = 15L;

  /** Maximum HTTP response body size retained in memory by RestClientHelper (5 MiB). */
  public static final int DEFAULT_MAX_RESPONSE_BODY_BYTES = 5 * 1024 * 1024;

  /** Buffer chunk size used when bounding RestClientHelper response streams. */
  public static final int RESPONSE_STREAM_BUFFER_BYTES = 8192;

  /** Warning emitted when an HTTP response exceeds the configured body byte cap. */
  public static final String LOG_HTTP_BODY_TOO_LARGE =
      "HTTP response body exceeded max byte limit ({}) for URI {}";

  /** Warning emitted when an HTTP call is interrupted. */
  public static final String LOG_HTTP_INTERRUPTED =
      "HTTP request interrupted for URI {}: {}";

  /** Exclusive upper bound for HTTP 2xx success status codes (300). */
  public static final int HTTP_STATUS_REDIRECT_START = 300;

  /** Fully qualified name of Servlet HttpServletRequest. */
  public static final String CLASS_HTTP_SERVLET_REQUEST = "jakarta.servlet.http.HttpServletRequest";

  /** Fully qualified name of Servlet HttpServletResponse. */
  public static final String CLASS_HTTP_SERVLET_RESPONSE =
      "jakarta.servlet.http.HttpServletResponse";

  /** Fully qualified name of Spring Validation MethodArgumentNotValidException. */
  public static final String CLASS_METHOD_ARGUMENT_NOT_VALID_EXCEPTION =
      "org.springframework.web.bind.MethodArgumentNotValidException";

  /** Fully qualified name of Spring Validation BeanPropertyBindingResult. */
  public static final String CLASS_BEAN_PROPERTY_BINDING_RESULT =
      "org.springframework.validation.BeanPropertyBindingResult";

  /** Fully qualified name of Spring MethodParameter. */
  public static final String CLASS_METHOD_PARAMETER = "org.springframework.core.MethodParameter";

  /** Fully qualified name of Spring Validation BindingResult. */
  public static final String CLASS_BINDING_RESULT = "org.springframework.validation.BindingResult";

  /** Method name on MethodParameter returning parameter annotations. */
  public static final String METHOD_GET_PARAMETER_ANNOTATIONS = "getParameterAnnotations";

  /** Method name on MethodParameter returning raw parameter class. */
  public static final String METHOD_GET_PARAMETER_TYPE = "getParameterType";

  /** Method name on MethodParameter returning generic parameter type. */
  public static final String METHOD_GET_GENERIC_PARAMETER_TYPE = "getGenericParameterType";

  /** Method name on MethodParameter returning resolved parameter name. */
  public static final String METHOD_GET_PARAMETER_NAME = "getParameterName";

  /** Method name on MethodParameter returning containing controller Class. */
  public static final String METHOD_GET_CONTAINING_CLASS = "getContainingClass";

  /** Method name on MethodParameter checking presence of a method annotation. */
  public static final String METHOD_HAS_METHOD_ANNOTATION = "hasMethodAnnotation";

  /** Method name on ModelAndViewContainer marking the HTTP request as handled. */
  public static final String METHOD_SET_REQUEST_HANDLED = "setRequestHandled";

  /** Method name on FieldError returning rejected invalid input value. */
  public static final String METHOD_GET_REJECTED_VALUE = "getRejectedValue";

  /** Method name on RequestContextHolder returning current RequestAttributes. */
  public static final String METHOD_GET_REQUEST_ATTRIBUTES = "getRequestAttributes";

  /** Method name on ServletRequestAttributes returning active HttpServletResponse. */
  public static final String METHOD_GET_RESPONSE = "getResponse";

  /** Method name on NativeWebRequest retrieving typed native request. */
  public static final String METHOD_GET_NATIVE_REQUEST = "getNativeRequest";

  /** Method name on NativeWebRequest retrieving typed native response. */
  public static final String METHOD_GET_NATIVE_RESPONSE = "getNativeResponse";

  /** Method name on HttpServletRequest reading named request attribute. */
  public static final String METHOD_GET_ATTRIBUTE = "getAttribute";

  /** Method name on HttpServletRequest reading named query/form parameter. */
  public static final String METHOD_GET_PARAMETER = "getParameter";

  /** Method name on HttpServletResponse setting HTTP status code. */
  public static final String METHOD_SET_STATUS = "setStatus";

  /** Method name on MultipartFile reading byte contents. */
  public static final String METHOD_GET_BYTES = "getBytes";

  /** Method name on MultipartFile reading original client filename. */
  public static final String METHOD_GET_ORIGINAL_FILENAME = "getOriginalFilename";

  /** Method name on MultipartFile reading MIME content type. */
  public static final String METHOD_GET_CONTENT_TYPE = "getContentType";

  /** Method name on MultipartFile reading content size in bytes. */
  public static final String METHOD_GET_SIZE = "getSize";

  /** Method name on Errors / BindingResult appending an ObjectError. */
  public static final String METHOD_ADD_ERROR = "addError";

  /** Method name on MethodArgumentNotValidException reading BindingResult. */
  public static final String METHOD_GET_BINDING_RESULT = "getBindingResult";

  /** Method name on BindingResult reading FieldError list. */
  public static final String METHOD_GET_FIELD_ERRORS = "getFieldErrors";

  /** Method name on BindingResult reading class-level global ObjectError list. */
  public static final String METHOD_GET_GLOBAL_ERRORS = "getGlobalErrors";

  /** Method name on ObjectError reading target object name. */
  public static final String METHOD_GET_OBJECT_NAME = "getObjectName";

  /** Method name on FieldError reading invalid field name. */
  public static final String METHOD_GET_FIELD = "getField";

  /** Method name on FieldError reading localized default message. */
  public static final String METHOD_GET_DEFAULT_MESSAGE = "getDefaultMessage";

  /** Detail message emitted when scalar conversion fails for a parameter value. */
  public static final String MSG_INVALID_SCALAR_VALUE = "Unable to parse parameter value as target type";

  /** Detail message emitted when MultipartFile reflective access fails. */
  public static final String MSG_MULTIPART_READ_FAILED = "Unable to read multipart file payload";

  /** Detail message emitted when MethodArgumentNotValidException synthesis fails. */
  public static final String MSG_VALIDATION_SYNTHESIS_FAILED = "Validation failed for request body";

  /** Proxy method label reported when wrapping non-Exception Throwables in GlobalExceptionHandler. */
  public static final String OP_THROWABLE_DISPATCH = "handleAnyThrowable";

  /** Method name on ConstraintViolationException returning ConstraintViolation set. */
  public static final String METHOD_GET_CONSTRAINT_VIOLATIONS = "getConstraintViolations";

  /** Method name on ConstraintViolation returning offending property path. */
  public static final String METHOD_GET_PROPERTY_PATH = "getPropertyPath";

  /** Method name on ConstraintViolation returning invalid input value. */
  public static final String METHOD_GET_INVALID_VALUE = "getInvalidValue";

  /** Method name on ConstraintViolation returning interpolated message. */
  public static final String METHOD_GET_MESSAGE = "getMessage";

  /** Method name on HandlerMethodValidationException returning validation result blocks. */
  public static final String METHOD_GET_ALL_VALIDATION_RESULTS = "getAllValidationResults";

  /** Method name on ParameterValidationResult returning MessageSourceResolvable errors. */
  public static final String METHOD_GET_RESOLVABLE_ERRORS = "getResolvableErrors";

  /** Method name on ParameterValidationResult returning target MethodParameter. */
  public static final String METHOD_GET_METHOD_PARAMETER = "getMethodParameter";

  /** Pre-built O(1) lookup table mapping scalar target classes to parsing functions. */
  public static final Map<Class<?>, Function<String, Object>> SCALAR_CONVERTERS =
      Map.ofEntries(
          Map.entry(String.class, rawValue -> rawValue),
          Map.entry(Integer.class, Integer::valueOf),
          Map.entry(int.class, Integer::valueOf),
          Map.entry(Long.class, Long::valueOf),
          Map.entry(long.class, Long::valueOf),
          Map.entry(Boolean.class, Boolean::valueOf),
          Map.entry(boolean.class, Boolean::valueOf),
          Map.entry(UUID.class, UUID::fromString),
          Map.entry(Double.class, Double::valueOf),
          Map.entry(double.class, Double::valueOf),
          Map.entry(BigDecimal.class, BigDecimal::new),
          Map.entry(LocalDate.class, LocalDate::parse),
          Map.entry(LocalDateTime.class, LocalDateTime::parse),
          Map.entry(Instant.class, Instant::parse));

  private ReflectionBridgeConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
