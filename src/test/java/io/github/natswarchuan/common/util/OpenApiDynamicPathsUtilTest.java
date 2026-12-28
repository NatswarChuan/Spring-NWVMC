package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethodConstant;
import io.github.natswarchuan.common.dto.OpenApiOperationRequestDto;
import io.github.natswarchuan.module.security.controller.AuthController;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link OpenApiDynamicPathsUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
class OpenApiDynamicPathsUtilTest {

  @Test
  void extractBracedVariables_ExtractsSingleAndMultiplePathVariables() {
    final List<String> vars =
        OpenApiDynamicPathsUtil.extractBracedVariables("/api/v1/orders/{orderId}/items/{itemId}");
    assertThat(vars).containsExactly("orderId", "itemId");
    assertThat(OpenApiDynamicPathsUtil.extractBracedVariables("/api/v1/orders")).isEmpty();
    assertThat(OpenApiDynamicPathsUtil.extractBracedVariables("/api/v1/orders/{unclosed"))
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

    OpenApiDynamicPathsUtil.configureOperationForVerb(pathItem, StandardHttpMethodConstant.GET, getOp);
    OpenApiDynamicPathsUtil.configureOperationForVerb(pathItem, StandardHttpMethodConstant.POST, postOp);
    OpenApiDynamicPathsUtil.configureOperationForVerb(pathItem, StandardHttpMethodConstant.PUT, putOp);
    OpenApiDynamicPathsUtil.configureOperationForVerb(
        pathItem, StandardHttpMethodConstant.PATCH, patchOp);
    OpenApiDynamicPathsUtil.configureOperationForVerb(
        pathItem, StandardHttpMethodConstant.DELETE, deleteOp);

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
    OpenApiDynamicPathsUtil.recordDynamicEndpoint(null, "/api/v1/auth/token", null);
    OpenApiDynamicPathsUtil.recordDynamicEndpoint(new Object(), null, null);

    final Method tokenMethod =
        AuthController.class.getMethod("generateAuthToken", String.class, String.class);
    final Method runnableMethod = Runnable.class.getMethod("run");
    final Object runnableProxy =
        Proxy.newProxyInstance(
            OpenApiDynamicPathsUtilTest.class.getClassLoader(),
            new Class<?>[] {Runnable.class},
            (proxy, method, args) -> null);

    final String proxyTag = OpenApiDynamicPathsUtil.resolveControllerTag(runnableProxy, runnableMethod);
    assertThat(proxyTag).contains("Runnable");
    assertThat(OpenApiDynamicPathsUtil.resolveControllerTag(runnableProxy, tokenMethod))
        .isEqualTo(OpenApiConstant.TAG_AUTH);

    OpenApiDynamicPathsUtil.recordDynamicEndpoint(
        new Object(), "/api/v1/auth/token/{tenantId}", tokenMethod);

    final OpenAPI openApi = new OpenAPI();
    OpenApiDynamicPathsUtil.enrichOpenApiSpecification(null);
    OpenApiDynamicPathsUtil.enrichOpenApiSpecification(openApi);
    OpenApiDynamicPathsUtil.enrichOpenApiSpecification(openApi);
    OpenApiDynamicPathsUtil.synchronizeOpenApiBeanInContext(null);

    assertThat(openApi.getInfo().getVersion()).isEqualTo(CommonConstant.FRAMEWORK_VERSION);
    assertThat(openApi.getComponents()).isNotNull();
    assertThat(openApi.getComponents().getSecuritySchemes())
        .containsKey(OpenApiConstant.SECURITY_SCHEME_BEARER);
    assertThat(openApi.getSecurity()).hasSize(1);
    assertThat(openApi.getPaths()).containsKey("/api/v1/auth/token/{tenantId}");

    final Operation getOp =
        OpenApiDynamicPathsUtil.buildOperation(
            OpenApiOperationRequestDto.builder()
                .tag("Auth API")
                .fullPath("/api/v1/items")
                .method(tokenMethod)
                .httpVerb("GET")
                .build());
    final Operation postOp =
        OpenApiDynamicPathsUtil.buildOperation(
            OpenApiOperationRequestDto.builder()
                .tag("Auth API")
                .fullPath("/api/v1/items")
                .method(tokenMethod)
                .httpVerb("POST")
                .build());
    assertThat(getOp.getOperationId()).isNotEqualTo(postOp.getOperationId());
    assertThat(getOp.getOperationId()).doesNotContain(" ");
  }
}

