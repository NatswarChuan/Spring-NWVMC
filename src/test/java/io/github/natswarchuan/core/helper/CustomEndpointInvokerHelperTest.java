package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.exception.custom.CustomEndpointInvocationException;
import java.lang.reflect.Method;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * Unit tests verifying behavior of {@link CustomEndpointInvokerHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class CustomEndpointInvokerHelperTest {

  public RuntimeContext frameworkContext;
  public CustomEndpointInvokerHelper helper;

  @BeforeEach
  public void setUp() {
    frameworkContext = mock(RuntimeContext.class);
    helper = new CustomEndpointInvokerHelper(frameworkContext);
  }

  @Test
  @DisplayName("resolveArgumentCount should return correct count or zero for null")
  public void testResolveArgumentCount() {
    final int zeroCount = helper.resolveArgumentCount(null);
    assertThat(zeroCount).isZero();

    final int twoCount = helper.resolveArgumentCount(new Object[]{"A", "B"});
    assertThat(twoCount).isEqualTo(2);
  }

  @Test
  @DisplayName("resolveDelegateBean should throw exception if bean name is null, empty or missing")
  public void testResolveDelegateBeanNegative() {
    assertThatThrownBy(() -> helper.resolveDelegateBean(null))
        .isInstanceOf(CustomEndpointInvocationException.class);

    assertThatThrownBy(() -> helper.resolveDelegateBean("   "))
        .isInstanceOf(CustomEndpointInvocationException.class);

    when(frameworkContext.containsBean("missingBean")).thenReturn(false);
    assertThatThrownBy(() -> helper.resolveDelegateBean("missingBean"))
        .isInstanceOf(CustomEndpointInvocationException.class);
  }

  @Test
  @DisplayName("resolveDelegateBean should return bean instance when bean exists in context")
  public void testResolveDelegateBeanSuccess() {
    final SampleCustomEndpointDelegateService targetBean = new SampleCustomEndpointDelegateService();
    when(frameworkContext.containsBean("sampleBean")).thenReturn(true);
    when(frameworkContext.getBean("sampleBean")).thenReturn(targetBean);

    final Object resolved = helper.resolveDelegateBean("sampleBean");
    assertThat(resolved).isSameAs(targetBean);
  }

  @Test
  @DisplayName("packageInvocationResult should normalize raw object or ApiResponse into ApiResponse")
  public void testPackageInvocationResult() {
    final ApiResponse<String> apiResponse = ApiResponse.success("RAW_RESPONSE");
    final Object wrappedApiResponse = helper.packageInvocationResult(apiResponse);
    assertThat(wrappedApiResponse).isSameAs(apiResponse);

    final Object wrappedRaw = helper.packageInvocationResult("RAW_STRING");
    assertThat(wrappedRaw).isInstanceOf(ApiResponse.class);
    final ApiResponse<?> response = (ApiResponse<?>) wrappedRaw;
    assertThat(response.getData()).isEqualTo("RAW_STRING");
  }

  @Test
  @DisplayName("invokeCustomEndpoint should execute method on delegate bean and return ApiResponse")
  public void testInvokeCustomEndpointSuccess() throws Exception {
    final SampleCustomEndpointDelegateService targetBean = new SampleCustomEndpointDelegateService();
    when(frameworkContext.containsBean("sampleDelegateService")).thenReturn(true);
    when(frameworkContext.getBean("sampleDelegateService")).thenReturn(targetBean);

    final Method testMethod = SampleCustomControllerInterface.class.getMethod("executeCustomRefund", String.class);
    final Object[] args = new Object[]{"ORD-12345"};

    final Object result = helper.invokeCustomEndpoint(testMethod, args);
    assertThat(result).isInstanceOf(ApiResponse.class);
    final ApiResponse<?> apiResponse = (ApiResponse<?>) result;
    assertThat(apiResponse.isSuccess()).isTrue();
  }

  public interface SampleCustomControllerInterface {
    @CustomEndpoint(
        path = "/refund",
        httpMethod = io.github.natswarchuan.common.constant.StandardHttpMethod.POST,
        delegateBean = "sampleDelegateService",
        delegateMethod = "processRefund"
    )
    ApiResponse<String> executeCustomRefund(String orderCode);
  }

  public static class SampleCustomEndpointDelegateService {
    public ApiResponse<String> processRefund(final String orderCode) {
      return ApiResponse.success("REFUNDED_" + orderCode);
    }
  }
}

