package io.github.natswarchuan.common.constant;

/**
 * Standardized constants for Domain Events, Transactional Outbox, and Server-Sent Events (SSE) streaming.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class EventConstant {

  private EventConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Domain event type fired upon successful entity creation. */
  public static final String EVENT_TYPE_CREATED = "ENTITY_CREATED";

  /** Domain event type fired upon successful entity update. */
  public static final String EVENT_TYPE_UPDATED = "ENTITY_UPDATED";

  /** Domain event type fired upon successful entity deletion. */
  public static final String EVENT_TYPE_DELETED = "ENTITY_DELETED";

  /** Domain event type fired upon entity state transition. */
  public static final String EVENT_TYPE_STATE_CHANGED = "ENTITY_STATE_CHANGED";

  /** SSE event name published when an entity mutation occurs. */
  public static final String SSE_EVENT_NAME_CHANGE = "entity-change";

  /** SSE heartbeat event name sent periodically to preserve client connections. */
  public static final String SSE_EVENT_NAME_HEARTBEAT = "heartbeat";

  /** Payload data transmitted within SSE heartbeat frames. */
  public static final String SSE_HEARTBEAT_DATA = "ping";

  /** Default timeout duration for Server-Sent Events connections in milliseconds (30 minutes). */
  public static final long DEFAULT_SSE_TIMEOUT_MILLIS = 1800000L;

  /** Default multiplier translating heartbeat interval seconds into SSE emitter timeout ms. */
  public static final long DEFAULT_SSE_TIMEOUT_MULTIPLIER = 120L;

  /** Default maximum active SSE emitters allowed per entity topic. */
  public static final int DEFAULT_MAX_SSE_EMITTERS_PER_ENTITY = 1000;

  /** URI sub-path identifying real-time Server-Sent Events streaming endpoints. */
  public static final String SUBPATH_STREAM = "/stream";

  /** Log message format string when an SSE connection completes normally. */
  public static final String LOG_SSE_COMPLETED = "SSE connection completed for entity={}";

  /** Log message format string when an SSE connection times out. */
  public static final String LOG_SSE_TIMEOUT = "SSE connection timed out for entity={}";

  /** Log message format string when an SSE connection encounters an I/O error. */
  public static final String LOG_SSE_ERROR = "SSE connection error for entity={}: {}";

  /** Outbox status when an event is newly enqueued pending transmission. */
  public static final String OUTBOX_STATUS_PENDING = "PENDING";

  /** Outbox status when an active worker has atomically claimed the event for dispatch. */
  public static final String OUTBOX_STATUS_PROCESSING = "PROCESSING";

  /** Outbox status when an event has been successfully dispatched. */
  public static final String OUTBOX_STATUS_PUBLISHED = "PUBLISHED";

  /** Outbox status when event transmission failed and exhausted all retry attempts. */
  public static final String OUTBOX_STATUS_FAILED = "FAILED";

  /** Database table name storing transactional outbox event records. */
  public static final String TABLE_OUTBOX_EVENTS = "tbl_outbox_events";

  /** Default batch size when polling pending outbox messages from the database. */
  public static final int OUTBOX_POLL_BATCH_SIZE = 50;

  /** Maximum retry count for failed outbox events before marking as permanently failed. */
  public static final int OUTBOX_MAX_RETRIES = 5;
}
