package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.exception.CustomEndpointInvocationException;
import java.lang.reflect.Method;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMethod;

public class SampleCustomEndpointDelegateService {
  public ApiResponse<String> processRefund(final String orderCode) {
    return ApiResponse.success("REFUNDED_" + orderCode);
  }
}
