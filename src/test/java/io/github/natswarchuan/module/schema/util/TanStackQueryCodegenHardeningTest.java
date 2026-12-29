package io.github.natswarchuan.module.schema.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.module.schema.helper.TypeScriptSchemaGeneratorHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying generated TanStack Query v5 hooks and Fetch clients import {@code
 * ./typescript}, return {@code PagePayload}, enforce {@code !res.ok}, forward {@code
 * RequestOptions}, encode IDs, and honor {@code @AutoRestController(basePath = ...)}.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class TanStackQueryCodegenHardeningTest {

  @Test
  @DisplayName("Generated hooks include PagePayload, requestJson, ./typescript, encodeURIComponent, and escaped path")
  public void testGeneratedTanStackHooksContract() {
    final String code =
        TanStackQueryCodegenUtil.generateTanStackHooks(String.class, "/api/v1/my-items/");
    assertThat(code)
        .contains("from './typescript'")
        .contains("export interface RequestOptions")
        .contains("export interface PagePayload<T>")
        .contains("ApiEnvelope<PagePayload<String>>")
        .contains("async function requestJson<T>")
        .contains("if (!res.ok)")
        .contains("encodeURIComponent(id)")
        .contains("export const STRING_BASE_PATH = '/api/v1/my-items';")
        .doesNotContain(".types';")
        .doesNotContain("ApiEnvelope<String[]>");
    assertThat(TanStackQueryCodegenUtil.escapeSingleQuotedPath("/api/v1/o'brien"))
        .isEqualTo("/api/v1/o\\'brien");
    assertThat(TanStackQueryCodegenUtil.generateTanStackHooks(null)).isEmpty();
  }

  @Test
  @DisplayName("basePath takes precedence for active proxy resolution, /schema/client, and /schema/tanstack")
  public void testBasePathResolutionAcrossClientAndTanStackCodegen() {
    assertThat(
            ZodAndClientGeneratorUtil.resolveAnnotationBasePath(
                SampleBasePathControllerMarker.class))
        .isEqualTo("/api/v1/public/products");

    final TypeScriptSchemaGeneratorHelper helper = new TypeScriptSchemaGeneratorHelper();
    ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.set(SampleBasePathControllerMarker.class);
    try {
      final String resolved = ControllerProxyContextUtil.resolveActiveControllerBasePath(String.class);
      assertThat(resolved).isEqualTo("/api/v1/public/products");

      final ApiResponse<?> clientResp =
          helper.generateSchemaResponse(
              CommonConstant.METHOD_GET_SCHEMA_CLIENT, String.class, resolved);
      assertThat(String.valueOf(clientResp.getData())).contains("/api/v1/public/products");

      final ApiResponse<?> tanStackResp =
          helper.generateSchemaResponse(
              CommonConstant.METHOD_GET_SCHEMA_TANSTACK, String.class, resolved);
      assertThat(String.valueOf(tanStackResp.getData()))
          .contains("'/api/v1/public/products'")
          .contains("ApiEnvelope<PagePayload<String>>");
    } finally {
      ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.remove();
    }
  }
}
