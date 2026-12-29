package io.github.natswarchuan.core.proxy.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.JsonlDataExportHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.testapp.entity.Product;
import java.io.ByteArrayOutputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * Unit tests verifying {@link ExportStreamingBridgeUtil} produces genuine Spring {@link
 * StreamingResponseBody} proxies and restores tenant/datasource/trace/SecurityContext on write.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class ExportStreamingBridgeUtilTest {

  @AfterEach
  public void cleanUp() {
    TenantContextHolder.clear();
    DataSourceContextHolder.clear();
    MDC.clear();
    SecurityContextHolderBridge.clearContext();
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  @DisplayName("Applies UTF-8 Content-Type on active servlet response for CSV and JSONL streams")
  public void testApplyStreamingContentTypeAndGuards() {
    final MockHttpServletResponse csvResponse = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(
        new ServletRequestAttributes(new MockHttpServletRequest(), csvResponse));
    ExportStreamingBridgeUtil.applyStreamingContentType(ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8);
    assertThat(csvResponse.getContentType()).contains("text/csv");
    assertThat(csvResponse.getCharacterEncoding()).isEqualTo("UTF-8");

    final MockHttpServletResponse jsonlResponse = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(
        new ServletRequestAttributes(new MockHttpServletRequest(), jsonlResponse));
    ExportStreamingBridgeUtil.applyStreamingContentType(
        ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE);
    assertThat(jsonlResponse.getContentType()).contains("application/x-ndjson");
    assertThat(jsonlResponse.getCharacterEncoding()).isEqualTo("UTF-8");

    final MockHttpServletResponse committedResponse = new MockHttpServletResponse();
    committedResponse.setCommitted(true);
    RequestContextHolder.setRequestAttributes(
        new ServletRequestAttributes(new MockHttpServletRequest(), committedResponse));
    ExportStreamingBridgeUtil.applyStreamingContentType(ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8);
    assertThat(committedResponse.getContentType()).isNull();

    final MockHttpServletResponse blankGuardResponse = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(
        new ServletRequestAttributes(new MockHttpServletRequest(), blankGuardResponse));
    ExportStreamingBridgeUtil.applyStreamingContentType(null);
    ExportStreamingBridgeUtil.applyStreamingContentType("   ");
    assertThat(blankGuardResponse.getContentType()).isNull();
  }

  @Test
  @DisplayName("Streams CSV and JSONL while restoring captured contexts and cleaning up afterward")
  public void testCsvAndJsonlStreamingRestoresContexts() throws Exception {
    final DynamicJpaAnalyticsAndExportHelper csvHelper =
        mock(DynamicJpaAnalyticsAndExportHelper.class);
    final JsonlDataExportHelper jsonlHelper = mock(JsonlDataExportHelper.class);
    final ProxyInvocationDependenciesHelper deps = mock(ProxyInvocationDependenciesHelper.class);
    when(deps.getDynamicJpaAnalyticsAndExportHelper()).thenReturn(csvHelper);
    when(deps.getJsonlDataExportHelper()).thenReturn(jsonlHelper);

    final AtomicReference<String> seenTenant = new AtomicReference<>();
    final AtomicReference<String> seenUser = new AtomicReference<>();
    doAnswer(
            inv -> {
              seenTenant.set(TenantContextHolder.getTenantId());
              seenUser.set(SecurityContextHolder.getContext().getAuthentication().getName());
              final Writer w = inv.getArgument(2);
              w.write("id,sku\n1,SKU-1\n");
              return null;
            })
        .when(csvHelper)
        .executeCsvExport(eq(Product.class), any(), any(Writer.class));
    doAnswer(
            inv -> {
              final Writer w = inv.getArgument(2);
              w.write("{\"sku\":\"SKU-1\"}\n");
              return null;
            })
        .when(jsonlHelper)
        .executeJsonlExport(eq(Product.class), any(), any(Writer.class));

    TenantContextHolder.setTenantId("tenant-stream");
    DataSourceContextHolder.setDataSourceKey("REPLICA");
    MDC.put(CommonConstant.KEY_TRACE_ID, "trace-stream");
    SecurityContextHolderBridge.setAuthentication("exporter", null, List.of("ROLE_ADMIN"));
    final Object csvBody =
        ExportStreamingBridgeUtil.createCsvStreamingBody(
            Product.class, DynamicQueryRequestDto.builder().build(), deps);
    final Object jsonlBody =
        ExportStreamingBridgeUtil.createJsonlStreamingBody(
            Product.class, DynamicQueryRequestDto.builder().build(), deps);

    TenantContextHolder.clear();
    DataSourceContextHolder.clear();
    MDC.clear();
    SecurityContextHolderBridge.clearContext();

    assertThat(csvBody).isInstanceOf(StreamingResponseBody.class);
    final ByteArrayOutputStream csvOut = new ByteArrayOutputStream();
    ((StreamingResponseBody) csvBody).writeTo(csvOut);
    assertThat(csvOut.toString(StandardCharsets.UTF_8)).contains("SKU-1");
    assertThat(seenTenant.get()).isEqualTo("tenant-stream");
    assertThat(seenUser.get()).isEqualTo("exporter");
    assertThat(TenantContextHolder.isTenantBound()).isFalse();
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isNull();

    final ByteArrayOutputStream jsonlOut = new ByteArrayOutputStream();
    ((StreamingResponseBody) jsonlBody).writeTo(jsonlOut);
    assertThat(jsonlOut.toString(StandardCharsets.UTF_8)).contains("{\"sku\":\"SKU-1\"}");
  }
}
