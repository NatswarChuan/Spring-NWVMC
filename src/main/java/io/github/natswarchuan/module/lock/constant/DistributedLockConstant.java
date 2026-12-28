package io.github.natswarchuan.module.lock.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining default timeouts, error codes, and log formats for Distributed Locks.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DistributedLockConstant {

  private DistributedLockConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default time in milliseconds to wait attempting to acquire a lock before giving up. */
  public static final long DEFAULT_WAIT_TIME_MS = 3000L;

  /** Default maximum time in milliseconds to hold a lock before automatic expiration. */
  public static final long DEFAULT_LEASE_TIME_MS = 5000L;

  /** Error code thrown when lock acquisition times out or is rejected. */
  public static final String ERR_LOCK_ACQUISITION_FAILED = "error.distributed_lock.acquired_failed";

  /** Standard message explaining lock contention. */
  public static final String MSG_LOCK_TIMEOUT = "Resource is currently locked by another concurrent process. Please retry shortly.";

  /** Log message starting lock acquisition. */
  public static final String LOG_ACQUIRING_LOCK = "Attempting to acquire distributed lock: key={}, waitMs={}, leaseMs={}";

  /** Log message confirming lock acquisition. */
  public static final String LOG_LOCK_ACQUIRED = "Successfully acquired distributed lock: key={}";

  /** Log message starting lock release. */
  public static final String LOG_RELEASING_LOCK = "Releasing distributed lock: key={}";

  /** Cache key identifying the shared thread-safe SpelExpressionParser singleton. */
  public static final String KEY_DEFAULT_PARSER = "defaultParser";

  /** Maximum cached parsed SpEL expressions for lock keys. */
  public static final int MAX_SPEL_CACHE_SIZE = 1024;

  /** One-time warning emitted when operating with JVM-local locks outside dev/local profiles. */
  public static final String LOG_JVM_LOCAL_LOCK_WARNING =
      "DistributedLockManagerHelper is operating with JVM-local ReentrantLock leases; register a distributed DistributedLockProvider bean (e.g. Redis/Redisson) for multi-node deployments.";

  /** Maximum bounded lock entries retained in the in-memory lock registry. */
  public static final long MAX_LOCK_ENTRIES = 50_000L;

  /** Idle cache expiration duration in minutes for inactive distributed lock entries. */
  public static final long DEFAULT_IDLE_EXPIRE_MINUTES = 30L;

  /** Log message when an expired lock lease is evicted before re-acquisition. */
  public static final String LOG_EVICTED_EXPIRED_LEASE =
      "Evicting expired distributed lock lease for key={}";

  /** Log message emitted when evicting idle lock entries upon reaching registry capacity limit. */
  public static final String LOG_EVICTED_CAPACITY_LEASE =
      "Evicting idle expired distributed lock lease under capacity bound for key={}";

  /** Validation message emitted when a lock key or request DTO is null. */
  public static final String MSG_LOCK_KEY_REQUIRED = "Distributed lock key and request must not be null";
}

