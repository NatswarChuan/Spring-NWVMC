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
}
