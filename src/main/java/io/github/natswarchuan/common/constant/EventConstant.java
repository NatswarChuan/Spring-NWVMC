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

  /** Default global ceiling on total active SSE emitters across all entities and tenants. */
  public static final int DEFAULT_MAX_TOTAL_SSE_EMITTERS = 10_000;

  /** Daemon thread name assigned to the SSE half-open connection heartbeat sweeper. */
  public static final String SSE_SWEEPER_THREAD_NAME = "nwvmc-sse-sweeper";

  /** Debug log emitted when the SSE sweeper shuts down after its registry is collected. */
  public static final String LOG_SSE_SWEEPER_GC_SHUTDOWN =
      "Shutting down SSE heartbeat sweeper because owning SseEmitterRegistryHelper was collected";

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

  /** Column distinguishing standard domain outbox records from durable CloudEvents. */
  public static final String COL_OUTBOX_EVENT_KIND = "event_kind";

  /** Column storing the CloudEvent URI source attribute when {@code event_kind = CLOUDEVENT}. */
  public static final String COL_OUTBOX_CLOUD_EVENT_SOURCE = "cloud_event_source";

  /** Outbox record discriminator for standard entity lifecycle domain events. */
  public static final String EVENT_KIND_DOMAIN = "DOMAIN";

  /** Outbox record discriminator for durable CNCF CloudEvents 1.0 envelopes. */
  public static final String EVENT_KIND_CLOUDEVENT = "CLOUDEVENT";

  /** Default batch size when polling pending outbox messages from the database. */
  public static final int OUTBOX_POLL_BATCH_SIZE = 50;

  /** Maximum retry count for failed outbox events before marking as permanently failed. */
  public static final int OUTBOX_MAX_RETRIES = 5;

  /** Base exponential backoff delay in seconds before retrying a failed outbox row. */
  public static final long OUTBOX_BACKOFF_BASE_SECONDS = 5L;

  /** Maximum backoff delay cap in seconds between outbox retries. */
  public static final long OUTBOX_BACKOFF_MAX_SECONDS = 300L;

  /** Lease timeout in seconds after which a PROCESSING outbox row is eligible for reclaim. */
  public static final long OUTBOX_LEASE_TIMEOUT_SECONDS = 60L;

  /** Fixed polling interval in seconds for the background outbox scheduler. */
  public static final long OUTBOX_POLLER_INTERVAL_SECONDS = 15L;

  /** Daemon thread name assigned to the pure-Java background outbox poller. */
  public static final String OUTBOX_POLLER_THREAD_NAME = "nwvmc-outbox-poller";

  /** Database column name storing the worker ID holding an active outbox lease. */
  public static final String COL_OUTBOX_LOCKED_BY = "locked_by";

  /** Database column name storing the UTC timestamp when an outbox lease was acquired. */
  public static final String COL_OUTBOX_LOCKED_AT = "locked_at";

  /** Database column name storing the earliest UTC timestamp for next retry attempt. */
  public static final String COL_OUTBOX_NEXT_RETRY_AT = "next_retry_at";

  /** Database column name storing JPA optimistic-locking version on outbox rows. */
  public static final String COL_OUTBOX_VERSION = "version";

  /** Maximum character length persisted in {@code OutboxEvent.errorMessage}. */
  public static final int MAX_ERROR_MESSAGE_LENGTH = 500;

  /** Upper bound of sequential drain cycles executed per post-commit trigger. */
  public static final int MAX_DRAIN_CYCLES_PER_TRIGGER = 10;

  /** Parameter name carrying the expected worker lease identifier during fenced updates. */
  public static final String PARAM_PUBLISHED_STATUS = "publishedStatus";

  /** Parameter name carrying truncated dispatch error message during Phase 3 completion. */
  public static final String PARAM_ERROR_MESSAGE = "errorMessage";

  /** Parameter name carrying updated retry count during Phase 3 completion. */
  public static final String PARAM_RETRY_COUNT = "retryCount";

  /** Parameter name carrying next retry timestamp during Phase 3 completion. */
  public static final String PARAM_NEXT_RETRY_AT = "nextRetryAt";

  /** Log message emitted once per batch when no outbox dispatchers are registered. */
  public static final String LOG_OUTBOX_NO_DISPATCHERS =
      "No OutboxEventDispatcherProvider beans registered; retaining outbox event {} as PENDING";

  /** Log message emitted when a post-commit outbox drain throws an isolated error. */
  public static final String LOG_OUTBOX_AFTER_COMMIT_ERROR =
      "Isolated post-commit outbox drain failure (business tx already committed): {}";

  /** Log message emitted when a fenced Phase-3 update detects lost lease ownership. */
  public static final String LOG_OUTBOX_FENCED_MISS =
      "Skipped Phase-3 outbox update for id={} because lease owner {} was superseded";

  /** Outbox status when an operator explicitly skips a FAILED row to unblock FIFO ordering. */
  public static final String OUTBOX_STATUS_SKIPPED = "SKIPPED";

  /** Minimum interval in seconds between periodic SSE heartbeat sweeps. */
  public static final long MIN_SSE_SWEEP_INTERVAL_SECONDS = 1L;

  /** Default interval in seconds between periodic SSE heartbeat sweeps. */
  public static final long DEFAULT_SSE_HEARTBEAT_SECONDS = 15L;

  /** Debug log emitted when a background outbox poll tick catches an exception. */
  public static final String LOG_OUTBOX_POLL_TICK_FAILED =
      "Background outbox poll tick failed: {}";

  /** Debug log emitted when the daemon outbox poller shuts down after helper GC collection. */
  public static final String LOG_OUTBOX_POLLER_GC_SHUTDOWN =
      "Shutting down daemon outbox poller because its TransactionalOutboxHelper was reclaimed";

  /** Weak registry mapping active ApplicationContexts to their daemon outbox executors. */
  public static final java.util.WeakHashMap<Object, java.util.concurrent.ScheduledExecutorService>
      ACTIVE_OUTBOX_POLLERS = new java.util.WeakHashMap<>();

  /** Weak registry mapping active ApplicationContexts to weakly held outbox helpers. */
  public static final java.util.WeakHashMap<
          Object, java.lang.ref.WeakReference<io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper>>
      ACTIVE_OUTBOX_HELPERS = new java.util.WeakHashMap<>();

  /** JPQL named parameter key for terminal SKIPPED status. */
  public static final String PARAM_SKIPPED_STATUS = "skippedStatus";

  /** JPQL query selecting eligible PENDING or zombie/expired-lease PROCESSING rows with UUIDv7 HoL ordering. */
  public static final String JPQL_SELECT_ELIGIBLE_OUTBOX =
      "SELECT o FROM OutboxEvent o WHERE ((o.status = :status AND (o.nextRetryAt IS NULL OR o.nextRetryAt <= :now)) OR (o.status = :processingStatus AND (o.lockedAt IS NULL OR o.lockedAt < :staleCutoff))) AND NOT EXISTS (SELECT older.id FROM OutboxEvent older WHERE older.aggregateType = o.aggregateType AND older.aggregateId = o.aggregateId AND older.status NOT IN (:publishedStatus, :skippedStatus) AND older.id < o.id) ORDER BY o.id ASC";

  /** JPQL atomic claim update setting PROCESSING status, lease holder, lease timestamp, and version. */
  public static final String JPQL_CLAIM_OUTBOX_WITH_LEASE =
      "UPDATE OutboxEvent o SET o.status = :newStatus, o.lockedBy = :lockedBy, o.lockedAt = :lockedAt, o.version = COALESCE(o.version, 0) + 1 WHERE o.id = :id AND (o.status = :status OR (o.status = :newStatus AND (o.lockedAt IS NULL OR o.lockedAt < :staleCutoff)))";

  /** JPQL fenced completion update matching worker lease owner and incrementing version. */
  public static final String JPQL_FINISH_OUTBOX_WITH_LEASE =
      "UPDATE OutboxEvent o SET o.status = :status, o.lockedBy = NULL, o.lockedAt = NULL, o.retryCount = :retryCount, o.nextRetryAt = :nextRetryAt, o.errorMessage = :errorMessage, o.version = COALESCE(o.version, 0) + 1 WHERE o.id = :id AND o.lockedBy = :lockedBy";

  /** Debug log emitted when Phase-2 CloudEvent publication fails for an outbox row. */
  public static final String LOG_OUTBOX_CLOUDEVENT_FAILED =
      "Phase-2 CloudEvent publication failed for outbox event id={}: {}";
}
