package io.github.natswarchuan.core.proxy.helper;


import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.module.ai.helper.AiNaturalLanguageQueryParserHelper;
import io.github.natswarchuan.module.ai.helper.DynamicEntityAiMetadataProviderHelper;
import io.github.natswarchuan.module.datasource.helper.DataSourceRoutingResolverHelper;
import io.github.natswarchuan.core.customsql.helper.CustomSqlExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicQueryParameterParserHelper;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityCloneSnapshotHelper;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.core.service.DynamicEntityAnalyticsWorkflowService;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.core.service.ChunkedBatchProcessingService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Aggregator bean bundling all runtime service, security, AI, realtime, custom SQL and dispatching helpers
 * required by {@link ControllerProxyInvocationHandler} instances.
 *
 * <p>Preserves strict adherence to SonarQube constructor parameter limits (at most 3 parameters).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@AutoComponent
@RequiredArgsConstructor
public final class ProxyInvocationDependenciesHelper {

  private final DynamicEntityCrudService crudService;
  private final DynamicEntityAnalyticsWorkflowService analyticsWorkflowService;
  private final DynamicQueryParameterParserHelper queryParserHelper;
  private final EntitySecurityEvaluatorHelper securityEvaluatorHelper;
  private final DynamicEntityMetricsHelper metricsHelper;
  private final SseEmitterRegistryHelper sseEmitterRegistryHelper;
  private final DynamicEntityAiMetadataProviderHelper aiMetadataProviderHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;
  private final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper;
  private final AiNaturalLanguageQueryParserHelper aiNaturalLanguageQueryParserHelper;
  private final ControllerProxyReadDispatcherHelper readDispatcherHelper;
  private final ControllerProxyWriteDispatcherHelper writeDispatcherHelper;
  private final EntityCloneSnapshotHelper cloneSnapshotHelper;
  private final HumanPolicyRegistryHelper humanPolicyRegistryHelper;
  private final CustomSqlExecutionHelper customSqlExecutionHelper;
  private final DataSourceRoutingResolverHelper dataSourceRoutingResolverHelper;
  private final TenantSecurityFilterHelper tenantSecurityFilterHelper;
  private final DynamicSchemaProjectionHelper schemaProjectionHelper;
  private final ChunkedBatchProcessingService batchProcessingService;
  private final io.github.natswarchuan.core.helper.CustomEndpointInvokerHelper customEndpointInvokerHelper;
  private final io.github.natswarchuan.core.helper.ControllerRateLimitEvaluatorHelper rateLimitEvaluatorHelper;
  private final io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper circuitBreakerHelper;
  private final io.github.natswarchuan.core.helper.EndpointFeatureFilterHelper endpointFeatureFilterHelper;
  private final io.github.natswarchuan.core.helper.DeclarativeRetryHelper retryHelper;
  private final io.github.natswarchuan.module.cache.http.helper.HttpCacheEvaluatorHelper httpCacheEvaluatorHelper;
  private final io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper diagnosticsHelper;
  private final io.github.natswarchuan.module.schema.helper.TypeScriptSchemaGeneratorHelper schemaGeneratorHelper;
  private final io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper devStudioRegistryHelper;
  private final io.github.natswarchuan.core.helper.CsvDataImportHelper csvDataImportHelper;
  private final io.github.natswarchuan.core.helper.JsonlDataImportHelper jsonlDataImportHelper;
  private final io.github.natswarchuan.core.helper.JsonlDataExportHelper jsonlDataExportHelper;
  private final io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper dynamicJpaAnalyticsAndExportHelper;
  private final io.github.natswarchuan.core.helper.JsonPatchEvaluatorHelper jsonPatchEvaluatorHelper;
  private final io.github.natswarchuan.core.helper.EntityDiffComparisonHelper entityDiffComparisonHelper;
  private final io.github.natswarchuan.subresource.helper.NestedSubResourceTraversalHelper nestedSubResourceTraversalHelper;
  private final io.github.natswarchuan.core.helper.EscapeHatchDispatchHelper escapeHatchDispatchHelper;
  private final ProxyIdempotencyGuardHelper proxyIdempotencyGuardHelper;
}
