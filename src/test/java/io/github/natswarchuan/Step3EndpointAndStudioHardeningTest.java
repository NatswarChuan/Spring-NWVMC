package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.common.util.ResponsePayloadWriterUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.fixture.SampleStep3PublicBroadcastFixture;
import io.github.natswarchuan.fixture.SampleStep3RecordingStompTemplate;
import io.github.natswarchuan.fixture.SampleStep3RecordingWebhookTransport;
import io.github.natswarchuan.fixture.SampleStep3SecuredFixture;
import io.github.natswarchuan.fixture.SampleStep3SparseWebhookFixture;
import io.github.natswarchuan.module.datasource.controller.MultiDatabaseHealthCheckController;
import io.github.natswarchuan.module.datasource.helper.MultiPlatformDataSourceRegistryHelper;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.graphql.controller.GraphQLDynamicApiController;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.realtime.websocket.listener.EntityEventWebSocketBroadcasterListener;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketSecurityUtil;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.exception.StoragePayloadLimitExceededException;
import io.github.natswarchuan.module.storage.helper.StorageAwsSigV4Helper;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import io.github.natswarchuan.module.storage.helper.StorageValidationHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.timetravel.controller.TimeTravelDynamicApiController;
import io.github.natswarchuan.module.tracing.controller.TraceContextSystemApiController;
import io.github.natswarchuan.module.tracing.helper.W3cTraceContextPropagatorHelper;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import io.github.natswarchuan.module.webhook.helper.WebhookHmacSignerHelper;
import io.github.natswarchuan.module.webhook.listener.EntityEventWebhookDispatcherListener;
import io.github.natswarchuan.module.webhook.util.WebhookSsrfGuardUtil;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 3 verification suite covering concrete controller gating, GraphQL limits, WebSocket/Webhook
 * least-privilege detached masking & SSRF, storage byte/CRLF/SigV4 guards, HSTS, and Dev Studio.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 3 Controller, GraphQL, WebSocket, Webhook, Storage, HSTS & Studio Hardening")
public class Step3EndpointAndStudioHardeningTest {

  @AfterEach
  public void cleanUpContexts() {
    SecurityContextHolderBridge.clearContext();
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Concrete controllers fail closed when anonymous callers probe protected endpoints")
  public void concreteControllers_RejectAnonymousAccessWhenProtected() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setEnabled(true);
    props.getSecurity().setRequireAuthenticatedApiPaths(true);
    props.getStudio().setEnabled(false);
    props.getStudio().setDemoTokenEndpointEnabled(false);
    SecurityContextHolderBridge.clearContext();

    final TimeTravelDynamicApiController timeTravel = new TimeTravelDynamicApiController(null, props);
    assertThatThrownBy(() -> timeTravel.getHistoricalSnapshot("SampleStep3SecuredFixture", UuidUtil.generateUuidV7(), null))
        .isInstanceOf(UnauthorizedBusinessException.class);
    final MultiDatabaseHealthCheckController dbHealth =
        new MultiDatabaseHealthCheckController(new MultiPlatformDataSourceRegistryHelper(), props);
    assertThatThrownBy(dbHealth::getDatabaseClustersHealth).isInstanceOf(UnauthorizedBusinessException.class);
    final TraceContextSystemApiController traceController = new TraceContextSystemApiController(props);
    assertThatThrownBy(traceController::getActiveTraceContext).isInstanceOf(UnauthorizedBusinessException.class);
    final FileStorageController storageController = new FileStorageController(null, props);
    assertThatThrownBy(() -> storageController.fileExists("sample.txt")).isInstanceOf(UnauthorizedBusinessException.class);
  }

  @Test
  @DisplayName("GraphQL guards enforce depth limits and fail-closed schema introspection toggle")
  public void graphqlGuards_EnforceDepthLimitsAndDisabledIntrospection() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setGraphqlMaxQueryDepth(6);
    props.getSecurity().setGraphqlIntrospectionEnabled(false);

    assertThatThrownBy(
            () ->
                GraphQLQueryGuardUtil.assertQueryWithinLimits(
                    "query { a { b { c { d { e { f { g { id } } } } } } } }", props))
        .isInstanceOf(InvalidParameterException.class);

    final GraphQLDynamicApiController controller =
        new GraphQLDynamicApiController(null, null, props);
    assertThatThrownBy(controller::getGraphQLSchema)
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("WebSocket restricts default origins to loopback and masks broadcast payloads anonymously")
  public void webSocketGuards_RestrictLoopbackOriginsAndAnonymizeBroadcasts() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    assertThat(WebSocketSecurityUtil.resolveAllowedOriginPatterns(props))
        .doesNotContain("*");

    SecurityContextHolderBridge.setAuthentication("admin", null, Set.of("ROLE_ADMIN"));
    final SampleStep3RecordingStompTemplate stomp = new SampleStep3RecordingStompTemplate();
    final FieldSecurityMaskingHelper maskingHelper = new FieldSecurityMaskingHelper(props, null, null);
    final EntityEventWebSocketBroadcasterListener listener =
        new EntityEventWebSocketBroadcasterListener(
            new WebSocketEntityBroadcasterHelper(stomp), maskingHelper);

    final SampleStep3SecuredFixture entity =
        SampleStep3SecuredFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .plainTitle("Public Item")
            .internalSecret("TOP_SECRET_COST")
            .build();
    listener.onEntityCreated(
        new EntityCreatedEvent<>(entity, SampleStep3SecuredFixture.class, "trace-ws-1"));
    assertThat(stomp.payloads).isEmpty();

    final SampleStep3PublicBroadcastFixture publicEntity =
        SampleStep3PublicBroadcastFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .plainTitle("Public Item")
            .internalSecret("TOP_SECRET_COST")
            .build();
    listener.onEntityCreated(
        new EntityCreatedEvent<>(
            publicEntity, SampleStep3PublicBroadcastFixture.class, "trace-ws-2"));

    assertThat(stomp.payloads).hasSize(1);
    final SampleStep3PublicBroadcastFixture broadcastCopy =
        (SampleStep3PublicBroadcastFixture) stomp.payloads.get(0);
    assertThat(broadcastCopy.getPlainTitle()).isEqualTo("Public Item");
    assertThat(broadcastCopy.getInternalSecret()).isEqualTo("******");
    assertThat(publicEntity.getInternalSecret()).isEqualTo("TOP_SECRET_COST");
  }

  @Test
  @DisplayName("Webhook enforces events(), sparse mode, secretHeader, least-privilege masking, async & SSRF")
  public void webhookListener_EnforcesEventsSparseSecretHeaderLeastPrivilegeMaskAndSsrf()
      throws Exception {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final FieldSecurityMaskingHelper masking = new FieldSecurityMaskingHelper(props, null, null);
    final SampleStep3RecordingWebhookTransport transport =
        new SampleStep3RecordingWebhookTransport();
    final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    final WebhookDispatcherHelper dispatcher =
        new WebhookDispatcherHelper(new WebhookHmacSignerHelper(), mapper, transport);
    dispatcher.registerSubscription(
        WebhookSubscriptionDto.builder()
            .endpointUrl("https://93.184.216.34/events")
            .secretKey("webhook-signing-secret-123")
            .targetEntity("*")
            .subscribedEvents(List.of("CREATED", "UPDATED", "STATE_CHANGED"))
            .active(true)
            .build());

    final EntityEventWebhookDispatcherListener listener =
        new EntityEventWebhookDispatcherListener(dispatcher, masking);
    SecurityContextHolderBridge.setAuthentication("admin", null, Set.of("ROLE_ADMIN"));

    final SampleStep3SecuredFixture fullEntity =
        SampleStep3SecuredFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .plainTitle("Widget")
            .internalSecret("DO_NOT_LEAK")
            .build();
    listener.handleEntityUpdated(
        new EntityUpdatedEvent<>(fullEntity, SampleStep3SecuredFixture.class, "trace-wh-0"));
    assertThat(transport.capturedRequests).isEmpty();

    listener.handleEntityCreated(
        new EntityCreatedEvent<>(fullEntity, SampleStep3SecuredFixture.class, "trace-wh-1"));
    transport.awaitCapturedCount(1);
    assertThat(transport.capturedRequests).hasSize(1);
    final WebhookDispatchRequestDto fullReq = transport.capturedRequests.get(0);
    assertThat(fullReq.getSecretHeader()).isEqualTo("X-Custom-Sig");
    final JsonNode fullJson = mapper.readTree(fullReq.getSerializedJson());
    assertThat(fullJson.path("data").path("internalSecret").asText()).isEqualTo("******");

    final SampleStep3SparseWebhookFixture sparseEntity =
        SampleStep3SparseWebhookFixture.builder()
            .id(UuidUtil.generateUuidV7())
            .code("SP-01")
            .confidentialNote("SECRET_SPARSE")
            .build();
    listener.handleEntityCreated(
        new EntityCreatedEvent<>(
            sparseEntity, SampleStep3SparseWebhookFixture.class, "trace-wh-2"));
    transport.awaitCapturedCount(2);
    assertThat(transport.capturedRequests).hasSize(2);
    final WebhookDispatchRequestDto sparseReq = transport.capturedRequests.get(1);
    assertThat(sparseReq.getSecretHeader()).isEqualTo("X-Sparse-Sig");
    final JsonNode sparseJson = mapper.readTree(sparseReq.getSerializedJson());
    assertThat(sparseJson.path("data").path("entityName").asText())
        .isEqualTo("SampleStep3SparseWebhookFixture");
    assertThat(sparseJson.path("data").has("confidentialNote")).isFalse();

    assertThatThrownBy(() -> WebhookSsrfGuardUtil.validateRegistrationEndpoint("https://app.localhost/hook", false))
        .isInstanceOf(WebhookDeliveryException.class);
    assertThatThrownBy(() -> WebhookSsrfGuardUtil.validateRegistrationEndpoint("https://printer.local/hook", false))
        .isInstanceOf(WebhookDeliveryException.class);
    assertThatThrownBy(() -> WebhookSsrfGuardUtil.validateRegistrationEndpoint("http://[::ffff:127.0.0.1]/hook", false))
        .isInstanceOf(WebhookDeliveryException.class);
  }

  @Test
  @DisplayName("Storage enforces actual buffer length, CRLF-safe disposition, and RFC 3986 SigV4")
  public void storageGuards_EnforceActualBytesDispositionAndSigV4Rfc3986() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getStorage().setMaxFileSize(64L);
    final StorageValidationHelper validationHelper =
        new StorageValidationHelper(props.getStorage(), new StoragePathSanitizerHelper());
    final FileUploadRequestDto spoofedSize = FileUploadRequestDto.builder()
        .originalFileName("doc.pdf").sizeBytes(10L).contentBytes(new byte[256]).build();
    assertThatThrownBy(() -> validationHelper.validateUploadRequest(spoofedSize))
        .isInstanceOf(StoragePayloadLimitExceededException.class);
    assertThat(ResponsePayloadWriterUtil.sanitizeDispositionFilename("evil\r\nSet-Cookie: a.pdf"))
        .doesNotContain("\r").doesNotContain("\n").doesNotContain("\"");
    assertThat(new StorageAwsSigV4Helper(new StorageChecksumHelper()).urlEncode("a b~c*d"))
        .isEqualTo("a%20b~c%2Ad");
  }

  @Test
  @DisplayName("TraceIdFilter emits HSTS only on trusted HTTPS or native HTTPS scheme")
  public void traceIdFilter_EmitsHstsOnlyForTrustedHttps() throws Exception {
    final ControllerToApiProperties untrustedProps = new ControllerToApiProperties();
    untrustedProps.getSecurity().setTrustForwardedHeaders(false);
    final MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/health");
    req.addHeader("X-Forwarded-Proto", "https");
    final MockHttpServletResponse respUntrusted = new MockHttpServletResponse();
    new TraceIdFilter(new W3cTraceContextPropagatorHelper(), untrustedProps)
        .doFilterInternal(req, respUntrusted, new MockFilterChain());
    assertThat(respUntrusted.getHeader(SecurityConstant.HEADER_STRICT_TRANSPORT_SECURITY)).isNull();

    untrustedProps.getSecurity().setTrustForwardedHeaders(true);
    final MockHttpServletResponse respTrusted = new MockHttpServletResponse();
    new TraceIdFilter(new W3cTraceContextPropagatorHelper(), untrustedProps)
        .doFilterInternal(req, respTrusted, new MockFilterChain());
    assertThat(respTrusted.getHeader(SecurityConstant.HEADER_STRICT_TRANSPORT_SECURITY))
        .isEqualTo(SecurityConstant.HEADER_VALUE_HSTS);
  }

  @Test
  @DisplayName("Dev Studio renders dynamic count & presets, res.ok error checks, and dir=ltr in RTL")
  public void devStudio_RendersDynamicCountPresetsResOkAndRtlIsolation() {
    LocaleContextUtil.setLocale(Locale.forLanguageTag("ar"));
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final DevStudioHtmlBuilderHelper studioHelper =
        new DevStudioHtmlBuilderHelper(new MessageHelper(), props);

    final String html =
        studioHelper.buildStudioHtml(
            Map.of("/api/v1/orders", "Order", "/api/v1/invoices", "Invoice"));
    assertThat(html).contains("<span id=\"studioEntityCount\" dir=\"ltr\"");
    assertThat(html).contains(">2</span>");
    assertThat(html).contains("loadPreset('GET','/api/v1/invoices','')");
    assertThat(html).contains("window.__STUDIO_PRIMARY_PATH__ = '/api/v1/invoices'");
    assertThat(html).doesNotContain("/api/v1/product-catalogs");
    assertThat(html).contains("if (!res.ok)");
    assertThat(html).contains("<input id=\"jwtTokenInput\" type=\"text\" dir=\"ltr\"");
    assertThat(html).contains("<input id=\"testInput\" type=\"text\" dir=\"ltr\"");
    assertThat(html).contains("<textarea id=\"testBody\" dir=\"ltr\"");
    assertThat(html).contains("<pre id=\"testOutput\" dir=\"auto\" aria-live=\"polite\">");
    assertThat(html).contains("code{direction:ltr;unicode-bidi:isolate;}");
  }
}
