package io.github.natswarchuan.core.customsql.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.CustomSqlResultMappingUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.core.customsql.provider.CustomSqlProvider;
import io.github.natswarchuan.core.customsql.util.CustomSqlParameterParserUtil;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.query.NativeQuery;
import org.hibernate.transform.Transformers;

/**
 * Enterprise Custom SQL execution engine orchestrating query creation, parameter binding,
 * native/JPQL execution, and result projection via {@link CustomSqlResultMappingUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class CustomSqlExecutionHelper {

  private final EntityManager entityManager;
  private final ObjectMapper objectMapper;
  private final RuntimeContext frameworkContext;

  /**
   * Executes a custom query method annotated with {@link CustomQuery}.
   *
   * @param method controller interface method
   * @param args runtime invocation arguments
   * @return execution result mapped to method return type or DTO
   */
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
      return executeModifyingInTransaction(
          method.getName(), sql, paramMap, customQuery.nativeQuery());
    }
    final Class<?> targetClass = resolveResultClass(customQuery, method);
    final boolean isCollection = isCollectionReturnType(method);
    final Object result =
        executeSelectQuery(sql, paramMap, customQuery.nativeQuery(), targetClass, isCollection);
    log.info(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        CommonConstant.STR_EXECUTE_CUSTOM_QUERY,
        method.getName());
    return result;
  }

  /**
   * Resolves SQL text from static value or dynamic {@link CustomSqlProvider}.
   *
   * @param customQuery annotation metadata
   * @param queryName method name
   * @param paramMap parameter map
   * @return resolved SQL string
   */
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

  /** Invokes {@link CustomSqlProvider} when configured on {@link CustomQuery}. */
  public String resolveDynamicProviderSql(
      final CustomQuery customQuery, final String queryName, final Map<String, Object> paramMap) {
    if (customQuery.sqlProvider().equals(Void.class)) {
      return null;
    }
    final CustomSqlProvider provider = resolveSqlProvider(customQuery.sqlProvider());
    if (Objects.isNull(provider)) {
      return null;
    }
    return provider.generateSql(queryName, paramMap);
  }

  /**
   * Resolves an instance of {@link CustomSqlProvider} from runtime context or cached constructor.
   *
   * @param providerClass provider class
   * @return provider instance or {@code null}
   */
  public CustomSqlProvider resolveSqlProvider(final Class<?> providerClass) {
    if (!CustomSqlProvider.class.isAssignableFrom(providerClass)) {
      return null;
    }
    final CustomSqlProvider contextBean = resolveSqlProviderFromContext(providerClass);
    if (Objects.nonNull(contextBean)) {
      return contextBean;
    }
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(providerClass);
      if (Objects.isNull(ctor)) {
        return null;
      }
      return (CustomSqlProvider) ctor.newInstance();
    } catch (final Exception reflectEx) {
      log.error(
          CommonConstant.STR_UNABLE_TO_INSTANTIATE_CUSTOM_SQL_PRO,
          reflectEx.getMessage(),
          reflectEx);
      return null;
    }
  }

  /** Looks up {@link CustomSqlProvider} bean from {@link RuntimeContext} when present. */
  public CustomSqlProvider resolveSqlProviderFromContext(final Class<?> providerClass) {
    if (Objects.isNull(frameworkContext)) {
      return null;
    }
    try {
      final Object providerBean = frameworkContext.getBean(providerClass);
      if (providerBean instanceof CustomSqlProvider customSqlProvider) {
        return customSqlProvider;
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_CUSTOM_SQL_PROVIDER_BEAN_NOT_FOUND_I, ex.getMessage(), ex);
    }
    return null;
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

  /** Executes modifying INSERT/UPDATE/DELETE query. */
  public int executeModifyingQuery(
      final String sql, final Map<String, Object> paramMap, final boolean isNative) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    return query.executeUpdate();
  }

  /** Executes SELECT query bounded by query-guardrail row limit and maps results to target class. */
  public Object executeSelectQuery(
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative,
      final Class<?> targetClass,
      final boolean isCollection) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    query.setMaxResults(QueryGuardrailEnforcerUtil.resolveMaxUnpagedFetchLimit(null));
    if (isNative) {
      applyAliasToEntityMapResultTransformer(query);
    }
    final List<?> rawList = query.getResultList();
    final List<Object> mappedList = new ArrayList<>();
    for (final Object row : rawList) {
      mappedList.add(mapRowToTargetClass(row, targetClass));
    }
    if (isCollection) {
      return mappedList;
    }
    if (mappedList.isEmpty()) {
      return null;
    }
    return mappedList.get(CommonConstant.ZERO);
  }

  /** Configures Hibernate native query alias-to-map transformer. */
  @SuppressWarnings("deprecation")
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
