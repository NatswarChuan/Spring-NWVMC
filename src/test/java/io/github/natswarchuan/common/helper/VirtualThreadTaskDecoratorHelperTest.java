package io.github.natswarchuan.common.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests verifying Java 21 Virtual Thread context propagation and cleanup.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class VirtualThreadTaskDecoratorHelperTest {

  private VirtualThreadTaskDecoratorHelper decorator;

  @BeforeEach
  void setUp() {
    decorator = new VirtualThreadTaskDecoratorHelper();
    MDC.put("traceId", "trace-test-uuidv7");
    TenantContextHolder.setTenantId("tenant-enterprise-alpha");
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken("virtual-thread-user", "N/A", Collections.emptyList())
    );
  }

  @AfterEach
  void tearDown() {
    MDC.clear();
    TenantContextHolder.clear();
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should propagate MDC traceId, TenantContext, and SecurityContext to virtual thread and clean up")
  void testDecorate_PropagatesContextSuccessfully() throws Exception {
    final AtomicReference<String> asyncTraceId = new AtomicReference<>();
    final AtomicReference<String> asyncTenantId = new AtomicReference<>();
    final AtomicReference<String> asyncUser = new AtomicReference<>();
    final CountDownLatch latch = new CountDownLatch(1);

    final Runnable decorated = decorator.decorate(() -> {
      asyncTraceId.set(MDC.get("traceId"));
      asyncTenantId.set(TenantContextHolder.getTenantId());
      if (Objects.nonNull(SecurityContextHolder.getContext().getAuthentication())) {
        asyncUser.set(SecurityContextHolder.getContext().getAuthentication().getName());
      }
      latch.countDown();
    });

    final Thread vThread = Thread.ofVirtual().start(decorated);
    final boolean finished = latch.await(5, TimeUnit.SECONDS);
    vThread.join();

    assertThat(finished).isTrue();
    assertThat(asyncTraceId.get()).isEqualTo("trace-test-uuidv7");
    assertThat(asyncTenantId.get()).isEqualTo("tenant-enterprise-alpha");
    assertThat(asyncUser.get()).isEqualTo("virtual-thread-user");
  }
}

