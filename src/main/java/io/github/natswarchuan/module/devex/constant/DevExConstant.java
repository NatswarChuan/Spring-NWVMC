package io.github.natswarchuan.module.devex.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining developer-experience console banners, friendly diagnostic messages, and tips.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DevExConstant {

  private DevExConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Horizontal separator line for welcome banner. */
  public static final String BANNER_LINE =
      "========================================================================================";

  /** Welcome title prefix before semantic version for Spring-NWVMC startup banner. */
  public static final String BANNER_TITLE_PREFIX = "🚀 Spring-NWVMC Framework v";

  /** Welcome title suffix after semantic version for Spring-NWVMC startup banner. */
  public static final String BANNER_TITLE_SUFFIX =
      " (Enterprise) — Ready for Next-Wave Virtual APIs!";

  /** Welcome title for Spring-NWVMC framework startup. */
  public static final String BANNER_TITLE =
      BANNER_TITLE_PREFIX + CommonConstant.FRAMEWORK_VERSION + BANNER_TITLE_SUFFIX;

  /** Documentation and Swagger UI URL template. */
  public static final String BANNER_DOCS =
      "📖 Swagger UI & Interactive Docs: http://localhost:{}{}/swagger-ui/index.html";

  /** Developer Live Studio URL template. */
  public static final String BANNER_STUDIO =
      "🎨 Developer Live Studio Dashboard: http://localhost:{}{}/system/studio";

  /** Telemetry monitoring endpoint template. */
  public static final String BANNER_TELEMETRY =
      "📊 Live Customizer Telemetry    : http://localhost:{}{}/api/v1/system/customizers";

  /** Endpoint generation summary text. */
  public static final String BANNER_SUMMARY =
      "✨ 40 Production-grade RESTful API endpoints (39 Swagger-visible) auto-generated per registered entity!";

  /** Friendly developer advice banner. */
  public static final String BANNER_TIP =
      "💡 Pro-Tip: Just define your JPA Entity & an empty Controller Interface. Everything else is automatic!";

  /** Friendly guidance when @Id annotation is missing on entity. */
  public static final String MSG_MISSING_ID_FIX =
      "Entity [{}] is missing a primary key @Id annotation. Please add @Id to your identifier field (e.g. private UUID id)!";

  /** Friendly guidance when entity lacks a default constructor. */
  public static final String MSG_MISSING_CONSTRUCTOR_FIX =
      "Entity [{}] lacks a public/protected no-argument constructor. Please add @NoArgsConstructor or a default constructor!";

  /** Validation message on entity confirmation. */
  public static final String MSG_ENTITY_VALID =
      "Entity [{}] verified 100% compliant with Spring-NWVMC standards. Primary key field: {}";

  /** Default HTTP port when server.port property is not defined. */
  public static final String DEFAULT_SERVER_PORT = "8080";

  /** Spring Boot server port configuration property. */
  public static final String PROP_SERVER_PORT = "server.port";

  /** Spring Boot servlet context path configuration property. */
  public static final String PROP_CONTEXT_PATH = "server.servlet.context-path";

  /** Error code emitted during Fail-Fast startup entity compliance validation. */
  public static final String ERR_ENTITY_CONFIGURATION = "error.configuration.entity";

  /** Actionable Fail-Fast startup exception message prefix pointing to entity fix guidance. */
  public static final String MSG_FAIL_FAST_ENTITY =
      "Fail-Fast Entity Startup Diagnostic Failure on [%s]: %s";

  /** Startup banner line displayed when Dev Studio is disabled. */
  public static final String BANNER_STUDIO_DISABLED =
      "🔒 Developer Live Studio is disabled (set app.framework.studio.enabled=true in dev/local).";

  /** Startup banner line displayed when springdoc Swagger UI is absent. */
  public static final String BANNER_DOCS_ABSENT =
      "📖 Swagger UI unavailable (add springdoc-openapi-starter-webmvc-ui to enable interactive docs).";
}

