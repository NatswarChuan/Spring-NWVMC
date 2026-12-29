package io.github.natswarchuan.module.event.dto;

import io.github.natswarchuan.module.event.constant.CloudEventConstant;
import java.time.Instant;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Strongly-typed data transfer object adhering strictly to the CNCF CloudEvents 1.0 Specification.
 *
 * <p>CloudEvents is a specification for describing event data in common formats to provide
 * interoperability across services, platforms and systems.
 *
 * @param <T> payload data type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class CloudEventEnvelopeDto<T> {

  /** CNCF CloudEvents specification version (strictly "1.0"). */
  @Builder.Default
  private String specversion = CloudEventConstant.SPEC_VERSION_1_0;

  /** Unique identifier for the event (UUIDv7 format). */
  private String id;

  /** Identifies the context in which an event happened (URI-reference). */
  private String source;

  /** Type of occurrence which has happened. */
  private String type;

  /** Content type of the data value (e.g. application/json). */
  @Builder.Default
  private String datacontenttype = CloudEventConstant.CONTENT_TYPE_JSON;

  /** Timestamp of when the occurrence happened (ISO-8601 UTC). */
  @Builder.Default
  private Instant time = Instant.now();

  /** The event payload data. */
  private T data;

  /** Distributed tracing W3C traceparent context. */
  private String traceparent;
}

