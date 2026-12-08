package io.github.natswarchuan.module.studio.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining HTML templates, CSS styles, and route paths for the Developer Live Studio.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DevStudioConstant {

  private DevStudioConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Path for the Developer Live Studio web UI. */
  public static final String PATH_STUDIO = "/system/studio";

  /** Studio HTML Page Title. */
  public static final String STUDIO_TITLE = "Spring-NWVMC Developer Live Studio (Java 21 LTS)";

  /** Studio Header Tagline. */
  public static final String STUDIO_TAGLINE = "Next-Wave Virtual Multi-Controller Enterprise Live Console";

  /** Studio Version Label Prefix. */
  public static final String STUDIO_VERSION_PREFIX = "v";

  /** Studio Version Label Suffix. */
  public static final String STUDIO_VERSION_SUFFIX = " (Java 21 LTS)";

  /** Studio Version Label. */
  public static final String STUDIO_VERSION_BADGE =
      STUDIO_VERSION_PREFIX + CommonConstant.FRAMEWORK_VERSION + STUDIO_VERSION_SUFFIX;

  /** Studio Status Active Badge. */
  public static final String STUDIO_STATUS_ONLINE = "ONLINE - READY";

  /** URL path to Swagger UI. */
  public static final String URL_SWAGGER_UI = "/swagger-ui/index.html";

  /** URL path to Telemetry Endpoint. */
  public static final String URL_TELEMETRY = "/api/v1/system/customizers";

  /** CSS Font Family. */
  public static final String CSS_FONT_FAMILY = "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif";

  /** Button label for viewing TypeScript schema. */
  public static final String BTN_VIEW_TYPESCRIPT = "TypeScript Schema";

  /** Button label for viewing JSON Schema. */
  public static final String BTN_VIEW_JSON_SCHEMA = "JSON Schema";

  /** Button label for Swagger UI. */
  public static final String BTN_OPEN_SWAGGER = "Swagger UI";

  /** Button label for Telemetry. */
  public static final String BTN_OPEN_TELEMETRY = "Telemetry SPI";

  /** HTML Content Type with UTF-8. */
  public static final String MEDIA_TYPE_TEXT_HTML_UTF8 = "text/html;charset=UTF-8";
}

