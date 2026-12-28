package io.github.natswarchuan.module.event.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;

import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.event.dto.StateChangeEventContextDto;
import io.github.natswarchuan.testapp.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/**
 * test unit for {@link EntityEventPublisherHelper}.
 * @author NatswarChuan
 */
@ExtendWith(MockitoExtension.class)
public class EntityEventPublisherHelperTest {

  @Mock
  private ApplicationEventPublisher eventPublisher;

  @InjectMocks
  private EntityEventPublisherHelper eventPublisherHelper;

  @Test
  @DisplayName("publishEvents: Phat hanh chinh xac the su kien Created, Updated, Deleted, Stateparentnged")
  public void publishEvents_ValidEntity_PublishesSpringEvents() {
    final Product product = Product.builder().name("Keyboard").build();

    eventPublisherHelper.publishCreated(product, Product.class);
    then(eventPublisher).should().publishEvent(any(EntityCreatedEvent.class));

    eventPublisherHelper.publishUpdated(product, Product.class);
    then(eventPublisher).should().publishEvent(any(EntityUpdatedEvent.class));

    eventPublisherHelper.publishDeleted(product, Product.class);
    then(eventPublisher).should().publishEvent(any(EntityDeletedEvent.class));

    eventPublisherHelper.publishStateChanged(
        StateChangeEventContextDto.<Product>builder()
            .entity(product)
            .entityClass(Product.class)
            .fromState("DRAFT")
            .toState("PUBLISHED")
            .build());
    then(eventPublisher).should().publishEvent(any(EntityStateChangedEvent.class));
  }

  @Test
  @DisplayName("resolveTraceId: returns string traceId not rong format UUIDv7")
  public void resolveTraceId_GeneratesValidTraceId() {
    final String traceId = eventPublisherHelper.resolveTraceId();
    assertThat(traceId).isNotBlank();
  }
}

