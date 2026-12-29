package io.github.natswarchuan.module.cluster.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants and atomic Redis Lua scripts backing the built-in pure-Java multi-pod Redis SPI pack.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class ClusterConstant {

  /** Class name of Spring Data Redis {@code StringRedisTemplate}. */
  public static final String CLASS_STRING_REDIS_TEMPLATE =
      "org.springframework.data.redis.core.StringRedisTemplate";

  /** Class name of Spring Data Redis {@code DefaultRedisScript}. */
  public static final String CLASS_DEFAULT_REDIS_SCRIPT =
      "org.springframework.data.redis.core.script.DefaultRedisScript";

  /** Class name of Spring Data Redis {@code RedisScript}. */
  public static final String CLASS_REDIS_SCRIPT =
      "org.springframework.data.redis.core.script.RedisScript";

  /** Key prefix for distributed idempotency entries. */
  public static final String PREFIX_IDEMPOTENCY = "idem:";

  /** Key prefix for fenced distributed locks. */
  public static final String PREFIX_LOCK = "lock:";

  /** Key prefix for atomic fixed-window rate-limit buckets. */
  public static final String PREFIX_RATE_LIMIT = "rl:";

  /** Key prefix for bounded entity audit trail lists. */
  public static final String PREFIX_AUDIT = "audit:";

  /** Channel suffix for realtime SSE/WebSocket fan-out. */
  public static final String CHANNEL_REALTIME = "realtime";

  /** Lua script performing atomic compare-and-delete when stored token matches ARGV[1]. */
  public static final String LUA_COMPARE_AND_DELETE =
      "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

  /** Lua script performing atomic compare-and-set with millisecond TTL. */
  public static final String LUA_COMPARE_AND_SET_PX =
      "if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('set', KEYS[1], ARGV[2], 'PX', ARGV[3]) return 1 else return 0 end";

  /** Lua script performing atomic SET NX PX acquisition. */
  public static final String LUA_SET_NX_PX =
      "if redis.call('set', KEYS[1], ARGV[1], 'NX', 'PX', ARGV[2]) then return 1 else return 0 end";

  /** Lua script incrementing a fixed-window rate counter and self-healing missing expiry. */
  public static final String LUA_RATE_LIMIT_INCR =
      "local c = redis.call('incr', KEYS[1]); local ttl = redis.call('pttl', KEYS[1]); if c == 1 or ttl < 0 then redis.call('pexpire', KEYS[1], ARGV[1]); end; return c";

  /** Lua script atomically appending, trimming, and setting TTL on a Redis audit trail list. */
  public static final String LUA_AUDIT_RPUSH_TRIM_EXPIRE =
      "redis.call('rpush', KEYS[1], ARGV[1]); redis.call('ltrim', KEYS[1], ARGV[2], -1); redis.call('expire', KEYS[1], ARGV[3]); return 1";

  /** Value prefix identifying {@code evaluateIdempotency} claims. */
  public static final String STATE_EVAL_PREFIX = "EVAL|";

  /** Value prefix identifying {@code claimInFlightKeyWithToken} fencing claims. */
  public static final String STATE_PROC_PREFIX = "PROC|";

  /** Value prefix identifying completed idempotency records. */
  public static final String STATE_HIT_PREFIX = "HIT|";

  /** Default maximum audit trail entries retained per entity in Redis. */
  public static final int DEFAULT_AUDIT_MAX_ENTRIES = 200;

  /** Dependency label for Redis cluster backend errors. */
  public static final String DEPENDENCY_REDIS = "REDIS";

  /** Warning emitted when Redis audit trail persistence fails. */
  public static final String LOG_WARN_AUDIT_REDIS_FAILED =
      "Redis audit trail operation failed for key={}: {}";

  /** Warning emitted when Redis realtime Pub/Sub broadcast fails. */
  public static final String LOG_WARN_REALTIME_BROADCAST_FAILED =
      "Redis realtime Pub/Sub broadcast failed on channel={}: {}";

  /** Warning emitted when Redis distributed lock check fails. */
  public static final String LOG_WARN_LOCK_REDIS_FAILED =
      "Redis distributed lock operation failed for key={}: {}";

  /** Warning emitted when Redis idempotency backing store is unavailable. */
  public static final String LOG_WARN_IDEMPOTENCY_REDIS_UNAVAILABLE =
      "Redis idempotency store unavailable for key={}; returning 503";

  /** Debug log when skipping corrupted audit JSON entry in Redis list. */
  public static final String LOG_DEBUG_AUDIT_PARSE_FAILED =
      "Skipping malformed Redis audit entry: {}";

  /** Redacted realtime Pub/Sub envelope field holding event type. */
  public static final String ENVELOPE_EVENT_TYPE = "eventType";

  /** Redacted realtime Pub/Sub envelope field holding entity simple class name. */
  public static final String ENVELOPE_ENTITY_TYPE = "entityType";

  /** Redacted realtime Pub/Sub envelope field holding trace identifier. */
  public static final String ENVELOPE_TRACE_ID = "traceId";

  /** Redacted realtime Pub/Sub envelope field holding epoch millisecond timestamp. */
  public static final String ENVELOPE_TIMESTAMP = "timestamp";

  /** Field delimiter separating fencing token from status in stored Redis idempotency values. */
  public static final String TOKEN_STATUS_SEPARATOR = "|";

  /** Status suffix indicating in-flight processing claim. */
  public static final String STATE_PROCESSING = "PROCESSING";

  /** Status suffix indicating completed execution entry. */
  public static final String STATE_HIT = "HIT";

  /** Reflective execute method name on {@code RedisTemplate}. */
  public static final String METHOD_EXECUTE = "execute";

  /** Reflective delete method name on {@code RedisTemplate}. */
  public static final String METHOD_DELETE = "delete";

  /** Reflective hasKey method name on {@code RedisTemplate}. */
  public static final String METHOD_HAS_KEY = "hasKey";

  /** Reflective opsForList method name on {@code RedisTemplate}. */
  public static final String METHOD_OPS_FOR_LIST = "opsForList";

  /** Reflective opsForValue method name on {@code RedisTemplate}. */
  public static final String METHOD_OPS_FOR_VALUE = "opsForValue";

  /** Reflective rightPush method name on {@code ListOperations}. */
  public static final String METHOD_RIGHT_PUSH = "rightPush";

  /** Reflective trim method name on {@code ListOperations}. */
  public static final String METHOD_TRIM = "trim";

  /** Reflective range method name on {@code ListOperations}. */
  public static final String METHOD_RANGE = "range";

  /** Reflective expire method name on {@code RedisTemplate}. */
  public static final String METHOD_EXPIRE = "expire";

  /** Default Redis key namespace prefix. */
  public static final String DEFAULT_KEY_PREFIX = "nwvmc:";

  /** Default Redis Pub/Sub channel prefix. */
  public static final String DEFAULT_PUBSUB_CHANNEL_PREFIX = "nwvmc:pubsub:";

  /** Minimum Redis TTL/lease duration in milliseconds. */
  public static final long MIN_REDIS_TTL_MILLIS = 1000L;

  /** Milliseconds per second multiplier. */
  public static final long MILLIS_PER_SECOND = 1000L;

  /** Default audit trail retention TTL in seconds (30 days). */
  public static final long DEFAULT_AUDIT_TTL_SECONDS = 2592000L;

  /** Minimum audit trail retention TTL in seconds (1 minute). */
  public static final long MIN_AUDIT_TTL_SECONDS = 60L;

  /** Lua script boolean success return value. */
  public static final long LUA_SUCCESS = 1L;

  /** Default numeric fallback value when Redis script execution yields no result. */
  public static final long DEFAULT_LONG_ZERO = 0L;

  /** Redis list tail index sentinel for range/trim commands. */
  public static final long LIST_TAIL_INDEX = -1L;

  /** Default listener execution order for cross-pod Redis Pub/Sub broadcaster. */
  public static final int REALTIME_BROADCASTER_ORDER = 60;

  /** Key delimiter separating entity name and identifier inside Redis audit keys. */
  public static final String AUDIT_KEY_SEPARATOR = ":";

  /** Bean name for Redis idempotency store SPI. */
  public static final String BEAN_REDIS_IDEMPOTENCY = "redisIdempotencyStoreProvider";

  /** Bean name for Redis distributed lock SPI. */
  public static final String BEAN_REDIS_LOCK = "redisDistributedLockProvider";

  /** Bean name for Redis rate limiter SPI. */
  public static final String BEAN_REDIS_RATE_LIMITER = "redisRateLimiterProvider";

  /** Bean name for Redis audit trail store SPI. */
  public static final String BEAN_REDIS_AUDIT = "redisAuditTrailStoreProvider";

  /** Bean name for Redis realtime Pub/Sub broadcaster listener. */
  public static final String BEAN_REDIS_REALTIME = "redisRealtimePubSubBroadcasterHelper";

  /** Public Spring Data Redis interface {@code ValueOperations} for JPMS-safe lookup. */
  public static final String CLASS_VALUE_OPERATIONS =
      "org.springframework.data.redis.core.ValueOperations";

  /** Public Spring Data Redis interface {@code ListOperations} for JPMS-safe lookup. */
  public static final String CLASS_LIST_OPERATIONS =
      "org.springframework.data.redis.core.ListOperations";

  /** Warning emitted when Redis idempotency completion CAS fails ownership check. */
  public static final String LOG_WARN_IDEMPOTENCY_CAS_REJECTED =
      "Redis idempotency completion CAS did not match active key={}";

  /** Warning emitted when Redis Lua script execution fails or returns non-Long result. */
  public static final String LOG_WARN_REDIS_SCRIPT_FAILED =
      "Redis Lua script execution failed: reason={}";

  /** Warning emitted when {@code StringRedisTemplate} is unavailable during script execution. */
  public static final String LOG_WARN_REDIS_TEMPLATE_UNAVAILABLE =
      "Redis StringRedisTemplate or script classes unavailable; returning null for fail-closed handling";

  /** Warning emitted when Redis rate limiter rejects traffic fail-closed due to Redis outage. */
  public static final String LOG_WARN_RATE_LIMIT_REDIS_UNAVAILABLE =
      "Redis rate limiter unavailable; rejecting partitionKey={} fail-closed";

  /** Metrics subsystem tag for distributed idempotency operations. */
  public static final String SUBSYSTEM_IDEMPOTENCY = "idempotency";

  /** Metrics subsystem tag for distributed rate-limiter operations. */
  public static final String SUBSYSTEM_RATE_LIMIT = "rate_limit";

  /** Metrics subsystem tag for distributed lock operations. */
  public static final String SUBSYSTEM_LOCK = "lock";

  /** Metrics subsystem tag for distributed audit trail operations. */
  public static final String SUBSYSTEM_AUDIT = "audit";

  private ClusterConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
