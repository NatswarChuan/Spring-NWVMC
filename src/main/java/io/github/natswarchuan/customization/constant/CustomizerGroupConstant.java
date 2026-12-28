package io.github.natswarchuan.customization.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining the 7 Spring Ecosystem Customization Groups and their diagnostic logs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class CustomizerGroupConstant {

  private CustomizerGroupConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Identifier for Group 1: Spring Core Modules. */
  public static final String GROUP_1_CORE = "SpringCore";

  /** Identifier for Group 2: Core Platform &amp; Generative AI. */
  public static final String GROUP_2_PLATFORM_AI = "PlatformAi";

  /** Identifier for Group 3: Security &amp; Identity. */
  public static final String GROUP_3_SECURITY = "SecurityIdentity";

  /** Identifier for Group 4: Data Access &amp; Persistence. */
  public static final String GROUP_4_DATA = "DataAccess";

  /** Identifier for Group 5: Spring Cloud &amp; Distributed Systems. */
  public static final String GROUP_5_CLOUD = "SpringCloud";

  /** Identifier for Group 6: Messaging &amp; Event Integration. */
  public static final String GROUP_6_MESSAGING = "MessagingIntegration";

  /** Identifier for Group 7: Architecture &amp; Modularity Extensions. */
  public static final String GROUP_7_ARCHITECTURE = "ArchitectureExtension";

  /** Display title for Group 1. */
  public static final String TITLE_GROUP_1 = "Spring Core Modules Customizer";

  /** Display title for Group 2. */
  public static final String TITLE_GROUP_2 = "Core Platform and Generative AI Customizer";

  /** Display title for Group 3. */
  public static final String TITLE_GROUP_3 = "Security and Identity Customizer";

  /** Display title for Group 4. */
  public static final String TITLE_GROUP_4 = "Data Access and Persistence Customizer";

  /** Display title for Group 5. */
  public static final String TITLE_GROUP_5 = "Spring Cloud and Distributed Systems Customizer";

  /** Display title for Group 6. */
  public static final String TITLE_GROUP_6 = "Messaging and Event Integration Customizer";

  /** Display title for Group 7. */
  public static final String TITLE_GROUP_7 = "Architecture and Modularity Extensions Customizer";

  /** Endpoint path for customizer telemetry inspection. */
  public static final String PATH_CUSTOMIZER_SUMMARY = "/api/v1/system/customizers";

  /** Swagger tag for customization telemetry. */
  public static final String SWAGGER_TAG_CUSTOMIZATION = "Ecosystem Customization Telemetry";

  /** Swagger description for customization telemetry. */
  public static final String SWAGGER_DESC_CUSTOMIZATION =
      "Endpoints for inspecting and introspecting registered deep Spring Ecosystem Customizers across 7 groups";

  /** Swagger summary for customizers inspection endpoint. */
  public static final String SWAGGER_SUMMARY_CUSTOMIZERS = "Inspect Registered Spring Ecosystem Customizers";

  /** Swagger operation description for customizers inspection endpoint. */
  public static final String SWAGGER_OP_DESC_CUSTOMIZERS =
      "Returns active counts and diagnostic status across all 7 Spring ecosystem customization groups";

  /** Log template when executing a customization group. */
  public static final String LOG_CUSTOMIZER_INVOKE_START = "Starting customizer execution for group: {}";

  /** Log template when completing a customization group. */
  public static final String LOG_CUSTOMIZER_INVOKE_FINISH = "Finished customizer execution for group: {}, customizerCount={}";

  /** Log template for registry diagnostic summary. */
  public static final String LOG_REGISTRY_INIT =
      "Spring Ecosystem Customizer Registry loaded: core={}, platformAi={}, security={}, data={}, cloud={}, messaging={}, architecture={}";

  /** Log template when inspecting telemetry endpoint starts. */
  public static final String LOG_TELEMETRY_START = "Starting ecosystem customizers telemetry inspection";

  /** Log template when inspecting telemetry endpoint completes. */
  public static final String LOG_TELEMETRY_FINISH = "Finished ecosystem customizers telemetry inspection: totalCustomizers={}";

  /** Log template when applying SecurityFilterChain hooks to HttpSecurity. */
  public static final String LOG_FILTER_CHAIN_CUSTOMIZE_START =
      "Applying {} SecurityIdentityCustomizer filter-chain hook(s)";
}
