package io.github.natswarchuan.common.constant;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import java.beans.PropertyDescriptor;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lock-free concurrent L1 caches for Pure Java reflection and JavaBean metadata.
 *
 * <p>Eliminates repeated {@code Class.forName}, {@code getMethod}, {@code getDeclaredFields},
 * {@code getConstructor}, and {@code Introspector.getBeanInfo} lookups on hot HTTP execution paths.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public final class ReflectionCacheConstant {

  /** Cache mapping fully qualified class names to resolved Class objects. */
  public static final Map<String, Class<?>> CLASS_CACHE = new ConcurrentHashMap<>(256);

  /** Cache mapping composite method keys to resolved Method objects. */
  public static final Map<String, Method> METHOD_CACHE = new ConcurrentHashMap<>(1024);

  /** Cache mapping composite constructor keys to resolved Constructor objects. */
  public static final Map<String, Constructor<?>> CONSTRUCTOR_CACHE = new ConcurrentHashMap<>(256);

  /** Cache mapping Class objects to their complete hierarchy of declared fields. */
  public static final Map<Class<?>, List<Field>> DECLARED_FIELDS_CACHE =
      new ConcurrentHashMap<>(256);

  /** Cache mapping Class objects to field-name lookup maps across the hierarchy. */
  public static final Map<Class<?>, Map<String, Field>> FIELD_BY_NAME_CACHE =
      new ConcurrentHashMap<>(256);

  /** Cache mapping Class objects to property descriptor maps. */
  public static final Map<Class<?>, Map<String, PropertyDescriptor>> PROPERTY_DESCRIPTOR_CACHE =
      new ConcurrentHashMap<>(256);

  /** Cache mapping Class#Annotation composite keys to pre-filtered annotated Field lists. */
  public static final Map<String, List<Field>> ANNOTATED_FIELDS_CACHE =
      new ConcurrentHashMap<>(512);

  /** Cache mapping Class objects to pre-filtered unique business key Field lists. */
  public static final Map<Class<?>, List<Field>> UNIQUE_FIELDS_CACHE =
      new ConcurrentHashMap<>(256);

  /** Cache mapping Class#propertyName keys to unreflected getter MethodHandles. */
  public static final Map<String, MethodHandle> READ_METHOD_HANDLE_CACHE =
      new ConcurrentHashMap<>(1024);

  /** Cache mapping Class#propertyName keys to unreflected setter MethodHandles. */
  public static final Map<String, MethodHandle> WRITE_METHOD_HANDLE_CACHE =
      new ConcurrentHashMap<>(1024);

  /** Cache mapping Class#method(paramTypes) keys to unreflected MethodHandles. */
  public static final Map<String, MethodHandle> METHOD_HANDLE_CACHE =
      new ConcurrentHashMap<>(1024);

  /** Cache mapping Class(paramTypes) keys to unreflected constructor MethodHandles. */
  public static final Map<String, MethodHandle> CONSTRUCTOR_HANDLE_CACHE =
      new ConcurrentHashMap<>(512);

  /** Cache mapping Class#fieldName keys to unreflected field getter MethodHandles. */
  public static final Map<String, MethodHandle> FIELD_GETTER_HANDLE_CACHE =
      new ConcurrentHashMap<>(1024);

  /** Cache mapping Class#fieldName keys to unreflected field setter MethodHandles. */
  public static final Map<String, MethodHandle> FIELD_SETTER_HANDLE_CACHE =
      new ConcurrentHashMap<>(1024);

  /** Cache mapping CamelCase strings to kebab-case strings. */
  public static final Map<String, String> KEBAB_CASE_CACHE = new ConcurrentHashMap<>(256);

  /** Cache mapping controller/entity names to synthesized REST endpoint base paths. */
  public static final Map<String, String> REST_ENDPOINT_PATH_CACHE = new ConcurrentHashMap<>(256);

  /** Key delimiter for composite method and constructor cache keys. */
  public static final String CACHE_KEY_DELIMITER = "#";

  /** Parameter separator for composite method signature keys. */
  public static final String PARAM_KEY_SEPARATOR = ",";

  /** Weak-identity set tracking initialized host ApplicationContext instances without retention. */
  public static final Set<Object> INITIALIZED_CONTEXT_INSTANCES =
      java.util.Collections.synchronizedSet(
          java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

  /** Weak-identity set tracking bootstrapped BeanDefinitionRegistry instances without retention. */
  public static final Set<Object> BOOTSTRAPPED_REGISTRIES =
      java.util.Collections.synchronizedSet(
          java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

  /** Set tracking identity hash codes of initialized host ApplicationContexts. */
  public static final Set<Integer> INITIALIZED_CONTEXTS = ConcurrentHashMap.newKeySet();

  /**
   * Cache mapping base package names to discovered classpath class name lists.
   *
   * @deprecated Use {@link #CLASSLOADER_PACKAGE_CLASS_NAMES_CACHE} for multi-ClassLoader isolation.
   */
  @Deprecated(since = "0.1.6", forRemoval = true)
  public static final Map<String, List<String>> PACKAGE_CLASS_NAMES_CACHE =
      new ConcurrentHashMap<>(64);

  /** Weak ClassLoader-scoped cache mapping base package names to discovered class name lists. */
  public static final Map<ClassLoader, Map<String, List<String>>>
      CLASSLOADER_PACKAGE_CLASS_NAMES_CACHE =
          java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

  /** Thread-local storage for active request timezone. */
  public static final ThreadLocal<ZoneId> CURRENT_ZONE_CONTEXT = new ThreadLocal<>();

  /** Thread-local storage for active datasource routing key. */
  public static final ThreadLocal<String> DATASOURCE_CONTEXT = new ThreadLocal<>();

  /** Thread-local storage for active tenant identifier. */
  public static final ThreadLocal<String> CURRENT_TENANT_CONTEXT = new ThreadLocal<>();

  /** Thread-local storage for active proxy controller interface inside HTTP dispatch. */
  public static final ThreadLocal<Class<?>> ACTIVE_CONTROLLER_INTERFACE = new ThreadLocal<>();

  /** Thread-local storage for active invoked controller method inside HTTP dispatch. */
  public static final ThreadLocal<java.lang.reflect.Method> ACTIVE_INVOKED_METHOD =
      new ThreadLocal<>();

  /** Thread-local storage for active proxy invocation arguments during dispatch. */
  public static final ThreadLocal<Object[]> ACTIVE_INVOCATION_ARGS = new ThreadLocal<>();

  /** Empty object array shared across unbound proxy invocations. */
  public static final Object[] EMPTY_OBJECT_ARRAY = new Object[CommonConstant.ZERO];

  /** Lazily populated singleton fallback ObjectMapper configured with ISO-8601 UTC codecs. */
  public static final AtomicReference<ObjectMapper> FALLBACK_OBJECT_MAPPER =
      new AtomicReference<>();

  /** Lazily populated singleton fallback Jakarta Bean Validator instance. */
  public static final AtomicReference<Validator> FALLBACK_VALIDATOR =
      new AtomicReference<>();

  /** Global toggle controlling fail-fast errors when SpEL keys lack javac {@code -parameters}. */
  public static final java.util.concurrent.atomic.AtomicBoolean SPEL_FAIL_FAST_MISSING_PARAMETERS =
      new java.util.concurrent.atomic.AtomicBoolean(false);

  private ReflectionCacheConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
