package io.github.natswarchuan.core.customsql;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.exception.custom.InvalidParameterException;
import io.github.natswarchuan.core.annotation.CustomQuery;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.query.NativeQuery;
import org.hibernate.transform.Transformers;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.common.util.AnnotationReflectionHelper;
import java.lang.annotation.Annotation;

/**
 * Enterprise Custom SQL execution engine providing MyBatis-level SQL flexibility,
 * native dynamic queries, and automatic DTO projection for Spring-NWVMC dynamic controllers.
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

    log.info(LogConstant.START_METHOD_WITH_PARAM, "executeCustomQuery", method.getName());
    final Map<String, Object> paramMap = extractMethodParameters(method, args);
    final String sql = resolveSqlQuery(customQuery, method.getName(), paramMap);

    if (customQuery.modifying()) {
      return executeModifyingQuery(sql, paramMap, customQuery.nativeQuery());
    }

    final Class<?> targetClass = resolveResultClass(customQuery, method);
    final boolean isCollection = isCollectionReturnType(method);

    final Object result = executeSelectQuery(sql, paramMap, customQuery.nativeQuery(), targetClass, isCollection);
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, "executeCustomQuery", method.getName());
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
      final CustomQuery customQuery,
      final String queryName,
      final Map<String, Object> paramMap) {
    if (!customQuery.sqlProvider().equals(Void.class)) {
      final CustomSqlProvider provider = resolveSqlProvider(customQuery.sqlProvider());
      if (Objects.nonNull(provider)) {
        return provider.generateSql(queryName, paramMap);
      }
    }
    final String directSql = customQuery.value();
    if (directSql.isBlank()) {
      throw new InvalidParameterException(CommonConstant.FIELD_METHOD, "Empty SQL query definition");
    }
    return directSql;
  }

  /**
   * Resolves an instance of {@link CustomSqlProvider} from Spring ApplicationContext.
   *
   * @param providerClass provider class
   * @return provider instance or null
   */
  public CustomSqlProvider resolveSqlProvider(final Class<?> providerClass) {
    if (CustomSqlProvider.class.isAssignableFrom(providerClass)) {
      if (Objects.nonNull(frameworkContext)) {
        try {
          final Object providerBean = frameworkContext.getBean(providerClass);
          if (providerBean instanceof CustomSqlProvider customSqlProvider) {
            return customSqlProvider;
          }
        } catch (final Exception ex) {
          log.warn("CustomSqlProvider bean not found in context, attempting reflection: {}", ex.getMessage());
        }
      }
      try {
        return (CustomSqlProvider) providerClass.getDeclaredConstructor().newInstance();
      } catch (final Exception reflectEx) {
        log.error("Unable to instantiate CustomSqlProvider: {}", reflectEx.getMessage());
      }
    }
    return null;
  }

  /**
   * Extracts method parameters into a named map using {@link PathVariable}, {@link RequestParam},
   * or parameter reflection names.
   *
   * @param method target method
   * @param args argument values
   * @return parameter name-to-value map
   */
  public Map<String, Object> extractMethodParameters(final Method method, final Object[] args) {
    final Map<String, Object> paramMap = new HashMap<>();
    if (Objects.isNull(args)) {
      return paramMap;
    }
    if (args.length == CommonConstant.ZERO) {
      return paramMap;
    }

    final Parameter[] parameters = method.getParameters();
    for (int i = 0; i < parameters.length; i++) {
      final Parameter param = parameters[i];
      final Object val = args[i];
      final String paramName = resolveParameterBindingName(param);
      paramMap.put(paramName, val);
    }
    return paramMap;
  }

  /**
   * Resolves parameter binding name from parameter annotations or reflection name.
   *
   * @param param method parameter
   * @return resolved parameter name
   */
  public String resolveParameterBindingName(final Parameter param) {
    for (final Annotation ann : param.getAnnotations()) {
      final String sName = ann.annotationType().getSimpleName();
      if (isParameterBindingAnnotation(sName)) {
        final String explicitName = AnnotationReflectionHelper.getStringAttribute(ann, "value", "");
        if (!explicitName.isEmpty()) {
          return explicitName;
        }
        final String nameAttr = AnnotationReflectionHelper.getStringAttribute(ann, "name", "");
        if (!nameAttr.isEmpty()) {
          return nameAttr;
        }
      }
    }
    return param.getName();
  }

  /**
   * Checks whether an annotation simple name represents a parameter binding annotation.
   *
   * @param simpleName annotation simple name
   * @return true if parameter binding annotation
   */
  public boolean isParameterBindingAnnotation(final String simpleName) {
    if (simpleName.contains("PathVariable")) {
      return true;
    }
    if (simpleName.contains("RequestParam")) {
      return true;
    }
    if (simpleName.contains("AutoVariable")) {
      return true;
    }
    return simpleName.contains("AutoParam");
  }

  /**
   * Resolves annotation attribute name prioritizing explicit value.
   *
   * @param value annotation value
   * @param name annotation name
   * @param fallback parameter name fallback
   * @return resolved string name
   */
  public String resolveAnnotationName(final String value, final String name, final String fallback) {
    if (!value.isEmpty()) {
      return value;
    }
    if (!name.isEmpty()) {
      return name;
    }
    return fallback;
  }

  /**
   * Executes a modifying SQL statement (INSERT, UPDATE, DELETE).
   *
   * @param sql SQL string
   * @param paramMap parameter map
   * @param isNative whether native SQL
   * @return rows affected count
   */
  public int executeModifyingQuery(
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative) {
    final Query query = createBoundQuery(sql, paramMap, isNative);
    return query.executeUpdate();
  }

  /**
   * Executes a SELECT query and maps raw tuples/maps to the requested DTO class.
   *
   * @param sql query text
   * @param paramMap parameter map
   * @param isNative whether native SQL
   * @param targetClass target DTO/Entity class
   * @param isCollection whether collection return type
   * @return mapped result
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeSelectQuery(
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative,
      final Class<?> targetClass,
      final boolean isCollection) {
    final Query query = createBoundQuery(sql, paramMap, isNative);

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

  /**
   * Configures Hibernate native query to return Map<String, Object> with lowercase column keys.
   *
   * @param query JPA query
   */
  @SuppressWarnings("deprecation")
  public void applyAliasToEntityMapResultTransformer(final Query query) {
    try {
      final NativeQuery<?> nativeQuery = query.unwrap(NativeQuery.class);
      if (Objects.nonNull(nativeQuery)) {
        nativeQuery.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
      }
    } catch (final Exception ex) {
      log.debug("Unable to unwrap native query for ALIAS_TO_ENTITY_MAP: {}", ex.getMessage());
    }
  }

  /**
   * Maps a single query row (Map, Object[], scalar) to the requested strongly-typed target class.
   *
   * @param row raw row data
   * @param targetClass target class
   * @return mapped target instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object mapRowToTargetClass(final Object row, final Class<?> targetClass) {
    if (Objects.isNull(row)) {
      return null;
    }
    if (targetClass.isInstance(row)) {
      return row;
    }
    if (targetClass.equals(Object.class)) {
      return row;
    }
    if (targetClass.equals(Map.class)) {
      return row;
    }

    if (row instanceof Map<?, ?> rawMap) {
      final Map<String, Object> normalizedMap = normalizeMapKeys((Map<String, Object>) rawMap);
      return objectMapper.convertValue(normalizedMap, targetClass);
    }

    return objectMapper.convertValue(row, targetClass);
  }

  /**
   * Normalizes map keys from SQL column snake_case or uppercase to camelCase for DTO mapping.
   *
   * @param rawMap raw database column map
   * @return camelCase normalized parameter map
   */
  public Map<String, Object> normalizeMapKeys(final Map<String, Object> rawMap) {
    final Map<String, Object> normalized = new HashMap<>();
    for (final Map.Entry<String, Object> entry : rawMap.entrySet()) {
      final String camelKey = toCamelCase(entry.getKey());
      normalized.put(camelKey, entry.getValue());
      normalized.put(entry.getKey().toLowerCase(), entry.getValue());
    }
    return normalized;
  }

  /**
   * Converts a database column identifier (e.g. STORE_NAME, store_name) to camelCase.
   *
   * @param text snake_case or raw column identifier
   * @return camelCase string
   */
  public String toCamelCase(final String text) {
    if (Objects.isNull(text)) {
      return "";
    }
    if (text.isEmpty()) {
      return "";
    }
    final StringBuilder sb = new StringBuilder();
    boolean nextUpper = false;
    final String lower = text.toLowerCase();
    for (int i = 0; i < lower.length(); i++) {
      final char c = lower.charAt(i);
      if (isWordSeparatorChar(c)) {
        nextUpper = true;
      } else {
        appendCamelChar(sb, c, nextUpper);
        nextUpper = false;
      }
    }
    return sb.toString();
  }

  /**
   * Checks whether a character is an underscore or hyphen separator.
   *
   * @param c character to check
   * @return true if separator
   */
  public boolean isWordSeparatorChar(final char c) {
    if (c == '_') {
      return true;
    }
    return c == '-';
  }

  /**
   * Appends a character to the camelCase builder, uppercasing if preceded by a separator.
   *
   * @param sb target StringBuilder
   * @param c character to append
   * @param uppercase whether to uppercase
   */
  public void appendCamelChar(
      final StringBuilder sb, final char c, final boolean uppercase) {
    if (uppercase) {
      sb.append(Character.toUpperCase(c));
      return;
    }
    sb.append(c);
  }

  /**
   * Creates a JPA Query and binds named parameters dynamically.
   *
   * @param sql SQL string
   * @param paramMap parameter map
   * @param isNative whether native SQL
   * @return configured JPA Query
   */
  public Query createBoundQuery(
      final String sql,
      final Map<String, Object> paramMap,
      final boolean isNative) {
    final Query query = instantiateJpaQuery(sql, isNative);

    for (final Map.Entry<String, Object> entry : paramMap.entrySet()) {
      final String paramName = entry.getKey();
      if (sql.contains(":" + paramName)) {
        query.setParameter(paramName, entry.getValue());
      }
    }
    return query;
  }

  /**
   * Instantiates a native or JPQL query on the EntityManager.
   *
   * @param sql SQL or JPQL query string
   * @param isNative true for native SQL, false for JPQL
   * @return Query instance
   */
  public Query instantiateJpaQuery(final String sql, final boolean isNative) {
    if (isNative) {
      return entityManager.createNativeQuery(sql);
    }
    return entityManager.createQuery(sql);
  }

  /**
   * Resolves target DTO class from {@link CustomQuery#resultClass()} or generic method return type.
   *
   * @param customQuery annotation
   * @param method method descriptor
   * @return target result class
   */
  public Class<?> resolveResultClass(final CustomQuery customQuery, final Method method) {
    if (!customQuery.resultClass().equals(Void.class)) {
      return customQuery.resultClass();
    }

    final Type returnType = method.getGenericReturnType();
    if (returnType instanceof ParameterizedType pType) {
      final Type[] args = pType.getActualTypeArguments();
      if (args.length > 0) {
        Type inner = args[0];
        if (inner instanceof ParameterizedType innerPType) {
          final Type[] innerArgs = innerPType.getActualTypeArguments();
          if (innerArgs.length > 0) {
            inner = innerArgs[0];
          }
        }
        if (inner instanceof Class<?> clazz) {
          return clazz;
        }
      }
    }
    return method.getReturnType();
  }

  /**
   * Checks whether the method return type is a collection.
   *
   * @param method method descriptor
   * @return {@code true} if returning a collection/list
   */
  public boolean isCollectionReturnType(final Method method) {
    final Type returnType = method.getGenericReturnType();
    if (Collection.class.isAssignableFrom(method.getReturnType())) {
      return true;
    }
    if (!(returnType instanceof ParameterizedType pType)) {
      return false;
    }
    final Type rawType = pType.getRawType();
    if (rawType instanceof Class<?> rawClass) {
      if (Collection.class.isAssignableFrom(rawClass)) {
        return true;
      }
    }
    final Type[] args = pType.getActualTypeArguments();
    if (args.length <= 0) {
      return false;
    }
    if (!(args[0] instanceof ParameterizedType innerPType)) {
      return false;
    }
    final Type innerRaw = innerPType.getRawType();
    if (innerRaw instanceof Class<?> innerRawClass) {
      return Collection.class.isAssignableFrom(innerRawClass);
    }
    return false;
  }
}

