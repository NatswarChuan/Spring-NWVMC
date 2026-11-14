package io.github.natswarchuan.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethod;
import io.github.natswarchuan.module.security.controller.AuthController;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link OpenApiDynamicPathsHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
class OpenApiDynamicPathsHelperTest {

  @Test
  void extractBracedVariables_ExtractsSingleAndMultiplePathVariables() {
    final List<String> vars =
        OpenApiDynamicPathsHelper.extractBracedVariables("/api/v1/orders/{orderId}/items/{itemId}");
    assertThat(vars).containsExactly("orderId", "itemId");
    assertThat(OpenApiDynamicPathsHelper.extractBracedVariables("/api/v1/orders")).isEmpty();
    assertThat(OpenApiDynamicPathsHelper.extractBracedVariables("/api/v1/orders/{unclosed"))
        .isEmpty();
  }

  @Test
  void configureOperationForVerb_SetsCorrespondingHttpVerbAndBody() {
    final PathItem pathItem = new PathItem();
    final Operation getOp = new Operation();
    final Operation postOp = new Operation();
    final Operation putOp = new Operation();
    final Operation patchOp = new Operation();
    final Operation deleteOp = new Operation();

    OpenApiDynamicPathsHelper.configureOperationForVerb(pathItem, StandardHttpMethod.GET, getOp);
    OpenApiDynamicPathsHelper.configureOperationForVerb(pathItem, StandardHttpMethod.POST, postOp);
    OpenApiDynamicPathsHelper.configureOperationForVerb(pathItem, StandardHttpMethod.PUT, putOp);
    OpenApiDynamicPathsHelper.configureOperationForVerb(
        pathItem, StandardHttpMethod.PATCH, patchOp);
    OpenApiDynamicPathsHelper.configureOperationForVerb(
        pathItem, StandardHttpMethod.DELETE, deleteOp);

    assertThat(pathItem.getGet()).isSameAs(getOp);
    assertThat(pathItem.getPost()).isSameAs(postOp);
    assertThat(pathItem.getPost().getRequestBody()).isNotNull();
    assertThat(pathItem.getPut()).isSameAs(putOp);
    assertThat(pathItem.getPatch()).isSameAs(patchOp);
    assertThat(pathItem.getDelete()).isSameAs(deleteOp);
  }

  @Test
  void recordDynamicEndpointAndEnrichOpenApiSpecification_RegistersPathsAndBearerScheme()
      throws Exception {
    OpenApiDynamicPathsHelper.recordDynamicEndpoint(null, "/api/v1/auth/token", null);
    OpenApiDynamicPathsHelper.recordDynamicEndpoint(new Object(), null, null);

    final Method tokenMethod =
        AuthController.class.getMethod("generateAuthToken", String.class, String.class);
    final Object runnableProxy =
        Proxy.newProxyInstance(
            OpenApiDynamicPathsHelperTest.class.getClassLoader(),
            new Class<?>[] {Runnable.class},
            (proxy, method, args) -> null);

    final String proxyTag = OpenApiDynamicPathsHelper.resolveControllerTag(runnableProxy, tokenMethod);
    assertThat(proxyTag).contains("Runnable");

    OpenApiDynamicPathsHelper.recordDynamicEndpoint(
        new Object(), "/api/v1/auth/token/{tenantId}", tokenMethod);

    final OpenAPI openApi = new OpenAPI();
    OpenApiDynamicPathsHelper.enrichOpenApiSpecification(null);
    OpenApiDynamicPathsHelper.enrichOpenApiSpecification(openApi);
    OpenApiDynamicPathsHelper.synchronizeOpenApiBeanInContext(null);

    assertThat(openApi.getComponents()).isNotNull();
    assertThat(openApi.getComponents().getSecuritySchemes())
        .containsKey(OpenApiConstant.SECURITY_SCHEME_BEARER);
    assertThat(openApi.getPaths()).containsKey("/api/v1/auth/token/{tenantId}");
  }
}

