package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@RateLimit(requests = 100, windowSeconds = 60, partitionKey = "clientIp")
public interface AnnotatedInterface {
  void defaultMethod();

  @RateLimit(requests = 10, windowSeconds = 5, partitionKey = "clientIp")
  void overriddenMethod();
}
