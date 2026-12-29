package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.SecurityHeadersPolicyBridge;
import io.github.natswarchuan.core.bridge.SpringMvcPathAnnotationBridge;
import io.github.natswarchuan.exception.util.ValidationErrorExtractorUtil;
import io.github.natswarchuan.fixture.SampleHeadersBothPoliciesFixture;
import io.github.natswarchuan.fixture.SampleValidatedEjectEntityFixture;
import io.github.natswarchuan.module.storage.util.StorageHttpClientUtil;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.util.ControllerEjectionDtoUtil;
import io.github.natswarchuan.module.studio.util.DevStudioScriptAndPresetUtil;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import io.github.natswarchuan.module.webhook.helper.WebhookHmacSignerHelper;
import io.swagger.v3.oas.models.PathItem;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.config.Customizer;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Regression test suite verifying Round 08 local-gate code remediations for Spring-NWVMC 0.1.6.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@DisplayName("Round 08 Gate Regression Tests (0.1.6)")
public class Round08GateRegressionTest {

  @Test
  @DisplayName("CommonConstant.FRAMEWORK_VERSION matches 0.1.7 and FrameworkVersionUtil")
  public void frameworkVersionConstant_MatchesRelease() {
    assertThat(CommonConstant.FRAMEWORK_VERSION).isEqualTo("0.1.7");
    assertThat(FrameworkVersionUtil.resolveVersion()).isEqualTo("0.1.7");
  }

  @Test
  @DisplayName("WebhookDispatcherHelper does not inflate permits on InterruptedException during acquire")
  public void webhookDispatcher_InterruptedAcquireDoesNotInflatePermits() throws Exception {
    final WebhookDispatcherHelper dispatcher =
        new WebhookDispatcherHelper(new WebhookHmacSignerHelper(), new ObjectMapper());
    final Field permitsField = WebhookDispatcherHelper.class.getDeclaredField("dispatchPermits");
    permitsField.setAccessible(true);
    final Semaphore permits = (Semaphore) permitsField.get(dispatcher);
    permits.acquire(WebhookConstant.MAX_CONCURRENT_WEBHOOK_DISPATCHES);
    assertThat(permits.availablePermits()).isZero();

    final AtomicReference<Throwable> caught = new AtomicReference<>();
    final WebhookPayloadDto<String> payload =
        WebhookPayloadDto.<String>builder().eventAction("CREATED").data("x").build();
    final WebhookSubscriptionDto sub =
        WebhookSubscriptionDto.builder().endpointUrl("https://example.com/hook").build();
    final Thread blocked = new Thread(() -> dispatcher.dispatchWithConcurrencyCap(payload, sub));
    blocked.setUncaughtExceptionHandler((t, ex) -> caught.set(ex));
    blocked.start();
    Thread.sleep(80L);
    blocked.interrupt();
    blocked.join(2000L);

    assertThat(caught.get()).isNull();
    assertThat(permits.availablePermits()).isZero();
    permits.release(WebhookConstant.MAX_CONCURRENT_WEBHOOK_DISPATCHES);
    assertThat(permits.availablePermits())
        .isEqualTo(WebhookConstant.MAX_CONCURRENT_WEBHOOK_DISPATCHES);
  }

  @Test
  @DisplayName("StorageHttpClientUtil.redactSignedQueryTokens strips all AWS SigV4 query secrets")
  public void storageRedaction_StripsAllSignedQuerySecrets() {
    final String raw =
        "Failed GET https://bucket.s3.amazonaws.com/doc.pdf"
            + "?X-Amz-Algorithm=AWS4-HMAC-SHA256"
            + "&X-Amz-Credential=AKIAIOSFODNN7EXAMPLE%2F20261228"
            + "&X-Amz-Security-Token=SECRET_SESSION_TOKEN"
            + "&X-Amz-Signature=deadbeef1234";
    final String safe = StorageHttpClientUtil.redactSignedQueryTokens(raw);
    assertThat(safe).doesNotContain("AKIAIOSFODNN7EXAMPLE");
    assertThat(safe).doesNotContain("SECRET_SESSION_TOKEN");
    assertThat(safe).doesNotContain("deadbeef1234");
    assertThat(safe).contains("[REDACTED]");
  }

  @Test
  @DisplayName("ControllerEjectionDtoUtil protects audit/tenant/owner and keeps Jakarta validation")
  public void codeEjection_ProtectsScopeFieldsAndCopiesConstraints() {
    final String source =
        ControllerEjectionDtoUtil.buildDtoSource(
            SampleValidatedEjectEntityFixture.class,
            "com.demo.dto",
            "io.github.natswarchuan.fixture");
    assertThat(source).contains("@jakarta.validation.constraints.NotBlank");
    assertThat(source).contains("@jakarta.validation.constraints.Size(");
    assertThat(source).contains("min = 2").contains("max = 64");
    assertThat(source).contains("READ_ONLY");
    final String toEntitySection = source.substring(source.indexOf("public SampleValidatedEjectEntityFixture toEntity()"));
    final String createBody = toEntitySection.substring(0, toEntitySection.indexOf("public SampleValidatedEjectEntityFixture applyMutableFields"));
    assertThat(createBody).contains(".title(this.title)");
    assertThat(createBody).doesNotContain(".tenantCode(");
    assertThat(createBody).doesNotContain(".creatorAccount(");
    assertThat(createBody).doesNotContain(".id(");
    assertThat(createBody).doesNotContain(".deleted(");
  }

  @Test
  @DisplayName("SecurityHeadersPolicyBridge prefers permissionsPolicyHeader over deprecated permissionsPolicy")
  public void securityHeadersBridge_PrefersPermissionsPolicyHeader() {
    final String chosen =
        SecurityHeadersPolicyBridge.resolvePermissionsPolicyMethodName(
            new SampleHeadersBothPoliciesFixture(), Customizer.class);
    assertThat(chosen).isEqualTo("permissionsPolicyHeader");
  }

  @Test
  @DisplayName("SpringMvcPathAnnotationBridge applies host RequestMappingHandlerMapping options")
  public void springMvcBridge_UsesHandlerMappingBuilderConfig() {
    final RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();
    final Object info =
        SpringMvcPathAnnotationBridge.createRequestMappingInfo("/api/v1/r08-test", "GET", mapping);
    assertThat(info).isNotNull();
    assertThat(info.toString()).contains("/api/v1/r08-test");
  }

  @Test
  @DisplayName("ValidationErrorExtractorUtil captures BindingResult global errors and nested FieldErrors")
  public void validationExtractor_CapturesGlobalAndNestedFieldErrors() {
    final BeanPropertyBindingResult binding =
        new BeanPropertyBindingResult(new Object(), "orderRequest");
    binding.addError(new ObjectError("orderRequest", "Date range invalid"));
    binding.addError(new FieldError("orderRequest", "items[0].sku", "BAD", false, null, null, "Invalid SKU"));
    final MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
    when(ex.getBindingResult()).thenReturn(binding);

    final List<ValidationErrorDetail> details = new ArrayList<>();
    ValidationErrorExtractorUtil.collectBindingResultFieldErrors(ex, details);
    assertThat(details).hasSize(2);
    assertThat(details).anyMatch(d -> "Date range invalid".equals(d.getMessage()));
    assertThat(details).anyMatch(d -> "items[0].sku".equals(d.getField()));
  }

  @Test
  @DisplayName("Dev Studio renders <main>, WCAG classes, copied global, fingerprint hide, and dynamic count")
  public void devStudio_MeetsRound08WcagAndDxGuarantees() {
    final PathItem getOnly = new PathItem().get(new io.swagger.v3.oas.models.Operation());
    OpenApiConstant.DYNAMIC_OPENAPI_PATHS.put("/api/v1/r08-widgets", getOnly);
    OpenApiConstant.DYNAMIC_OPENAPI_PATHS.put("/api/v1/r08-widgets/health", getOnly);
    assertThat(DevStudioScriptAndPresetUtil.resolveControllerEndpointCount("/api/v1/r08-widgets"))
        .isEqualTo("2");

    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getStudio().setHideFrameworkFingerprint(true);
    final DevStudioHtmlBuilderHelper studio = new DevStudioHtmlBuilderHelper(new MessageHelper(), props);
    final String html = studio.buildStudioHtml(Map.of("/api/v1/r08-widgets", "Widget"));
    assertThat(html).contains("<main id=\"main-content\" class=\"container\">").contains("</main>");
    assertThat(html).contains("studio-card-title").contains("studio-card-badge");
    assertThat(html).contains("window.__STUDIO_MSG_COPIED__");
    assertThat(html).doesNotContain("v0.1.7");
    OpenApiConstant.DYNAMIC_OPENAPI_PATHS.remove("/api/v1/r08-widgets");
    OpenApiConstant.DYNAMIC_OPENAPI_PATHS.remove("/api/v1/r08-widgets/health");
  }
}
