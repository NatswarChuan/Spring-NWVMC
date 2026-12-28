package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.OpenApiOperationRequestDto;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.AutoBodyMethodArgumentResolver;
import io.github.natswarchuan.core.bridge.FrameworkConstructorResolverBridge;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.controller.CustomContainerErrorController;
import io.github.natswarchuan.core.util.EscapeHatchHandleUtil;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.cache.http.util.HttpVaryHeaderUtil;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.util.OutboxLeaseClaimUtil;
import io.github.natswarchuan.module.security.util.TenantIdentifierValidatorUtil;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.SampleProtectedEjectEntity;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.module.timetravel.provider.InMemoryAuditTrailStoreProvider;
import io.github.natswarchuan.module.webhook.util.WebhookIpRangeUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Focused regression tests covering {@code 0.1.6} hardening across Locale.ROOT, tenant allowlist,
 * CSV BOM neutralization, startup diagnostics, SSRF IPv6 blocks, strict media-type/413 checks,
 * container error statuses, Vary header merging, and audit-store bucket eviction.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public class Wave016HardeningRegressionTest {

  @Test
  public void testTurkishLocaleDoesNotBreakAsciiCaseFolding() throws Exception {
    final Locale previous = Locale.getDefault();
    Locale.setDefault(Locale.forLanguageTag("tr-TR"));
    try {
      final OpenApiOperationRequestDto opReq =
          OpenApiOperationRequestDto.builder()
              .tag("Items")
              .fullPath("/api/v1/items")
              .method(String.class.getMethod("toString"))
              .httpVerb("GET")
              .build();
      assertThat(OpenApiParameterSchemaUtil.buildUniqueOperationId(opReq))
          .doesNotContain("\u0131");
      assertThat(W3cTraceContextUtil.normalizeTo32Hex("00112233445566778899AABBCCDDEEFF"))
          .doesNotContain("\u0131");
      assertThat(W3cTraceContextUtil.resolveOrGenerate16HexSpanId("0011223344AABBII"))
          .doesNotContain("\u0131");
      final AutoBodyMethodArgumentResolver resolver =
          new AutoBodyMethodArgumentResolver(new ObjectMapper(), null);
      assertThat(resolver.isUnsupportedContentType("APPLICATION/JSON")).isFalse();
    } finally {
      Locale.setDefault(previous);
    }
  }

  @Test
  public void testTenantIdentifierValidatorRejectsTraversalAndWildcard() {
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("tenant-novamart-01")).isTrue();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("..")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("tenantA/../tenantB")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("a\\b")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("*")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("a?b")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("a\u0000b")).isFalse();
    assertThat(TenantIdentifierValidatorUtil.isValidTenantId("x".repeat(65))).isFalse();
  }

  @Test
  public void testCsvBomAndUnicodeWhitespaceAndHierarchyExport() {
    assertThat(CsvExportFormattingUtil.neutralizeFormulaInjection("\uFEFF=CMD()"))
        .startsWith("'");
    assertThat(CsvExportFormattingUtil.neutralizeFormulaInjection("\u00A0+1"))
        .startsWith("'");
    final List<Field> fields =
        CsvExportFormattingUtil.collectExportableFields(SampleProtectedEjectEntity.class);
    final List<String> names = fields.stream().map(Field::getName).toList();
    assertThat(names).contains("title", "grossAmountCents").doesNotContain("id");
  }

  @Test
  public void testStartupFailureAnalysisUsesExactPlaceholderAndClassName() {
    final String[] jwt =
        StartupFailureAnalysisUtil.analyzeFailure(
            new IllegalArgumentException("Could not resolve placeholder 'JWT_SECRET' in value"));
    assertThat(jwt).isNotNull();
    assertThat(jwt[1]).contains("\"-Dspring-boot.run.profiles=dev\"");

    final String[] unrelated =
        StartupFailureAnalysisUtil.analyzeFailure(
            new IllegalArgumentException("Could not resolve placeholder 'MY_DB_USERNAME_FOO'"));
    assertThat(unrelated).isNull();
  }

  @Test
  public void testWebhookIpRangeBlocksLocalNat64AndDeprecatedCompat() throws Exception {
    final InetAddress localNat64 = InetAddress.getByName("64:ff9b:1::1");
    assertThat(WebhookIpRangeUtil.isRestrictedNetworkAddress(localNat64, true)).isTrue();
    final InetAddress compat = InetAddress.getByName("::1.2.3.4");
    assertThat(WebhookIpRangeUtil.isRestrictedNetworkAddress(compat, true)).isTrue();
    final InetAddress loopback = InetAddress.getByName("::1");
    assertThat(WebhookIpRangeUtil.isRestrictedNetworkAddress(loopback, true)).isFalse();
  }

  @Test
  public void testAutoBodyStrictMediaTypeAnd413Limit() {
    final AutoBodyMethodArgumentResolver resolver =
        new AutoBodyMethodArgumentResolver(new ObjectMapper(), null);
    assertThat(resolver.isUnsupportedContentType("application/json")).isFalse();
    assertThat(resolver.isUnsupportedContentType("application/json; charset=UTF-8")).isFalse();
    assertThat(resolver.isUnsupportedContentType("application/merge-patch+json")).isFalse();
    assertThat(resolver.isUnsupportedContentType("text/plain; json")).isTrue();
    final MockHttpServletRequest oversized = new MockHttpServletRequest();
    oversized.setContent(new byte[10 * 1024 * 1024 + 16]);
    assertThatThrownBy(() -> resolver.readRequestBody(oversized))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.PAYLOAD_TOO_LARGE));
  }

  @Test
  public void testCustomContainerErrorControllerMapsExtendedStatuses() {
    final CustomContainerErrorController controller = new CustomContainerErrorController();
    assertThat(controller.resolveErrorCode(StandardHttpStatus.CONFLICT)).isNotBlank();
    assertThat(controller.resolveErrorCode(StandardHttpStatus.NOT_ACCEPTABLE)).endsWith("406");
    assertThat(controller.resolveErrorCode(StandardHttpStatus.PRECONDITION_FAILED)).endsWith("412");
    assertThat(controller.resolveErrorCode(StandardHttpStatus.UNPROCESSABLE_ENTITY)).endsWith("422");
    assertThat(controller.resolveErrorCode(StandardHttpStatus.BAD_GATEWAY)).endsWith("502");
    assertThat(controller.resolveErrorCode(StandardHttpStatus.GATEWAY_TIMEOUT)).endsWith("504");
  }

  @Test
  public void testHttpVaryHeaderUtilMergesCaseInsensitively() {
    final Map<String, String> merged = new LinkedHashMap<>();
    HttpVaryHeaderUtil.addVaryTokens(merged, "Origin, authorization");
    HttpVaryHeaderUtil.addVaryTokens(merged, "Authorization, Accept-Language, X-Tenant-ID");
    assertThat(merged.values())
        .containsExactly("Origin", "authorization", "Accept-Language", "X-Tenant-ID");
  }

  @Test
  public void testInMemoryAuditStoreEvictsEmptyBuckets() {
    final InMemoryAuditTrailStoreProvider store = new InMemoryAuditTrailStoreProvider();
    final UUID firstId = UUID.randomUUID();
    store.recordAudit(
        EntityAuditRecordDto.builder()
            .entityType("Order")
            .entityId(firstId.toString())
            .build());
    for (int i = 1; i < TimeTravelConstant.MAX_IN_MEMORY_AUDIT_ENTRIES; i++) {
      store.recordAudit(
          EntityAuditRecordDto.builder()
              .entityType("Order")
              .entityId(UUID.randomUUID().toString())
              .build());
    }
    final UUID lastId = UUID.randomUUID();
    store.recordAudit(
        EntityAuditRecordDto.builder()
            .entityType("Order")
            .entityId(lastId.toString())
            .build());
    assertThat(store.findAuditRecords("Order", firstId)).isEmpty();
    assertThat(store.findAuditRecords("Order", lastId)).hasSize(1);
  }

  @Test
  public void testAopProxyabilityChecksExtendedAnnotations() {
    assertThatThrownBy(
            () -> AopTargetProxyabilityValidatorUtil.assertProxyableAopTarget(SampleFinalRatedBean.class))
        .isInstanceOf(InvalidConfigurationException.class);
  }

  @Test
  public void testServiceOverrideResolvesOverloadedParameterTypes() throws Throwable {
    final SampleOverloadedOverrideService service = new SampleOverloadedOverrideService();
    final UUID targetId = UUID.randomUUID();
    final MethodHandle uuidHandle =
        EscapeHatchHandleUtil.findCompatibleOverrideHandle(
            SampleOverloadedOverrideService.class, "find", new Class<?>[] {UUID.class});
    final MethodHandle stringHandle =
        EscapeHatchHandleUtil.findCompatibleOverrideHandle(
            SampleOverloadedOverrideService.class, "find", new Class<?>[] {String.class});
    assertThat(uuidHandle).isNotNull();
    assertThat(stringHandle).isNotNull();
    assertThat(EscapeHatchHandleUtil.invokeTargetMethodHandle(uuidHandle, service, new Object[] {targetId}))
        .isEqualTo("UUID:" + targetId);
    assertThat(EscapeHatchHandleUtil.invokeTargetMethodHandle(stringHandle, service, new Object[] {"SKU-9"}))
        .isEqualTo("STR:SKU-9");
  }

  @Test
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public void testOutboxEligibleQueryExcludesSkippedFromHeadOfLineBlocking() {
    assertThat(EventConstant.JPQL_SELECT_ELIGIBLE_OUTBOX)
        .contains("NOT IN (:publishedStatus, :skippedStatus)");
    final EntityManager entityManager = mock(EntityManager.class);
    final TypedQuery<OutboxEvent> query = mock(TypedQuery.class);
    when(entityManager.createQuery(EventConstant.JPQL_SELECT_ELIGIBLE_OUTBOX, OutboxEvent.class))
        .thenReturn(query);
    when(query.setParameter(anyString(), any())).thenReturn(query);
    when(query.setMaxResults(anyInt())).thenReturn(query);
    when(query.getResultList()).thenReturn(List.of());

    final List<OutboxEvent> result = OutboxLeaseClaimUtil.fetchEligibleEvents(entityManager, Instant.now());
    assertThat(result).isEmpty();
    verify(query)
        .setParameter(eq(EventConstant.PARAM_SKIPPED_STATUS), eq(EventConstant.OUTBOX_STATUS_SKIPPED));
  }

  @Test
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public void testDevStudioHtmlBuilderUsesInjectedRuntimeContextEnvironment() {
    final Constructor<?>[] candidates =
        FrameworkConstructorResolverBridge.selectCandidateConstructors(
            DevStudioHtmlBuilderHelper.class);
    assertThat(candidates).isNotNull().hasSize(1);
    assertThat(candidates[0].getParameterCount()).isEqualTo(3);
    assertThat(candidates[0].getParameterTypes()[2]).isEqualTo(RuntimeContext.class);

    final Object previous = BridgeConstant.ACTIVE_ENVIRONMENT.get();
    final MockEnvironment staticEnv =
        new MockEnvironment().withProperty("springdoc.swagger-ui.enabled", "true");
    final MockEnvironment owningEnv =
        new MockEnvironment().withProperty("springdoc.swagger-ui.enabled", "false");
    final RuntimeContext runtimeContext = mock(RuntimeContext.class);
    when(runtimeContext.containsBean(BridgeConstant.BEAN_ENVIRONMENT)).thenReturn(true);
    when(runtimeContext.getBean(BridgeConstant.BEAN_ENVIRONMENT)).thenReturn(owningEnv);
    BridgeConstant.ACTIVE_ENVIRONMENT.set(staticEnv);
    try {
      final DevStudioHtmlBuilderHelper helper =
          new DevStudioHtmlBuilderHelper(
              new MessageHelper(), new ControllerToApiProperties(), runtimeContext);
      final String html = helper.buildStudioHtml(Map.of());
      assertThat(html).doesNotContain(DevStudioConstant.URL_SWAGGER_UI);
    } finally {
      BridgeConstant.ACTIVE_ENVIRONMENT.set(previous);
    }
  }
}
