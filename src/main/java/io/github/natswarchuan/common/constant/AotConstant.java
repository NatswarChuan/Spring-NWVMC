package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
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
import io.github.natswarchuan.config.properties.OAuth2ProviderProperties;
import io.github.natswarchuan.config.properties.OAuth2SecurityProperties;
import io.github.natswarchuan.config.properties.RealtimeStreamingProperties;
import io.github.natswarchuan.config.properties.RedisCacheProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.config.properties.SubResourceRoutingProperties;
import io.github.natswarchuan.core.bridge.EntityDomainEventRoutingBridge;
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
import io.github.natswarchuan.module.ai.helper.AiNaturalLanguageQueryParserHelper;
import io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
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

  /** System property allowing applications to declare custom packages for AOT discovery. */
  public static final String PROPERTY_AOT_SCAN_PACKAGES = "spring.nwvmc.aot.scan-packages";

  /** Package prefix for JDK internal types excluded from custom reflection hints. */
  public static final String PREFIX_JAVA_PACKAGE = "java.";

  /** Default base packages scanned for @AutoRestController and @Entity definitions during AOT. */
  public static final List<String> DEFAULT_SCAN_PACKAGES =
      List.of(
          CommonConstant.BASE_SCAN_PACKAGE,
          BridgeConstant.PACKAGE_COM_EXAMPLE,
          BridgeConstant.PACKAGE_IO_GITHUB);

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
          OAuth2ProviderProperties.class,
          OAuth2SecurityProperties.class,
          RealtimeStreamingProperties.class,
          RedisCacheProperties.class,
          SecurityPolicyProperties.class,
          SubResourceRoutingProperties.class,
          ApiResponse.class,
          PageResponse.class,
          AutoApiController.class,
          ControllerProxyInvocationHandler.class,
          CustomContainerErrorController.class,
          GlobalExceptionHandler.class,
          ServletFilterExceptionHandler.class,
          PureJavaSpringBootstrapBridge.class,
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
          StringDistanceUtil.class);

  /** Log message when starting AOT runtime hints registration. */
  public static final String LOG_START_REGISTER_HINTS =
      "Starting GraalVM AOT RuntimeHints registration for classLoader={}";

  /** Log message when completing AOT runtime hints registration. */
  public static final String LOG_FINISH_REGISTER_HINTS =
      "Finished GraalVM AOT RuntimeHints registration: controllers={}, entities={}";
}
