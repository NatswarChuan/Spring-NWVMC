package io.github.natswarchuan.module.schema.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.module.schema.helper.TypeScriptSchemaGeneratorHelper;
import io.github.natswarchuan.testapp.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link TanStackQueryCodegenUtil} and {@code /schema/tanstack} dispatch.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class TanStackQueryCodegenUtilTest {

  @Test
  @DisplayName("Generates typed TanStack Query v5 read and mutation hooks for entity")
  public void testGenerateTanStackHooks() {
    final String code = TanStackQueryCodegenUtil.generateTanStackHooks(Product.class, "/api/v1/products");
    assertThat(code)
        .contains("@tanstack/react-query")
        .contains("export function useProductList(")
        .contains("export function useProductById(")
        .contains("export function useCreateProduct(")
        .contains("export function useUpdateProduct(")
        .contains("export function useDeleteProduct(")
        .contains("'/api/v1/products'");
    assertThat(TanStackQueryCodegenUtil.generateTanStackHooks(null)).isEmpty();
  }

  @Test
  @DisplayName("TypeScriptSchemaGeneratorHelper routes METHOD_GET_SCHEMA_TANSTACK cleanly")
  public void testSchemaHelperDispatch() {
    final TypeScriptSchemaGeneratorHelper helper = new TypeScriptSchemaGeneratorHelper();
    final ApiResponse<?> response =
        helper.generateSchemaResponse(CommonConstant.METHOD_GET_SCHEMA_TANSTACK, Product.class);
    assertThat(response.isSuccess()).isTrue();
    assertThat(String.valueOf(response.getData())).contains("useProductList");
  }
}
