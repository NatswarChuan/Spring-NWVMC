package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.PayloadApplicationEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.support.GenericApplicationContext;

/**
 * Unit tests for {@link PureJavaSpringBootstrapBridge}, {@link PureJavaSecurityFilterBridge},
 * and {@link PureJavaWebMvcBootstrapBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@DisplayName("PureJavaSpringBootstrapBridge & Helpers Unit Tests")
public class PureJavaSpringBootstrapBridgeTest {

  /**
   * Verifies guard clauses when null or non-Spring objects are passed to bootstrap.
   */
  @Test
  @DisplayName("Should safely handle null or non-context objects in bootstrap")
  public void shouldHandleNullAndPlainObjectsInBootstrap() {
    PureJavaSpringBootstrapBridge.bootstrap(null);
    PureJavaSpringBootstrapBridge.bootstrap(new Object());
    assertThat(PureJavaSpringBootstrapBridge.extractApplicationContext(new Object())).isNull();
    final Object fallbackFactory = PureJavaSpringBootstrapBridge.extractBeanFactory(new Object());
    assertThat(fallbackFactory).isNotNull();
  }

  /**
   * Verifies context event handling and domain event routing across all lifecycle event types.
   */
  @Test
  @DisplayName("Should handle ContextRefreshedEvent and route domain events safely")
  public void shouldHandleContextRefreshedAndRouteDomainEvents() {
    final GenericApplicationContext context = new GenericApplicationContext();
    context.refresh();

    PureJavaSpringBootstrapBridge.registerContextApplicationListener(context);
    PureJavaSpringBootstrapBridge.handleApplicationEvent(context, null);
    PureJavaSpringBootstrapBridge.handleApplicationEvent(context, new ContextRefreshedEvent(context));

    final EntityCreatedEvent<String> created = new EntityCreatedEvent<>("item", String.class, "1");
    final EntityUpdatedEvent<String> updated = new EntityUpdatedEvent<>("item", String.class, "1");
    final EntityDeletedEvent<String> deleted = new EntityDeletedEvent<>("item", String.class, "1");
    final EntityStateChangedEvent<String> stateChanged = new EntityStateChangedEvent<>(
        "item", String.class, "NEW", "ACTIVE", "1"
    );

    PureJavaSpringBootstrapBridge.handleApplicationEvent(
        context,
        new PayloadApplicationEvent<>(context, created)
    );
    PureJavaSpringBootstrapBridge.routeEntityDomainEvent(context, updated);
    PureJavaSpringBootstrapBridge.routeEntityDomainEvent(context, deleted);
    PureJavaSpringBootstrapBridge.routeEntityDomainEvent(context, stateChanged);

    final ObjectMapper resolvedMapper = PureJavaWebMvcBootstrapBridge.resolveObjectMapper(context);
    assertThat(resolvedMapper).isNotNull();
    context.close();
  }

  /**
   * Verifies security filter bridge helper methods handle empty contexts gracefully.
   */
  @Test
  @DisplayName("Should safely execute security filter bridge helper on empty context")
  public void shouldSafelyExecuteSecurityFilterBridgeHelper() {
    final GenericApplicationContext context = new GenericApplicationContext();
    context.refresh();

    PureJavaSecurityFilterBridge.wireSecurityFilterChainProxy(context);
    PureJavaSecurityFilterBridge.wireServletContainerSecurityFilterDelegate(
        context, new Object(), new Object());
    PureJavaSecurityFilterBridge.updateFilterChainProxyChains(null, new Object());
    assertThat(PureJavaSecurityFilterBridge.extractFieldValue(null, "context")).isNull();
    assertThat(PureJavaSecurityFilterBridge.extractFieldValue(new Object(), "missingField"))
        .isNull();
    assertThat(PureJavaSecurityFilterBridge.unwrapAopProxyTarget(null)).isNull();
    final Object plain = new Object();
    assertThat(PureJavaSecurityFilterBridge.unwrapAopProxyTarget(plain)).isSameAs(plain);
    context.close();
  }
}

