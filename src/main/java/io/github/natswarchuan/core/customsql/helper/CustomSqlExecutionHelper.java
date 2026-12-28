package io.github.natswarchuan.core.customsql.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.CustomSqlResultMappingUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
import io.github.natswarchuan.core.customsql.dto.CustomSqlExecutionContextDto;
import io.github.natswarchuan.core.customsql.provider.CustomSqlProvider;
import io.github.natswarchuan.core.customsql.util.CustomSqlMapMaskingUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlParameterParserUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlProviderInvokerUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlSecurityAndCacheUtil;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Custom SQL execution engine using JPA {@link Tuple} projections (zero deprecated
 * Hibernate {@code Transformers}), single-pass read-only SQL checks, {@code @MultiTenant}
 * modifying guards, canonical field masking, singular 409 conflict checks, and scoped cache
 * eviction.
 *
 * @author NatswarChuan
 * @version 0.1.5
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
  public CustomSqlExecutionHelper(final EntityManager entityManager, final ObjectMapper objectMapper, final RuntimeContext frameworkContext) {
    this(entityManager, objectMapper, frameworkContext, null, null);
  }
  /** Primary DI constructor enforcing query guardrails and caller field masking. */
  public CustomSqlExecutionHelper(
      final EntityManager entityManager, final ObjectMapper objectMapper,
      final RuntimeContext frameworkContext, final ControllerToApiProperties frameworkProperties,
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
    log.info(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_EXECUTE_CUSTOM_QUERY, method.getName());
    final Map<String, Object> paramMap = extractMethodParameters(method, args);
    final String sql = resolveSqlQuery(customQuery, method.getName(), paramMap);
    final Class<?> owningEntity = CustomSqlMapMaskingUtil.resolveOwningEntityClass(method);
    if (customQuery.modifying()) {
      assertModifyingTenantGuard(owningEntity, sql, paramMap);
      final int affected = executeModifyingInTransaction(
          CustomSqlExecutionContextDto.builder().methodName(method.getName()).sql(sql).paramMap(paramMap).nativeQuery(customQuery.nativeQuery()).build());
      evictEntityCacheAfterModifying(owningEntity);
      return affected;
    }
    CustomSqlParameterParserUtil.assertReadOnlySql(sql);
    final Class<?> targetClass = resolveResultClass(customQuery, method);
    final Object result = executeSelectQuery(
        CustomSqlExecutionContextDto.builder().sql(sql).paramMap(paramMap).nativeQuery(customQuery.nativeQuery()).targetClass(targetClass).collectionResult(isCollectionReturnType(method)).build());
    applyNativeMapMasking(result, owningEntity);
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, CommonConstant.STR_EXECUTE_CUSTOM_QUERY, method.getName());
    return result;
  }

  /** Guards modifying {@code @CustomQuery} on {@code @MultiTenant} entities. */
  public void assertModifyingTenantGuard(
      final Class<?> owningEntity, final String sql, final Map<String, Object> paramMap) {
    CustomSqlSecurityAndCacheUtil.assertModifyingTenantGuard(owningEntity, sql, paramMap);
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
        CustomSqlExecutionContextDto.builder().context(frameworkContext).customQuery(customQuery).methodName(queryName).paramMap(paramMap).build());
  }

  /** Invokes a declared {@code providerMethod} accepting {@code (Map)} or zero arguments. */
  public String invokeNamedProviderMethod(
      final Class<?> providerClass, final String methodName, final Map<String, Object> paramMap) {
    return CustomSqlProviderInvokerUtil.invokeNamedProviderMethod(
        CustomSqlExecutionContextDto.builder().context(frameworkContext).providerClass(providerClass).methodName(methodName).paramMap(paramMap).build());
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
  public int executeModifyingInTransaction(final CustomSqlExecutionContextDto ctx) {
    try {
      return TransactionRuntimeBridge.executeInTransaction(
          frameworkContext, () -> executeModifyingQuery(ctx.getSql(), ctx.getParamMap(), ctx.isNativeQuery()));
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Throwable ex) {
      throw new ProxyInvocationException(ctx.getMethodName(), ex);
    }
  }

  /** Backward-compatible overload evicting full entity cache when owner entity is unknown. */
  public void evictEntityCacheAfterModifying() {
    evictEntityCacheAfterModifying(null);
  }

  /** Scopes cache eviction to owning entity + active tenant when resolvable, else {@code allEntries}. */
  public void evictEntityCacheAfterModifying(final Class<?> owningEntity) {
    CustomSqlSecurityAndCacheUtil.evictEntityCacheAfterModifying(frameworkContext, owningEntity);
  }

  /** Executes modifying INSERT/UPDATE/DELETE query. */
  public int executeModifyingQuery(
      final String sql, final Map<String, Object> paramMap, final boolean isNative) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    return query.executeUpdate();
  }

  /** Executes SELECT query bounded by query-guardrail row limit with masking and 409 check. */
  public Object executeSelectQuery(final CustomSqlExecutionContextDto ctx) {
    final Query query = createBoundSelectQuery(ctx);
    query.setMaxResults(
        QueryGuardrailEnforcerUtil.resolveMaxUnpagedFetchLimit(this.frameworkProperties));
    final List<?> rawList = query.getResultList();
    final List<Object> mappedList = new ArrayList<>();
    for (final Object row : rawList) {
      mappedList.add(maskIfActive(mapRowToTargetClass(row, ctx.getTargetClass())));
    }
    if (ctx.isCollectionResult()) {
      return mappedList;
    }
    if (mappedList.isEmpty()) {
      return null;
    }
    if (mappedList.size() > CommonConstant.ONE) {
      throw new ConflictBusinessException(CustomSqlConstant.ERR_CUSTOM_QUERY_CONFLICT, CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_SINGULAR_QUERY_MULTIPLE_ROWS);
    }
    return mappedList.get(CommonConstant.ZERO);
  }
  /** Creates a native {@link Tuple} / entity query or JPQL query and binds named parameters. */
  public Query createBoundSelectQuery(final CustomSqlExecutionContextDto ctx) {
    final Query query = instantiateSelectJpaQuery(ctx.getSql(), ctx.isNativeQuery(), ctx.getTargetClass());
    bindNamedParameters(query, ctx.getSql(), ctx.getParamMap());
    return query;
  }

  /** Instantiates a JPA SELECT query using {@link Tuple} for non-entity native projections. */
  public Query instantiateSelectJpaQuery(
      final String sql, final boolean isNative, final Class<?> targetClass) {
    if (!isNative) {
      return entityManager.createQuery(sql);
    }
    if (isJpaEntityClass(targetClass)) {
      return entityManager.createNativeQuery(sql, targetClass);
    }
    return entityManager.createNativeQuery(sql, Tuple.class);
  }

  /** Returns {@code true} when {@code targetClass} is annotated with JPA {@link Entity}. */
  public boolean isJpaEntityClass(final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return false;
    }
    return targetClass.isAnnotationPresent(Entity.class);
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

  /** Maps a single raw query row to {@code targetClass}. */
  public Object mapRowToTargetClass(final Object row, final Class<?> targetClass) {
    return CustomSqlResultMappingUtil.mapRowToTargetClass(objectMapper, row, targetClass);
  }

  /** Creates a JPA {@link Query} and binds named parameters present in SQL. */
  public Query createBoundQuery(
      final String sql, final Map<String, Object> paramMap, final boolean isNative) {
    final Query query = instantiateJpaQuery(sql, isNative);
    bindNamedParameters(query, sql, paramMap);
    return query;
  }

  /** Binds all named parameters present in sanitized SQL onto {@code query}. */
  public void bindNamedParameters(
      final Query query, final String sql, final Map<String, Object> paramMap) {
    for (final Map.Entry<String, Object> entry : paramMap.entrySet()) {
      final String paramName = entry.getKey();
      if (CustomSqlParameterParserUtil.containsNamedParameter(sql, paramName)) {
        query.setParameter(paramName, entry.getValue());
      }
    }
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
