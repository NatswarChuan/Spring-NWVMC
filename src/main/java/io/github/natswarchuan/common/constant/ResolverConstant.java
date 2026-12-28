package io.github.natswarchuan.common.constant;

/**
 * Constants used by custom Spring MVC method argument resolvers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public final class ResolverConstant {

  private ResolverConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default object binding target name for validation error reports. */
  public static final String DEFAULT_BINDING_TARGET_NAME = "target";

  /** Annotation simple name for AutoBody. */
  public static final String ANNOTATION_AUTO_BODY = "AutoBody";

  /** Annotation simple name for standard Spring Web {@code @RequestBody}. */
  public static final String ANNOTATION_REQUEST_BODY = "RequestBody";

  /** Annotation simple name for FrameworkBody. */
  public static final String ANNOTATION_FRAMEWORK_BODY = "FrameworkBody";

  /** Annotation simple name for AutoParam. */
  public static final String ANNOTATION_AUTO_PARAM = "AutoParam";

  /** Annotation simple name for standard Spring Web {@code @RequestParam}. */
  public static final String ANNOTATION_REQUEST_PARAM = "RequestParam";

  /** Annotation simple name for FrameworkParam. */
  public static final String ANNOTATION_FRAMEWORK_PARAM = "FrameworkParam";

  /** Annotation simple name for AutoVariable. */
  public static final String ANNOTATION_AUTO_VARIABLE = "AutoVariable";

  /** Annotation simple name for standard Spring Web {@code @PathVariable}. */
  public static final String ANNOTATION_PATH_VARIABLE = "PathVariable";

  /** Annotation simple name for FrameworkVariable. */
  public static final String ANNOTATION_FRAMEWORK_VARIABLE = "FrameworkVariable";

  /** Standard empty string fallback. */
  public static final String EMPTY_STRING = "";

  /** Content type for UTF-8 JSON HTTP responses. */
  public static final String MEDIA_TYPE_APPLICATION_JSON_UTF8 = "application/json;charset=UTF-8";

  /** SseEmitter keyword string. */
  public static final String SSE_EMITTER_KEYWORD = "SseEmitter";

  /** UTF-8 character encoding string. */
  public static final String CHARACTER_ENCODING_UTF8 = "UTF-8";

  /** Handle return value method name string. */
  public static final String METHOD_HANDLE_RETURN_VALUE = "handleReturnValue";

  /** Annotation attribute name for required parameter enforcement. */
  public static final String ATTR_REQUIRED = "required";

  /** Regex matching JDK synthetic parameter names generated when compiler omits {@code -parameters}. */
  public static final String REGEX_SYNTHETIC_ARG_NAME = "^arg\\d+$";

  /** Spring stereotype RestController simple class name. */
  public static final String ANNOTATION_REST_CONTROLLER = "RestController";

  /** Spring stereotype Controller simple class name. */
  public static final String ANNOTATION_CONTROLLER = "Controller";

  /** Semicolon delimiter separating media-type essence from header parameters. */
  public static final String SEMICOLON_SEPARATOR = ";";

  /** Exact JSON media type accepted by {@code AutoBodyMethodArgumentResolver}. */
  public static final String MEDIA_TYPE_APPLICATION_JSON = "application/json";

  /** Media-type prefix for RFC 6838 {@code application/*+json} structured syntax suffixes. */
  public static final String PREFIX_APPLICATION_SLASH = "application/";

  /** Media-type suffix for RFC 6838 {@code +json} structured syntax JSON payloads. */
  public static final String SUFFIX_PLUS_JSON = "+json";
}

