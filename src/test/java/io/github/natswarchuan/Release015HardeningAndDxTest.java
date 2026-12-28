package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.AutoBodyTypeAndValidationUtil;
import io.github.natswarchuan.common.util.EntityFailFastValidatorUtil;
import io.github.natswarchuan.common.util.SpelExpressionEvaluationUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.helper.CustomEndpointInvokerHelper;
import io.github.natswarchuan.exception.CustomEndpointInvocationException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.fixture.Release015BadOwnerFixture;
import io.github.natswarchuan.fixture.Release015BadSlugFixture;
import io.github.natswarchuan.fixture.Release015TypoEndpointFixture;
import io.github.natswarchuan.fixture.SampleStep3PublicBroadcastFixture;
import io.github.natswarchuan.fixture.SampleStep3RecordingStompTemplate;
import io.github.natswarchuan.fixture.SampleStep3SecuredFixture;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryParserUtil;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.util.ControllerEjectionGeneratorUtil;
import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Focused verification suite covering Spring-NWVMC 0.1.5 security, DX, fail-fast, GraphQL,
 * WebSocket, Studio, and ejection hardening.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@DisplayName("Release 0.1.5 Hardening & DX Tests")
public class Release015HardeningAndDxTest {

  @AfterEach
  public void cleanUp() {
    TenantContextHolder.clear();
    SpelExpressionEvaluationUtil.setFailFastMissingParameters(false);
  }

  @Test
  @DisplayName("Multi-tenant WebSocket broadcast fails closed when tenant context is absent")
  public void multiTenantBroadcast_FailsClosedWhenTenantMissing() {
    final SampleStep3RecordingStompTemplate stomp = new SampleStep3RecordingStompTemplate();
    final WebSocketEntityBroadcasterHelper broadcaster = new WebSocketEntityBroadcasterHelper(stomp);
    assertThat(
            broadcaster.buildTopicDestination(SampleStep3SecuredFixture.class, "ENTITY_CREATED"))
        .isNull();
    TenantContextHolder.setTenantId("tenant-acme");
    assertThat(
            broadcaster.buildTopicDestination(SampleStep3SecuredFixture.class, "ENTITY_CREATED"))
        .isEqualTo("/topic/tenant-acme/samplestep3securedfixture/created");
    assertThat(
            broadcaster.buildTopicDestination(
                SampleStep3PublicBroadcastFixture.class, "ENTITY_CREATED"))
        .isEqualTo("/topic/samplestep3publicbroadcastfixture/created");
  }

  @Test
  @DisplayName("Ejection places migration checklist separately from compilable Java files")
  public void ejectionBundle_SeparatesMigrationChecklistFromJavaSources() {
    final var bundle =
        ControllerEjectionGeneratorUtil.generateEjectedBundle(
            SampleStep3PublicBroadcastFixture.class, "/api/v1/public-items", "com.demo.api");
    assertThat(bundle.getGeneratedFiles()).hasSize(5);
    assertThat(bundle.getGeneratedFiles().keySet())
        .allSatisfy(name -> assertThat(name).endsWith(".java"));
    assertThat(bundle.getMigrationChecklist())
        .isNotBlank()
        .contains("Migration Checklist")
        .contains("SampleStep3PublicBroadcastFixture");
  }

  @Test
  @DisplayName("Startup fail-fast rejects missing ownerField, sourceField, and endpoint typos")
  public void startupFailFast_RejectsTypoEndpointAndMissingEntityFields() {
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateControllerAnnotations(
                    Release015TypoEndpointFixture.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("Did you mean");
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    Release015BadOwnerFixture.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("ghostOwner");
    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    Release015BadSlugFixture.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("ghostTitle");
  }

  @Test
  @DisplayName("Missing @CustomEndpoint delegate returns HTTP 500 rather than 404")
  public void customEndpointMissingDelegate_Returns500() {
    final CustomEndpointInvokerHelper invoker =
        new CustomEndpointInvokerHelper(mock(RuntimeContext.class));
    assertThatThrownBy(() -> invoker.resolveDelegateBean("absentDelegate"))
        .isInstanceOf(CustomEndpointInvocationException.class)
        .satisfies(
            ex ->
                assertThat(((CustomEndpointInvocationException) ex).getStatusCode())
                    .isEqualTo(500));
  }

  @Test
  @DisplayName("Dev Studio enforces semantic header, rel=noopener, same-origin check, and bidi output")
  public void devStudio_EnforcesSemanticAndSecurityHardening() {
    final DevStudioHtmlBuilderHelper studio =
        new DevStudioHtmlBuilderHelper(new MessageHelper(), new ControllerToApiProperties());
    final String html = studio.buildStudioHtml(Map.of("/api/v1/items", "Item"));
    assertThat(html).contains("<header ").contains("</header>");
    assertThat(html).contains("rel=\"noopener noreferrer\"");
    assertThat(html).contains("dir=\"auto\" aria-live=\"polite\"");
    assertThat(html).contains(":focus-visible");
    assertThat(html).contains("unicode-bidi:plaintext");
  }

  @Test
  @DisplayName("GraphQL skips # comments and blocks oversized expanded queries")
  public void graphQlGuards_StripCommentsAndRejectOversizedExpansion() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final String commented = "# line comment\nquery { listItems { id } }";
    final int afterComment = GraphQLQueryParserUtil.skipCommentLine(commented, 0);
    assertThat(commented.substring(afterComment).trim()).startsWith("query");
    final String hugeQuery = "query { listItems { " + "a ".repeat(40000) + "} }";
    assertThatThrownBy(() -> GraphQLQueryGuardUtil.assertQueryWithinLimits(hugeQuery, props))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("SpEL fail-fast parameter toggle switches cleanly")
  public void spelFailFastToggle_TogglesCleanly() throws Exception {
    SpelExpressionEvaluationUtil.setFailFastMissingParameters(true);
    assertThat(SpelExpressionEvaluationUtil.isFailFastMissingParameters()).isTrue();
    final Method m = SampleStep3PublicBroadcastFixture.class.getMethod("getPlainTitle");
    assertThat(SpelExpressionEvaluationUtil.resolveParameterNames(m, "#x", true)).isEmpty();
  }

  @Test
  @DisplayName("AutoBodyTypeAndValidationUtil resolves non-entity DTO when controller entity is null")
  public void autoBodyTypeResolver_HandlesNullEntityAndOverrideWithoutNpe() {
    final ObjectMapper mapper = new ObjectMapper();
    assertThat(
            AutoBodyTypeAndValidationUtil.resolveTargetJavaType(mapper, null, null))
        .isNotNull();
  }
}
