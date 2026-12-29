package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * Centralized configuration properties container for the Controller-To-API Dynamic Proxy Framework.
 *
 * <p>Enables declarative customization of security, AOP aspects, AI assistants, and real-time streaming
 * with complete auto-completion support in application.yml.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@AutoConfigurationBean(prefix = CommonConstant.CONFIG_PREFIX_FRAMEWORK)
@ConfigurationProperties(prefix = CommonConstant.CONFIG_PREFIX_FRAMEWORK)
public class ControllerToApiProperties {

  /**
   * Master switch enabling or disabling Spring-NWVMC auto-configuration (default: true).
   */
  private boolean enabled = true;

  /**
   * Base URI path prefix for all automatically generated RESTful endpoints (default: /api/v1).
   */
  @NotBlank(message = ValidationConstant.MSG_NAME_NOT_BLANK)
  private String basePathPrefix = ApiEndpointConstant.API_V1_BASE;

  /**
   * Default page size applied when querying paginated collection endpoints.
   */
  @Min(value = CommonConstant.ONE, message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @Max(value = CommonConstant.MAX_PAGE_SIZE, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  private int defaultPageSize = CommonConstant.DEFAULT_PAGE_SIZE;

  /**
   * Maximum allowable page size per query to prevent memory exhaustion.
   */
  @Min(value = CommonConstant.ONE, message = ValidationConstant.MSG_VALUE_POSITIVE_OR_ZERO)
  @Max(value = CommonConstant.MAX_PAGE_SIZE, message = ValidationConstant.MSG_SIZE_EXCEEDED)
  private int maxPageSize = CommonConstant.MAX_PAGE_SIZE;

  /**
   * Toggle enabling proactive eager-loading (JOIN FETCH) of singular relationships (@ManyToOne, @OneToOne)
   * to eradicate N+1 query overhead.
   */
  private boolean eagerFetchSingularRelations = true;

  /**
   * Declarative security and Row-Level Security (RLS) configuration properties.
   */
  @NestedConfigurationProperty
  private SecurityPolicyProperties security = new SecurityPolicyProperties();

  /**
   * Declarative AOP aspects (audit trail, idempotency, latency profiling) configuration properties.
   */
  @NestedConfigurationProperty
  private AopAuditProperties aop = new AopAuditProperties();

  /**
   * AI integration and natural language query assistant configuration properties.
   */
  @NestedConfigurationProperty
  private AiEngineProperties ai = new AiEngineProperties();

  /**
   * Real-time Server-Sent Events (SSE) streaming configuration properties.
   */
  @NestedConfigurationProperty
  private RealtimeStreamingProperties realtime = new RealtimeStreamingProperties();

  /**
   * Enterprise multilingual internationalization (i18n) configuration properties.
   */
  @NestedConfigurationProperty
  private I18nLocalizationProperties i18n = new I18nLocalizationProperties();

  /**
   * Enterprise ISO-8601 DateTime and TimeZone customization properties.
   */
  @NestedConfigurationProperty
  private DateTimeFormatProperties dateTime = new DateTimeFormatProperties();

  /**
   * Enterprise nested sub-resource navigation and selective activation properties.
   */
  @NestedConfigurationProperty
  private SubResourceRoutingProperties subResource = new SubResourceRoutingProperties();

  /**
   * Enterprise multi-engine caching configuration properties (Caffeine, Redis, Two-Tier, Simple, None).
   */
  @NestedConfigurationProperty
  private CacheEngineProperties cache = new CacheEngineProperties();

  /**
   * Enterprise multi-provider file storage subsystem configuration properties (Local Disk, AWS S3, Google Cloud).
   */
  @NestedConfigurationProperty
  private FileStorageProperties storage = new FileStorageProperties();

  /**
   * Security and Developer Experience settings for {@code /system/studio}, demo auth endpoints,
   * localization diagnostics, and version banner suppression (Secure-by-Default).
   */
  @NestedConfigurationProperty
  private DevStudioProperties studio = new DevStudioProperties();

  /**
   * Query DoS guardrail limits capping join depth, filter predicate count, maximum page size,
   * and optional field allowlists across dynamic API endpoints.
   */
  @NestedConfigurationProperty
  private QueryGuardrailProperties queryGuardrails = new QueryGuardrailProperties();

  /**
   * Transactional Outbox aggregate blocking policies.
   */
  @NestedConfigurationProperty
  private EventDispatchProperties event = new EventDispatchProperties();

  /**
   * Multi-pod Redis cluster SPI configuration properties ({@code app.framework.cluster.*}).
   */
  @NestedConfigurationProperty
  private ClusterProperties cluster = new ClusterProperties();
}
