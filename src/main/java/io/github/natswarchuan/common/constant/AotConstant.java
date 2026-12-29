package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.common.util.AutoResolverTargetGuardUtil;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.common.util.NestedJarScannerUtil;
import io.github.natswarchuan.common.util.OpenApiDynamicPathsUtil;
import io.github.natswarchuan.common.util.PropertyKeySuggestionUtil;
import io.github.natswarchuan.common.util.PureJavaContextTrackerUtil;
import io.github.natswarchuan.common.util.StringDistanceUtil;
import io.github.natswarchuan.config.properties.AiEngineProperties;
import io.github.natswarchuan.config.properties.AopAuditProperties;
import io.github.natswarchuan.config.properties.AwsS3StorageProperties;
import io.github.natswarchuan.config.properties.CacheEngineProperties;
import io.github.natswarchuan.config.properties.CaffeineProperties;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.DateTimeFormatProperties;
import io.github.natswarchuan.config.properties.DevStudioProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.properties.GoogleCloudStorageProperties;
import io.github.natswarchuan.config.properties.HumanPolicyConfigurationProperties;
import io.github.natswarchuan.config.properties.I18nLocalizationProperties;
import io.github.natswarchuan.config.properties.LocalStorageProperties;
import io.github.natswarchuan.config.properties.QueryGuardrailProperties;
import io.github.natswarchuan.config.properties.RealtimeStreamingProperties;
import io.github.natswarchuan.config.properties.RedisCacheProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.config.properties.SubResourceRoutingProperties;
import io.github.natswarchuan.core.bridge.EntityDomainEventRoutingBridge;
import io.github.natswarchuan.core.bridge.FrameworkConstructorResolverBridge;
import io.github.natswarchuan.core.bridge.PureJavaBeanRegistrarBridge;
import io.github.natswarchuan.core.bridge.PureJavaPropertiesBinderBridge;
import io.github.natswarchuan.core.bridge.PureJavaSpringBootstrapBridge;
import io.github.natswarchuan.core.bridge.SecurityCustomizerProxyBridge;
import io.github.natswarchuan.core.bridge.SecurityFilterChainBridge;
import io.github.natswarchuan.core.bridge.SpringMvcEndpointBridge;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.core.controller.CustomContainerErrorController;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.core.proxy.helper.DynamicControllerProxyRegistrarHelper;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import io.github.natswarchuan.exception.handler.ServletFilterExceptionHandler;
import io.github.natswarchuan.filter.RateLimitingFilter;
import io.github.natswarchuan.filter.RequestTimeZoneFilter;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.ai.helper.AiNaturalLanguageQueryParserHelper;
import io.github.natswarchuan.module.aop.aspect.AutoCacheAspect;
import io.github.natswarchuan.module.aop.aspect.EntityAuditTrailAspect;
import io.github.natswarchuan.module.aop.aspect.ExecutionProfilingAspect;
import io.github.natswarchuan.module.aop.aspect.IdempotencyAspect;
import io.github.natswarchuan.module.datasource.aspect.DataSourceRoutingAspect;
import io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.lock.aspect.DistributedLockAspect;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.filter.TenantResolutionFilter;
import io.github.natswarchuan.module.security.helper.DatabaseRbacSnapshotLoaderHelper;
import io.github.natswarchuan.module.security.helper.DynamicDatabaseRbacProviderHelper;
import io.github.natswarchuan.module.security.listener.DatabaseRbacCacheInvalidationListener;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import io.github.natswarchuan.module.storage.provider.AwsS3StorageProvider;
import io.github.natswarchuan.module.storage.provider.GoogleCloudStorageProvider;
import io.github.natswarchuan.module.storage.provider.LocalDiskStorageProvider;
import io.github.natswarchuan.module.studio.helper.ControllerEjectionHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import java.util.List;
import org.springframework.aot.hint.MemberCategory;

/**
 * Constants for GraalVM Native Image and Spring AOT {@link org.springframework.aot.hint.RuntimeHints}
 * registration.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-15
 */
public final class AotConstant {

  private AotConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Classpath resource glob pattern registering all 20 i18n locale bundles. */
  public static final String RESOURCE_I18N_PATTERN = "i18n/messages*.properties";

  /** Classpath location for dynamic framework Hibernate ORM XML mappings. */
  public static final String RESOURCE_ORM_XML = "META-INF/orm.xml";

  /** Classpath location for Spring Boot IDE configuration metadata. */
  public static final String RESOURCE_CONFIG_METADATA = "META-INF/spring-configuration-metadata.json";

  /** Classpath location for Spring Boot 3 auto-configuration imports. */
  public static final String RESOURCE_AUTOCONFIG_IMPORTS =
      "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports";

  /** Classpath location for Spring AOT factories file. */
  public static final String RESOURCE_AOT_FACTORIES = "META-INF/spring/aot.factories";

  /** Classpath location for additional hand-authored Spring Boot metadata JSON. */
  public static final String RESOURCE_ADDITIONAL_CONFIG_METADATA =
      "META-INF/additional-spring-configuration-metadata.json";

  /** Classpath location for Spring Boot FailureAnalyzer factories file. */
  public static final String RESOURCE_SPRING_FACTORIES = "META-INF/spring.factories";

  /** Classpath location for generated AOT class discovery index (GraalVM native image support). */
  public static final String RESOURCE_AOT_INDEX = "META-INF/nwvmc-aot-index.properties";

  /** Reflective WebSocket HandshakeInterceptor interface name. */
  public static final String CLASS_HANDSHAKE_INTERCEPTOR =
      "org.springframework.web.socket.server.HandshakeInterceptor";

  /** Reflective Tomcat ApplicationContextFacade class name. */
  public static final String CLASS_TOMCAT_APP_CONTEXT_FACADE =
      "org.apache.catalina.core.ApplicationContextFacade";

  /** Reflective Tomcat ApplicationContext class name. */
  public static final String CLASS_TOMCAT_APP_CONTEXT =
      "org.apache.catalina.core.ApplicationContext";

  /** Reflective Tomcat StandardContext class name. */
  public static final String CLASS_TOMCAT_STANDARD_CONTEXT =
      "org.apache.catalina.core.StandardContext";

  /** Reflective Tomcat ApplicationFilterConfig class name. */
  public static final String CLASS_TOMCAT_FILTER_CONFIG =
      "org.apache.catalina.core.ApplicationFilterConfig";

  /** Reflective Spring Security HeadersConfigurer class name. */
  public static final String CLASS_HEADERS_CONFIGURER =
      "org.springframework.security.config.annotation.web.configurers.HeadersConfigurer";

  /** Reflective Spring Security AuthorizeHttpRequestsConfigurer class name. */
  public static final String CLASS_AUTH_REQUESTS_CONFIGURER =
      "org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer";

  /** Reflective Spring Security CsrfConfigurer class name. */
  public static final String CLASS_CSRF_CONFIGURER =
      "org.springframework.security.config.annotation.web.configurers.CsrfConfigurer";

  /** Reflective Spring Security SessionManagementConfigurer class name. */
  public static final String CLASS_SESSION_MGMT_CONFIGURER =
      "org.springframework.security.config.annotation.web.configurers.SessionManagementConfigurer";

  /** Reflective Spring Security ExceptionHandlingConfigurer class name. */
  public static final String CLASS_EXCEPTION_HANDLING_CONFIGURER =
      "org.springframework.security.config.annotation.web.configurers.ExceptionHandlingConfigurer";

  /** Reflective Spring EventListenerMethodProcessor class name. */
  public static final String CLASS_EVENT_LISTENER_PROCESSOR =
      "org.springframework.context.event.EventListenerMethodProcessor";

  /** Reflective Spring AnnotationAwareAspectJAutoProxyCreator class name. */
  public static final String CLASS_ASPECTJ_AUTO_PROXY_CREATOR =
      "org.springframework.aop.aspectj.annotation.AnnotationAwareAspectJAutoProxyCreator";

  /** Reflective Spring HandlerExceptionResolverComposite class name. */
  public static final String CLASS_EXCEPTION_RESOLVER_COMPOSITE =
      "org.springframework.web.servlet.handler.HandlerExceptionResolverComposite";

  /** JDK dynamic proxy interface tuples covering all 21 infrastructure proxies. */
  public static final List<List<String>> PROXY_INTERFACE_TUPLES =
      List.of(
          List.of(BridgeConstant.CLASS_APPLICATION_LISTENER),
          List.of(BridgeConstant.CLASS_HANDLER_EXCEPTION_RESOLVER, BridgeConstant.CLASS_ORDERED),
          List.of(BridgeConstant.CLASS_WEB_MVC_CONFIGURER),
          List.of(BridgeConstant.CLASS_HANDLER_METHOD_ARGUMENT_RESOLVER),
          List.of(BridgeConstant.CLASS_HANDLER_METHOD_RETURN_VALUE_HANDLER),
          List.of(BridgeConstant.CLASS_JAKARTA_FILTER),
          List.of(BridgeConstant.CLASS_JAVAX_FILTER),
          List.of(BridgeConstant.CLASS_SECURITY_CUSTOMIZER),
          List.of(BridgeConstant.CLASS_AUTHENTICATION_ENTRY_POINT),
          List.of(BridgeConstant.CLASS_ACCESS_DENIED_HANDLER),
          List.of(BridgeConstant.CLASS_LOCALE_RESOLVER),
          List.of(BridgeConstant.CLASS_AUDITOR_AWARE),
          List.of(BridgeConstant.CLASS_CLIENT_HTTP_REQUEST_INTERCEPTOR),
          List.of(BridgeConstant.CLASS_TASK_DECORATOR),
          List.of(BridgeConstant.CLASS_TRANSACTION_CALLBACK),
          List.of(BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION),
          List.of(BridgeConstant.CLASS_REST_CLIENT_EXCHANGE_FUNCTION),
          List.of(CLASS_HANDSHAKE_INTERCEPTOR),
          List.of(
              io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant
                  .CLASS_CHANNEL_INTERCEPTOR),
          List.of(BridgeConstant.CLASS_WEBSOCKET_MESSAGE_BROKER_CONFIGURER),
          List.of(BridgeConstant.CLASS_SMART_INSTANTIATION_AWARE_BPP),
          List.of(BridgeConstant.CLASS_STREAMING_RESPONSE_BODY));

  /** Spring, Security, and Tomcat internal classes accessed reflectively by framework bridges. */
  public static final List<String> BRIDGE_REFLECTION_CLASS_NAMES =
      List.of(
          CLASS_EVENT_LISTENER_PROCESSOR,
          CLASS_ASPECTJ_AUTO_PROXY_CREATOR,
          CLASS_EXCEPTION_RESOLVER_COMPOSITE,
          BridgeConstant.CLASS_HTTP_SECURITY,
          CLASS_HEADERS_CONFIGURER,
          CLASS_AUTH_REQUESTS_CONFIGURER,
          CLASS_CSRF_CONFIGURER,
          CLASS_SESSION_MGMT_CONFIGURER,
          CLASS_EXCEPTION_HANDLING_CONFIGURER,
          BridgeConstant.CLASS_FILTER_CHAIN_PROXY,
          BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_MAPPING,
          BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_ADAPTER,
          BridgeConstant.CLASS_REQUEST_MAPPING_INFO,
          BridgeConstant.CLASS_BINDER,
          BridgeConstant.CLASS_AUTO_CONFIGURATION_PACKAGES,
          BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES,
          BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN,
          BridgeConstant.CLASS_RELOADABLE_MESSAGE_SOURCE,
          BridgeConstant.CLASS_TRANSACTION_TEMPLATE,
          BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER,
          BridgeConstant.CLASS_REST_CLIENT,
          CLASS_TOMCAT_APP_CONTEXT_FACADE,
          CLASS_TOMCAT_APP_CONTEXT,
          CLASS_TOMCAT_STANDARD_CONTEXT,
          CLASS_TOMCAT_FILTER_CONFIG,
          BridgeConstant.CLASS_STREAMING_RESPONSE_BODY);

  /** Key name for Reflective GeneratedFiles resource method. */
  public static final String METHOD_GET_GENERATED_FILES = "getGeneratedFiles";

  /** Key name for Spring AOT GeneratedFiles#addResourceFile. */
  public static final String METHOD_ADD_RESOURCE_FILE = "addResourceFile";

  /** Key name for Spring AOT RuntimeHints provider method on GenerationContext. */
  public static final String METHOD_GET_RUNTIME_HINTS = "getRuntimeHints";

  /** Reflective AutoConfigurationPackages#get static method name. */
  public static final String METHOD_GET_PACKAGES = "get";

  /** Reflective EntityScanPackages#getPackageNames method name. */
  public static final String METHOD_GET_PACKAGE_NAMES = "getPackageNames";

  /** System message key prefix for native image package-to-class index entries. */
  public static final String EQUALS_SEPARATOR = "=";

  /** Diagnostic log when AOT index is written during build-time AOT processing. */
  public static final String LOG_AOT_INDEX_WRITTEN =
      "Generated {} with {} base package entries for GraalVM native image discovery";

  /** Diagnostic log when AOT index resource cannot be written or loaded. */
  public static final String LOG_AOT_INDEX_IO_ERROR =
      "Could not process AOT discovery index {}: {}";

  /** System property allowing applications to declare custom packages for AOT discovery. */
  public static final String PROPERTY_AOT_SCAN_PACKAGES = "spring.nwvmc.aot.scan-packages";

  /** Package prefix for JDK internal types excluded from custom reflection hints. */
  public static final String PREFIX_JAVA_PACKAGE = "java.";

  /** Default base packages scanned for @AutoRestController and @Entity definitions during AOT. */
  public static final List<String> DEFAULT_SCAN_PACKAGES =
      List.of(CommonConstant.BASE_SCAN_PACKAGE, BridgeConstant.PACKAGE_COM_EXAMPLE);

  /** Full reflection member categories applied to dynamic entities, DTOs, and properties. */
  public static final MemberCategory[] FULL_REFLECTION_CATEGORIES = {
    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS,
    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
    MemberCategory.INVOKE_PUBLIC_METHODS,
    MemberCategory.INVOKE_DECLARED_METHODS,
    MemberCategory.DECLARED_FIELDS
  };

  /** Reflection member categories applied to controller interfaces. */
  public static final MemberCategory[] INTERFACE_REFLECTION_CATEGORIES = {
    MemberCategory.INVOKE_PUBLIC_METHODS,
    MemberCategory.INVOKE_DECLARED_METHODS
  };

  /** Core framework configuration, bridge, response, and handler classes requiring AOT hints. */
  @SuppressWarnings(CommonConstant.SUPPRESS_REMOVAL)
  public static final List<Class<?>> CORE_REFLECTION_TYPES =
      List.of(
          ControllerToApiProperties.class,
          AiEngineProperties.class,
          AopAuditProperties.class,
          AwsS3StorageProperties.class,
          CacheEngineProperties.class,
          CaffeineProperties.class,
          DateTimeFormatProperties.class,
          DevStudioProperties.class,
          FileStorageProperties.class,
          GoogleCloudStorageProperties.class,
          HumanPolicyConfigurationProperties.class,
          I18nLocalizationProperties.class,
          LocalStorageProperties.class,
          QueryGuardrailProperties.class,
          RealtimeStreamingProperties.class,
          RedisCacheProperties.class,
          SecurityPolicyProperties.class,
          SubResourceRoutingProperties.class,
          BaseAuditEntity.class,
          ValidationErrorDetail.class,
          ReflectiveInvocationRequestDto.class,
          ApiResponse.class,
          PageResponse.class,
          AutoApiController.class,
          ControllerProxyInvocationHandler.class,
          CustomContainerErrorController.class,
          GlobalExceptionHandler.class,
          ServletFilterExceptionHandler.class,
          AutoCacheAspect.class,
          EntityAuditTrailAspect.class,
          ExecutionProfilingAspect.class,
          IdempotencyAspect.class,
          DataSourceRoutingAspect.class,
          DistributedLockAspect.class,
          RateLimitingFilter.class,
          RequestTimeZoneFilter.class,
          TraceIdFilter.class,
          JwtAuthenticationFilter.class,
          TenantResolutionFilter.class,
          PureJavaSpringBootstrapBridge.class,
          FrameworkConstructorResolverBridge.class,
          SpringMvcEndpointBridge.class,
          SecurityFilterChainBridge.class,
          SecurityCustomizerProxyBridge.class,
          EntityDomainEventRoutingBridge.class,
          SpringEcosystemCustomizerRegistryHelper.class,
          DatabaseRbacSnapshotLoaderHelper.class,
          DynamicDatabaseRbacProviderHelper.class,
          DatabaseRbacCacheInvalidationListener.class,
          DeveloperFriendlyDiagnosticsHelper.class,
          PureJavaBeanRegistrarBridge.class,
          PureJavaPropertiesBinderBridge.class,
          DynamicControllerProxyRegistrarHelper.class,
          DynamicJpaExecutionHelper.class,
          DynamicJpaAnalyticsAndExportHelper.class,
          DynamicJpaWorkflowHelper.class,
          DistributedLockManagerHelper.class,
          IdempotencyManagerHelper.class,
          DynamicGraphQLExecutionHelper.class,
          SseEmitterRegistryHelper.class,
          WebhookDispatcherHelper.class,
          FileStorageController.class,
          LocalDiskStorageProvider.class,
          AwsS3StorageProvider.class,
          GoogleCloudStorageProvider.class,
          AiNaturalLanguageQueryParserHelper.class,
          DevStudioHtmlBuilderHelper.class,
          ControllerEjectionHelper.class,
          OpenApiDynamicPathsUtil.class,
          FrameworkVersionUtil.class,
          io.github.natswarchuan.autoconfigure.NwvmcBeanDefinitionRegistrar.class,
          AutoResolverTargetGuardUtil.class,
          NestedJarScannerUtil.class,
          PropertyKeySuggestionUtil.class,
          PureJavaContextTrackerUtil.class,
          StringDistanceUtil.class,
          io.github.natswarchuan.module.storage.helper.GcsOAuthTokenHelper.class,
          io.github.natswarchuan.module.storage.util.GcsHttpTransportUtil.class,
          io.github.natswarchuan.module.storage.util.GcsSignedUrlV4Util.class,
          io.github.natswarchuan.module.storage.dto.GcsCachedTokenDto.class,
          io.github.natswarchuan.module.storage.util.LocalStorageSignatureUtil.class,
          io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto.class,
          io.github.natswarchuan.module.storage.dto.SignedDownloadExecutionContextDto.class,
          io.github.natswarchuan.module.storage.dto.BoundedByteHttpResponseDto.class,
          io.github.natswarchuan.module.storage.helper.FileStorageSignedDownloadHelper.class,
          io.github.natswarchuan.module.cluster.provider.RedisIdempotencyStoreProvider.class,
          io.github.natswarchuan.module.cluster.provider.RedisRateLimiterProvider.class,
          io.github.natswarchuan.module.cluster.provider.RedisDistributedLockProvider.class,
          io.github.natswarchuan.module.cluster.provider.RedisAuditTrailStoreProvider.class,
          io.github.natswarchuan.module.cluster.helper.RedisRealtimePubSubBroadcasterHelper.class,
          io.github.natswarchuan.module.cache.util.RedisPubSubBridgeUtil.class,
          io.github.natswarchuan.module.cache.util.TwoTierCacheInvalidationUtil.class,
          io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper.class,
          io.github.natswarchuan.module.cache.dto.CacheInvalidationMessageDto.class,
          io.github.natswarchuan.module.cache.util.SpringCacheRedisTtlUtil.class,
          io.github.natswarchuan.module.event.util.OutboxCloudEventBridgeUtil.class,
          io.github.natswarchuan.module.event.dto.OutboxDispatchContextDto.class,
          io.github.natswarchuan.module.schema.util.TanStackQueryCodegenUtil.class,
          io.github.natswarchuan.module.integration.util.ThirdPartySsrfGuardUtil.class,
          io.github.natswarchuan.module.webhook.dto.WebhookTimestampVerifyRequestDto.class,
          io.github.natswarchuan.exception.ServiceUnavailableBusinessException.class,
          io.github.natswarchuan.common.util.StartupHardeningDiagnosticsUtil.class,
          io.github.natswarchuan.common.util.RateLimitBucketPolicyUtil.class);

  /** Reflective JDK/AOT streaming return type name registered without Spring imports. */
  public static final String CLASS_STREAMING_RESPONSE_BODY_HINT =
      BridgeConstant.CLASS_STREAMING_RESPONSE_BODY;

  /** Log message when starting AOT runtime hints registration. */
  public static final String LOG_START_REGISTER_HINTS =
      "Starting GraalVM AOT RuntimeHints registration for classLoader={}";

  /** Log message when completing AOT runtime hints registration. */
  public static final String LOG_FINISH_REGISTER_HINTS =
      "Finished GraalVM AOT RuntimeHints registration: controllers={}, entities={}";
}
