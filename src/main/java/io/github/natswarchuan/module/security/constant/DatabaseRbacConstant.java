package io.github.natswarchuan.module.security.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.Set;

/**
 * Constants supporting database-driven declarative RBAC introspection, caching, JPQL loading, and
 * Spring Security authority synthesis.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DatabaseRbacConstant {

  private DatabaseRbacConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Cache key holding the compiled database RBAC snapshot in Caffeine L1 memory. */
  public static final String CACHE_KEY_SNAPSHOT = "db-rbac-snapshot";

  /** Maximum bounded Caffeine cache entries for database RBAC snapshots. */
  public static final long SNAPSHOT_CACHE_MAX_SIZE = 16L;

  /** Wildcard token matching all resources, actions, roles, or tenants. */
  public static final String WILDCARD_TOKEN = "*";

  /** Action category label representing read operations. */
  public static final String ACTION_READ = "READ";

  /** Action category label representing write/mutation operations. */
  public static final String ACTION_WRITE = "WRITE";

  /** Action category label representing delete operations. */
  public static final String ACTION_DELETE = "DELETE";

  /** Policy rule effect granting access to matching roles or permissions. */
  public static final String EFFECT_ALLOW = "ALLOW";

  /** Policy rule effect explicitly denying access to matching callers. */
  public static final String EFFECT_DENY = "DENY";

  /** Standard Spring Security role prefix used for automatic normalization. */
  public static final String ROLE_PREFIX = "ROLE_";

  /** Standard getter method prefix stripped during accessor property extraction. */
  public static final String GETTER_PREFIX_GET = "get";

  /** Standard boolean getter prefix stripped during accessor property extraction. */
  public static final String GETTER_PREFIX_IS = "is";

  /** Dynamic JPQL select query prefix built strictly from JPA metamodel entity names. */
  public static final String JPQL_SELECT_PREFIX = "SELECT e FROM ";

  /** Dynamic JPQL select alias suffix. */
  public static final String JPQL_SELECT_SUFFIX = " e";

  /** Colon separator for composite resource:action permission matching. */
  public static final String PERMISSION_SEPARATOR = ":";

  /** Operation identifier logged during database RBAC snapshot reload. */
  public static final String OP_RELOAD_DB_RBAC = "reloadDatabaseRbacSnapshot";

  /** Operation identifier logged during database RBAC cache invalidation. */
  public static final String OP_INVALIDATE_DB_RBAC = "invalidateDatabaseRbacCache";

  /** Configuration error code emitted when a database RBAC entity misses mandatory field tags. */
  public static final String ERR_DB_RBAC_CONFIG = "error.configuration.invalid.database.rbac";

  /** Default policy rule priority assigned when entity priority is unspecified. */
  public static final int DEFAULT_PRIORITY = 100;

  /** Default millisecond multiplier converting TTL seconds to milliseconds. */
  public static final long MILLIS_PER_SECOND = 1000L;

  /** Diagnostic log template emitted when dynamic DB RBAC snapshot finishes loading. */
  public static final String LOG_SNAPSHOT_LOADED =
      "Database RBAC Snapshot loaded: roles={}, permissions={}, subjects={}, policies={}";

  /** Diagnostic log template emitted when a database RBAC mutation evicts the snapshot cache. */
  public static final String LOG_CACHE_INVALIDATED =
      "Database RBAC Snapshot cache invalidated due to mutation on [{}]";

  /** Warning template emitted when dynamic DB RBAC query execution fails. */
  public static final String LOG_LOAD_FAILED =
      "Failed to load Database RBAC snapshot from EntityManager: {}";

  /** Valid policy effect values supported by {@code @PolicyEffect}. */
  public static final Set<String> VALID_POLICY_EFFECTS = Set.of(EFFECT_ALLOW, EFFECT_DENY);

  /** JPQL soft-delete filter clause appended when querying BaseAuditEntity RBAC tables. */
  public static final String JPQL_SOFT_DELETE_FILTER = " WHERE e.deleted = false";

  /** Warning logged when cached last-known-good DB RBAC snapshot exceeds grace expiry. */
  public static final String LOG_STALE_GRACE_EXPIRED =
      "Last-known-good DB RBAC snapshot exceeded grace limit ({} ms); failing closed";
}
