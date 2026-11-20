package io.github.natswarchuan.module.aop.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.exception.ConflictBusinessException;
import java.lang.reflect.Method;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Unit tests covering {@link IdempotencyAspect} annotation precedence, custom headers, duplicate
 * request conflicts, and failure cleanup.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class IdempotencyAnnotationAspectTest {

  private IdempotencyAspect aspect;
  private SampleAnnotatedIdempotentService targetService;

  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getAop().setIdempotencyEnabled(true);
    properties.getAop().setIdempotencyTtlSeconds(60L);
    this.aspect = new IdempotencyAspect(properties);
    this.targetService = new SampleAnnotatedIdempotentService();
  }

  @AfterEach
  public void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  @DisplayName("Should resolve method-level @Idempotent precedence over class-level metadata")
  public void resolveEffectiveIdempotent_MethodOverridesClass() throws Throwable {
    final Method classDefault = SampleAnnotatedIdempotentService.class.getMethod("classDefaultOperation");
    final Method customMethod = SampleAnnotatedIdempotentService.class.getMethod("customHeaderOperation");

    final ProceedingJoinPoint defaultPjp = mockMethodJoinPoint(classDefault);
    final Idempotent defaultAnno = this.aspect.resolveEffectiveIdempotent(defaultPjp);
    assertThat(defaultAnno).isNotNull();
    assertThat(this.aspect.resolveHeaderName(defaultAnno)).isEqualTo("X-Class-Idem");
    assertThat(this.aspect.resolveEffectiveTtlSeconds(defaultAnno)).isEqualTo(120L);

    final ProceedingJoinPoint customPjp = mockMethodJoinPoint(customMethod);
    final Idempotent customAnno = this.aspect.resolveEffectiveIdempotent(customPjp);
    assertThat(customAnno).isNotNull();
    assertThat(this.aspect.resolveHeaderName(customAnno)).isEqualTo("X-Method-Idem");
    assertThat(this.aspect.resolveEffectiveTtlSeconds(customAnno)).isEqualTo(30L);
  }

  @Test
  @DisplayName("Should enforce idempotency using custom header and reject duplicate key with 409")
  public void enforceAnnotatedIdempotency_RejectsDuplicateCustomHeader() throws Throwable {
    final Method customMethod = SampleAnnotatedIdempotentService.class.getMethod("customHeaderOperation");
    final String key = UuidUtil.generateUuidV7().toString();
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("X-Method-Idem", key);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    final ProceedingJoinPoint firstJoinPoint = mockMethodJoinPoint(customMethod);
    when(firstJoinPoint.proceed()).thenReturn("OK");
    assertThat(this.aspect.enforceAnnotatedIdempotency(firstJoinPoint)).isEqualTo("OK");

    final ProceedingJoinPoint duplicateJoinPoint = mockMethodJoinPoint(customMethod);
    assertThatThrownBy(() -> this.aspect.enforceAnnotatedIdempotency(duplicateJoinPoint))
        .isInstanceOf(ConflictBusinessException.class);
  }

  @Test
  @DisplayName("Should roll back idempotency key when downstream execution throws an exception")
  public void enforceAnnotatedIdempotency_RemovesKeyOnFailure() throws Throwable {
    final Method classMethod = SampleAnnotatedIdempotentService.class.getMethod("classDefaultOperation");
    final String key = UuidUtil.generateUuidV7().toString();
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("X-Class-Idem", key);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    final ProceedingJoinPoint failingJoinPoint = mockMethodJoinPoint(classMethod);
    when(failingJoinPoint.proceed()).thenThrow(new IllegalStateException("downstream failure"));
    assertThatThrownBy(() -> this.aspect.enforceAnnotatedIdempotency(failingJoinPoint))
        .isInstanceOf(IllegalStateException.class);

    final ProceedingJoinPoint retryJoinPoint = mockMethodJoinPoint(classMethod);
    when(retryJoinPoint.proceed()).thenReturn("RECOVERED");
    assertThat(this.aspect.enforceAnnotatedIdempotency(retryJoinPoint)).isEqualTo("RECOVERED");
  }

  /**
   * Builds a Mockito {@link ProceedingJoinPoint} returning target service and method signature.
   *
   * @param method target service method
   * @return mocked ProceedingJoinPoint
   */
  public ProceedingJoinPoint mockMethodJoinPoint(final Method method) {
    final ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
    final MethodSignature signature = mock(MethodSignature.class);
    when(signature.getMethod()).thenReturn(method);
    when(joinPoint.getSignature()).thenReturn(signature);
    when(joinPoint.getTarget()).thenReturn(this.targetService);
    return joinPoint;
  }
}
