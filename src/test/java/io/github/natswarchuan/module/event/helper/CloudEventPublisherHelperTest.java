package io.github.natswarchuan.module.event.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import io.github.natswarchuan.module.event.constant.CloudEventConstant;
import io.github.natswarchuan.module.event.dto.CloudEventEnvelopeDto;
import java.lang.annotation.Annotation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Unit tests verifying {@link CloudEventPublisherHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@ExtendWith(MockitoExtension.class)
class CloudEventPublisherHelperTest {

  @Mock
  private ApplicationEventPublisher eventPublisher;

  private CloudEventPublisherHelper helper;

  @BeforeEach
  void setUp() {
    helper = new CloudEventPublisherHelper(eventPublisher);
    MDC.clear();
  }

  static class SampleEntity {
    private String name = "Test";
    public String getName() {
      return name;
    }
  }

  private PublishCloudEvent createMockAnnotation(
      final String type, final String source, final boolean onCreate, final boolean onUpdate, final boolean onDelete) {
    return new PublishCloudEvent() {
      @Override
      public Class<? extends Annotation> annotationType() {
        return PublishCloudEvent.class;
      }
      @Override
      public String eventType() {
        return type;
      }
      @Override
      public String source() {
        return source;
      }
      @Override
      public boolean publishOnCreate() {
        return onCreate;
      }
      @Override
      public boolean publishOnUpdate() {
        return onUpdate;
      }
      @Override
      public boolean publishOnDelete() {
        return onDelete;
      }
    };
  }

  @Test
  @DisplayName("Should publish CloudEvent on entity created with auto-derived metadata")
  void testPublishEntityCreatedAutoDerived() {
    final SampleEntity entity = new SampleEntity();
    helper.publishEntityCreated(entity, SampleEntity.class, null);

    final ArgumentCaptor<CloudEventEnvelopeDto<SampleEntity>> captor =
        ArgumentCaptor.forClass(CloudEventEnvelopeDto.class);
    verify(eventPublisher).publishEvent(captor.capture());

    final CloudEventEnvelopeDto<SampleEntity> event = captor.getValue();
    assertThat(event.getType()).isEqualTo("io.github.natswarchuan.sampleentity.created");
    assertThat(event.getSource()).isEqualTo("/sampleentity");
    assertThat(event.getData()).isSameAs(entity);
    assertThat(event.getId()).isNotBlank();
  }

  @Test
  @DisplayName("Should publish CloudEvent with custom eventType and source")
  void testPublishWithCustomAnnotation() {
    final SampleEntity entity = new SampleEntity();
    final PublishCloudEvent annotation = createMockAnnotation("custom.order.created", "/api/v1/orders", true, true, true);

    helper.publishEntityCreated(entity, SampleEntity.class, annotation);

    final ArgumentCaptor<CloudEventEnvelopeDto<SampleEntity>> captor =
        ArgumentCaptor.forClass(CloudEventEnvelopeDto.class);
    verify(eventPublisher).publishEvent(captor.capture());

    final CloudEventEnvelopeDto<SampleEntity> event = captor.getValue();
    assertThat(event.getType()).isEqualTo("custom.order.created");
    assertThat(event.getSource()).isEqualTo("/api/v1/orders");
  }

  @Test
  @DisplayName("Should skip publication when disabled by annotation")
  void testSkipWhenDisabled() {
    final SampleEntity entity = new SampleEntity();
    final PublishCloudEvent disabledAnnotation = createMockAnnotation("", "", false, false, false);

    helper.publishEntityCreated(entity, SampleEntity.class, disabledAnnotation);
    helper.publishEntityUpdated(entity, SampleEntity.class, disabledAnnotation);
    helper.publishEntityDeleted(entity, SampleEntity.class, disabledAnnotation);

    verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any());
  }

  @Test
  @DisplayName("Should skip publication when entity is null")
  void testSkipWhenEntityNull() {
    helper.publishEntityCreated(null, SampleEntity.class, null);
    helper.publishEntityUpdated(null, SampleEntity.class, null);
    helper.publishEntityDeleted(null, SampleEntity.class, null);

    verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any());
  }

  @Test
  @DisplayName("Should publish on entity updated and deleted")
  void testPublishUpdateAndDelete() {
    final SampleEntity entity = new SampleEntity();
    helper.publishEntityUpdated(entity, SampleEntity.class, null);
    helper.publishEntityDeleted(entity, SampleEntity.class, null);

    final ArgumentCaptor<CloudEventEnvelopeDto<SampleEntity>> captor =
        ArgumentCaptor.forClass(CloudEventEnvelopeDto.class);
    verify(eventPublisher, org.mockito.Mockito.times(2)).publishEvent(captor.capture());
  }

  @Test
  @DisplayName("Should resolve trace ID from MDC if present")
  void testResolveTraceIdFromMdc() {
    MDC.put(CommonConstant.KEY_TRACE_ID, "trace-abc-123");
    final String traceId = helper.resolveTraceId();
    assertThat(traceId).isEqualTo("trace-abc-123");
  }
}

