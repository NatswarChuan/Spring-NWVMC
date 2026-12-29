package io.github.natswarchuan.common.constant;

/**
 * Constants for the Caffeine L1 Cache configuration and SpEL key expressions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class CacheConstant {

  private CacheConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Cache region name storing entity and JPA relationship metadata. */
  public static final String CACHE_ENTITY_METADATA = "entityMetadataCache";

  /** Cache region name storing entity details by identifier. */
  public static final String CACHE_ENTITY_BY_ID = "entityByIdCache";

  /** SpEL expression building the cache key from the fully qualified entity name and ID. */
  public static final String SPEL_KEY_ENTITY_BY_ID = "#entityClass.name + ':' + #id";

  /** SpEL expression building the cache key for upsert/create payloads carrying an identifier. */
  public static final String SPEL_KEY_ENTITY_UPSERT =
      "#entityClass.name + ':' + (#result != null ? #result.id : (#payload != null ? #payload.id : ''))";

  /** SpEL expression building the cache key from FQCN and {@code sourceId} parameter. */
  public static final String SPEL_KEY_ENTITY_SOURCE_ID = "#entityClass.name + ':' + #sourceId";

  /** Fallback tenant scope segment used when no multi-tenant context is bound. */
  public static final String DEFAULT_CACHE_TENANT_SCOPE = "global";

  /** SpEL expression building the cache key from the fully qualified entity class name. */
  public static final String SPEL_KEY_ENTITY_NAME = "#entityClass.name";

  /** Default initial capacity of the cache region. */
  public static final int DEFAULT_INITIAL_CAPACITY = 64;

  /** Maximum number of entries in the cache region. */
  public static final long DEFAULT_MAXIMUM_SIZE = 5000L;

  /** Default expire-after-write duration (in minutes). */
  public static final long DEFAULT_EXPIRE_MINUTES = 30L;

  // Supported Cache Engine Types
  public static final String CACHE_TYPE_CAFFEINE = "CAFFEINE";
  public static final String CACHE_TYPE_REDIS = "REDIS";
  public static final String CACHE_TYPE_TWO_TIER = "TWO_TIER";
  public static final String CACHE_TYPE_SIMPLE = "SIMPLE";
  public static final String CACHE_TYPE_NONE = "NONE";

  // Redis Cache Defaults
  public static final long DEFAULT_REDIS_TTL_SECONDS = 3600L;
  public static final String DEFAULT_REDIS_KEY_PREFIX = "nwvmc:cache:";

  /** Redis Pub/Sub channel name broadcasting cross-pod L1 evictions. */
  public static final String CHANNEL_CACHE_EVICT = "nwvmc:cache:evict";

  /** Wire token denoting prefix eviction rather than single-key eviction. */
  public static final String TOKEN_PREFIX = "PREFIX";

  /** Reflective method name publishing a payload on {@code StringRedisTemplate}. */
  public static final String METHOD_CONVERT_AND_SEND = "convertAndSend";

  /** Sentinel value indicating an expired or missing Redis key. */
  public static final long REDIS_PTTL_EXPIRED_OR_MISSING = -2L;

  /** Sentinel value indicating a Redis key without an expiration timestamp. */
  public static final long REDIS_PTTL_NO_EXPIRATION = -1L;

  /** Redis key region/key delimiter used by Spring Data Redis caches. */
  public static final String REDIS_KEY_SEPARATOR = "::";

  /** Diagnostic string label for two-tier L1+L2 cache manager proxies. */
  public static final String TWO_TIER_MANAGER_LABEL = "TwoTierCacheManager[L1+L2]";

  /** Class name of Spring Data Redis {@code RedisMessageListenerContainer}. */
  public static final String CLASS_REDIS_MESSAGE_LISTENER_CONTAINER =
      "org.springframework.data.redis.listener.RedisMessageListenerContainer";

  /** Class name of Spring Data Redis {@code MessageListener}. */
  public static final String CLASS_REDIS_MESSAGE_LISTENER =
      "org.springframework.data.redis.connection.MessageListener";

  /** Class name of Spring Data Redis {@code ChannelTopic}. */
  public static final String CLASS_REDIS_CHANNEL_TOPIC =
      "org.springframework.data.redis.listener.ChannelTopic";

  /** Class name of Spring Data Redis {@code Topic}. */
  public static final String CLASS_REDIS_TOPIC =
      "org.springframework.data.redis.listener.Topic";

  /** Reflective setter wiring connection factory onto listener container. */
  public static final String METHOD_SET_CONNECTION_FACTORY = "setConnectionFactory";

  /** Reflective method registering a listener on listener container. */
  public static final String METHOD_ADD_MESSAGE_LISTENER = "addMessageListener";

  /** Reflective initialization callback on listener container. */
  public static final String METHOD_AFTER_PROPERTIES_SET = "afterPropertiesSet";

  /** Reflective lifecycle start method on listener container. */
  public static final String METHOD_START = "start";

  /** Reflective Redis connection {@code publish(byte[], byte[])} method name. */
  public static final String METHOD_PUBLISH = "publish";

  /** Reflective {@code MessageListener#onMessage} method name. */
  public static final String METHOD_ON_MESSAGE = "onMessage";

  /** Reflective {@code Message#getBody} method name. */
  public static final String METHOD_GET_BODY = "getBody";

  /** Reflective connection close method name. */
  public static final String METHOD_CLOSE = "close";

  /** Info log emitted when cross-pod Redis cache invalidation subscriber starts. */
  public static final String LOG_INFO_REDIS_CACHE_PUBSUB_SUBSCRIBED =
      "Subscribed two-tier L1 cache invalidation listener to Redis channel={}";

  /** Debug log emitted when optional Redis Pub/Sub listener classes are absent. */
  public static final String LOG_DEBUG_REDIS_CACHE_PUBSUB_SKIPPED =
      "Skipped Redis Pub/Sub cache invalidation subscription for channel={}: {}";

  /** Action token for single-key JSON cache invalidation messages. */
  public static final String ACTION_EVICT = "EVICT";

  /** Action token for region-clear JSON cache invalidation messages. */
  public static final String ACTION_CLEAR = "CLEAR";

  /** Action token for prefix-evict JSON cache invalidation messages. */
  public static final String ACTION_PREFIX = "PREFIX";

  /** Channel suffix appended to configured Pub/Sub prefix for cache invalidation. */
  public static final String CHANNEL_CACHE_EVICT_SUFFIX = "cache:evict";

  /** Reflective lifecycle stop method name for {@code RedisMessageListenerContainer}. */
  public static final String METHOD_STOP = "stop";

  /** Reflective lifecycle destroy method name for {@code RedisMessageListenerContainer}. */
  public static final String METHOD_DESTROY = "destroy";

  /** Debug log when ignoring legacy or malformed non-JSON cache eviction message. */
  public static final String LOG_DEBUG_CACHE_INVALIDATION_IGNORED =
      "Ignoring malformed or legacy cache invalidation message on channel";

  /** Warning log when Redis Pub/Sub publish fails for cache eviction. */
  public static final String LOG_WARN_CACHE_PUBSUB_PUBLISH_FAILED =
      "Redis cache invalidation publish failed on channel={}: {}";

  /** Warning log when Redis Pub/Sub listener container fails to start or stop. */
  public static final String LOG_WARN_CACHE_PUBSUB_LIFECYCLE =
      "Redis cache invalidation listener error on channel={}: {}";

  /** Warning log when L1 Caffeine TTL exceeds L2 Redis TTL in two-tier cache mode. */
  public static final String LOG_WARN_L1_TTL_EXCEEDS_L2 =
      "Two-tier L1 Caffeine TTL ({}m) exceeds L2 Redis TTL ({}s); consider lowering L1 TTL or enabling inspect-pttl-on-backfill";

  /** Active reflective Redis Pub/Sub listener containers stopped on {@code ContextClosedEvent}. */
  public static final java.util.List<Object> ACTIVE_REDIS_PUBSUB_CONTAINERS =
      new java.util.concurrent.CopyOnWriteArrayList<>();
}
