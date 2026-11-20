package io.github.natswarchuan.exception.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests verifying reflective cause unwrapping, proxy stack frame filtering, and clean
 * error dispatching preserving root domain exceptions.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ExceptionCauseUnwrapperUtilTest {

  @Test
  @DisplayName("Should unwrap nested InvocationTargetException and UndeclaredThrowableException")
  public void testUnwrapReflectiveWrapper_NestedWrappers_ReturnsRootException() {
    final ResourceNotFoundException root = new ResourceNotFoundException("Product", "42");
    final InvocationTargetException invocationEx = new InvocationTargetException(root);
    final UndeclaredThrowableException undeclaredEx =
        new UndeclaredThrowableException(invocationEx);

    final Throwable unwrapped = ExceptionCauseUnwrapperUtil.unwrapReflectiveWrapper(undeclaredEx);

    assertThat(unwrapped).isSameAs(root);
  }

  @Test
  @DisplayName("Should route wrapped ResourceNotFoundException to HTTP 404 in dispatcher")
  public void testDispatchThrowable_WrappedBusinessException_Returns404() {
    final MessageHelper messageHelper = Mockito.mock(MessageHelper.class);
    Mockito.when(messageHelper.getMessage(Mockito.anyString(), Mockito.any()))
        .thenReturn("Requested Product not found");
    final GlobalExceptionHandler handler = new GlobalExceptionHandler(messageHelper);
    final UndeclaredThrowableException wrapped =
        new UndeclaredThrowableException(
            new InvocationTargetException(new ResourceNotFoundException("Product", "99")));

    final Object responseObj = ExceptionClassificationUtil.dispatchThrowable(handler, wrapped);

    assertThat(responseObj).isInstanceOf(ResponseEntity.class);
    final ResponseEntity<?> responseEntity = (ResponseEntity<?>) responseObj;
    assertThat(responseEntity.getStatusCode().value()).isEqualTo(404);
    assertThat(responseEntity.getBody()).isInstanceOf(ApiResponse.class);
  }

  @Test
  @DisplayName("Should redact JDK dynamic proxy, CGLIB, and controller proxy frames from summaries")
  public void testFilterApplicationFrames_ExcludesProxyAndReflectFrames() {
    final RuntimeException exception = new RuntimeException("boom");
    exception.setStackTrace(
        new StackTraceElement[] {
          new StackTraceElement("jdk.proxy2.$Proxy42", "create", null, -1),
          new StackTraceElement(
              "io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler",
              "invoke",
              "ControllerProxyInvocationHandler.java",
              100),
          new StackTraceElement("com.example.OrderService$$SpringCGLIB$$0", "save", null, -1),
          new StackTraceElement("com.example.OrderBusinessRule", "verify", "OrderBusinessRule.java", 45)
        });

    final List<StackTraceElement> filtered =
        ExceptionCauseUnwrapperUtil.filterApplicationFrames(exception);
    final String summary = ExceptionCauseUnwrapperUtil.formatSanitizedSummary(exception);

    assertThat(filtered).hasSize(1);
    assertThat(filtered.get(0).getClassName()).isEqualTo("com.example.OrderBusinessRule");
    assertThat(summary).doesNotContain("jdk.proxy2").doesNotContain("SpringCGLIB");
    assertThat(exception.getStackTrace()).hasSize(4);
  }
}
