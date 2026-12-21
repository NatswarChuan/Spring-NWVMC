package io.github.natswarchuan.core.customsql.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.CustomSqlResultMappingUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
import io.github.natswarchuan.core.customsql.provider.CustomSqlProvider;
import io.github.natswarchuan.core.customsql.util.CustomSqlMapMaskingUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlParameterParserUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlProviderInvokerUtil;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.cache.bridge.SpringCacheManagerBridge;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.query.NativeQuery;
import org.hibernate.transform.Transformers;

/**
 * Enterprise Custom SQL execution engine supporting {@code providerMethod()}, read-only SQL comment
 * stripping, JPA {@code Tuple} projection, caller field masking, singular 409 conflict checks, and
 * cache eviction on {@code modifying = true}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class CustomSqlExecutionHelper {

  private final EntityManager entityManager;
  private final ObjectMapper objectMapper;
  private final RuntimeContext frameworkContext;
  private final ControllerToApiProperties frameworkProperties;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible 3-arg constructor for unit tests without properties or masking. */
  public CustomSqlExecutionHelper(
      final EntityManager entityManager,
      final ObjectMapper objectMapper,
      final RuntimeContext frameworkContext) {
    this(entityManager, objectMapper, frameworkContext, null, null);
  }

  /** Primary DI constructor enforcing query guardrails and caller field masking. */
  public CustomSqlExecutionHelper(
      final EntityManager entityManager,
      final ObjectMapper objectMapper,
      final RuntimeContext frameworkContext,
      final ControllerToApiProperties frameworkProperties,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.entityManager = entityManager;
    this.objectMapper = objectMapper;
    this.frameworkContext = frameworkContext;
    this.frameworkProperties = frameworkProperties;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /** Executes a custom query method annotated with {@link CustomQuery}. */
  public Object executeCustomQuery(final Method method, final Object[] args) {
    final CustomQuery customQuery = method.getAnnotation(CustomQuery.class);
    if (Objects.isNull(customQuery)) {
      throw new InvalidParameterException(CommonConstant.FIELD_METHOD, method.getName());
    }
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        CommonConstant.STR_EXECUTE_CUSTOM_QUERY,
        method.getName());
    final Map<String, Object> paramMap = extractMethodParameters(method, args);
    final String sql = resolveSqlQuery(customQuery, method.getName(), paramMap);
    if (customQuery.modifying()) {
      final int affected =
          executeModifyingInTransaction(method.getName(), sql, paramMap, customQuery.nativeQuery());
      evictEntityCacheAfterModifying();
      return affected;
    }
    CustomSqlParameterParserUtil.assertReadOnlySql(sql);
    final Class<?> targetClass = resolveResultClass(customQuery, method);
    final boolean isCollection = isCollectionReturnType(method);
    final Object result =
        executeSelectQuery(sql, paramMap, customQuery.nativeQuery(), targetClass, isCollection);
    applyNativeMapMasking(result, CustomSqlMapMaskingUtil.resolveOwningEntityClass(method));
    log.info(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        CommonConstant.STR_EXECUTE_CUSTOM_QUERY,
        method.getName());
    return result;
  }

  /** Resolves SQL text from {@code providerMethod()}, {@link CustomSqlProvider}, or static value. */
  public String resolveSqlQuery(
      final CustomQuery customQuery, final String queryName, final Map<String, Object> paramMap) {
    final String dynamicSql = resolveDynamicProviderSql(customQuery, queryName, paramMap);
    if (Objects.nonNull(dynamicSql)) {
      return dynamicSql;
    }
    final String directSql = customQuery.value();
    if (directSql.isBlank()) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_METHOD, CommonConstant.STR_EMPTY_SQL_QUERY_DEFINITION);
    }
    return directSql;
  }

  /** Invokes {@code providerMethod()} if specified or {@link CustomSqlProvider#generateSql}. */
  public String resolveDynamicProviderSql(
      final CustomQuery customQuery, final String queryName, final Map<String, Object> paramMap) {
    return CustomSqlProviderInvokerUtil.resolveDynamicProviderSql(
        frameworkContext, customQuery, queryName, paramMap);
  }

  /** Invokes a declared {@code providerMethod} accepting {@code (Map)} or zero arguments. */
  public String invokeNamedProviderMethod(
      final Class<?> providerClass, final String methodName, final Map<String, Object> paramMap) {
    return CustomSqlProviderInvokerUtil.invokeNamedProviderMethod(
        frameworkContext, providerClass, methodName, paramMap);
  }

  /** Resolves provider bean from {@link RuntimeContext} or instantiates via default constructor. */
  public Object instantiateOrResolveProvider(final Class<?> providerClass) {
    return CustomSqlProviderInvokerUtil.instantiateOrResolveProvider(
        frameworkContext, providerClass);
  }

  /** Resolves an instance of {@link CustomSqlProvider} from runtime context or cached ctor. */
  public CustomSqlProvider resolveSqlProvider(final Class<?> providerClass) {
    return CustomSqlProviderInvokerUtil.resolveSqlProvider(frameworkContext, providerClass);
  }

  /** Extracts named parameters via {@link CustomSqlResultMappingUtil}. */
  public Map<String, Object> extractMethodParameters(final Method method, final Object[] args) {
    return CustomSqlResultMappingUtil.extractMethodParameters(method, args);
  }

  /** Executes modifying INSERT/UPDATE/DELETE query inside a transactional boundary. */
  public int executeModifyingInTransaction(
      final String methodName,
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative) {
    try {
      return TransactionRuntimeBridge.executeInTransaction(
          frameworkContext, () -> executeModifyingQuery(sql, paramMap, isNative));
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Throwable ex) {
      throw new ProxyInvocationException(methodName, ex);
    }
  }

  /** Evicts cached entity entries after a modifying {@code @CustomQuery}. */
  public void evictEntityCacheAfterModifying() {
    final Object cacheMgr = SpringCacheManagerBridge.resolveCacheManager(frameworkContext);
    if (Objects.isNull(cacheMgr)) {
      return;
    }
    final String spec =
        Boolean.TRUE
            + CommonConstant.PIPE_SEPARATOR
            + CacheConstant.CACHE_ENTITY_BY_ID
            + CommonConstant.PIPE_SEPARATOR
            + CommonConstant.EMPTY_STRING
            + CommonConstant.PIPE_SEPARATOR
            + CommonConstant.EMPTY_STRING;
    SpringCacheManagerBridge.evictViaSpringCache(cacheMgr, spec);
  }

  /** Executes modifying INSERT/UPDATE/DELETE query. */
  public int executeModifyingQuery(
      final String sql, final Map<String, Object> paramMap, final boolean isNative) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    return query.executeUpdate();
  }

  /** Executes SELECT query bounded by query-guardrail row limit with masking and 409 check. */
  public Object executeSelectQuery(
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative,
      final Class<?> targetClass,
      final boolean isCollection) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    query.setMaxResults(
        QueryGuardrailEnforcerUtil.resolveMaxUnpagedFetchLimit(this.frameworkProperties));
    if (isNative) {
      applyAliasToEntityMapResultTransformer(query);
    }
    final List<?> rawList = query.getResultList();
    final List<Object> mappedList = new ArrayList<>();
    for (final Object row : rawList) {
      final Object mapped = mapRowToTargetClass(row, targetClass);
      mappedList.add(maskIfActive(mapped));
    }
    if (isCollection) {
      return mappedList;
    }
    if (mappedList.isEmpty()) {
      return null;
    }
    if (mappedList.size() > CommonConstant.ONE) {
      throw new ConflictBusinessException(
          CustomSqlConstant.ERR_CUSTOM_QUERY_CONFLICT,
          CommonConstant.FIELD_METHOD,
          CustomSqlConstant.MSG_SINGULAR_QUERY_MULTIPLE_ROWS);
    }
    return mappedList.get(CommonConstant.ZERO);
  }

  /** Masks detached result copies when field-level security masking is active. */
  public Object maskIfActive(final Object mapped) {
    if (Objects.isNull(mapped)) {
      return null;
    }
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return mapped;
    }
    return fieldSecurityMaskingHelper.maskDetachedCopy(mapped);
  }

  /** Masks restricted {@code @FieldSecurity} keys inside raw native SQL map results. */
  public void applyNativeMapMasking(final Object result, final Class<?> entityClass) {
    if (Objects.isNull(result)) {
      return;
    }
    if (result instanceof List<?> rows) {
      for (final Object row : rows) {
        CustomSqlMapMaskingUtil.maskRestrictedMapKeys(fieldSecurityMaskingHelper, row, entityClass);
      }
      return;
    }
    CustomSqlMapMaskingUtil.maskRestrictedMapKeys(fieldSecurityMaskingHelper, result, entityClass);
  }

  /** Configures Hibernate native query alias-to-map transformer. */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public void applyAliasToEntityMapResultTransformer(final Query query) {
    try {
      final NativeQuery<?> nativeQuery = query.unwrap(NativeQuery.class);
      if (Objects.nonNull(nativeQuery)) {
        nativeQuery.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_UNABLE_TO_UNWRAP_NATIVE_QUERY_FOR_AL, ex.getMessage(), ex);
    }
  }

  /** Maps a single raw query row to {@code targetClass}. */
  public Object mapRowToTargetClass(final Object row, final Class<?> targetClass) {
    return CustomSqlResultMappingUtil.mapRowToTargetClass(objectMapper, row, targetClass);
  }

  /** Creates a JPA {@link Query} and binds named parameters present in SQL. */
  public Query createBoundQuery(
      final String sql, final Map<String, Object> paramMap, final boolean isNative) {
    final Query query = instantiateJpaQuery(sql, isNative);
    for (final Map.Entry<String, Object> entry : paramMap.entrySet()) {
      final String paramName = entry.getKey();
      if (CustomSqlParameterParserUtil.containsNamedParameter(sql, paramName)) {
        query.setParameter(paramName, entry.getValue());
      }
    }
    return query;
  }

  /** Instantiates a native or JPQL query on the {@link EntityManager}. */
  public Query instantiateJpaQuery(final String sql, final boolean isNative) {
    if (isNative) {
      return entityManager.createNativeQuery(sql);
    }
    return entityManager.createQuery(sql);
  }

  /** Resolves target result class via {@link CustomSqlResultMappingUtil}. */
  public Class<?> resolveResultClass(final CustomQuery customQuery, final Method method) {
    return CustomSqlResultMappingUtil.resolveResultClass(customQuery, method);
  }

  /** Checks collection return type via {@link CustomSqlResultMappingUtil}. */
  public boolean isCollectionReturnType(final Method method) {
    return CustomSqlResultMappingUtil.isCollectionReturnType(method);
  }
}
