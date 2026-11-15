package io.github.natswarchuan.common.constant;

import com.fasterxml.jackson.databind.ObjectMapper;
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

  /** Cache mapping CamelCase strings to kebab-case strings. */
  public static final Map<String, String> KEBAB_CASE_CACHE = new ConcurrentHashMap<>(256);

  /** Cache mapping controller/entity names to synthesized REST endpoint base paths. */
  public static final Map<String, String> REST_ENDPOINT_PATH_CACHE = new ConcurrentHashMap<>(256);

  /** Key delimiter for composite method and constructor cache keys. */
  public static final String CACHE_KEY_DELIMITER = "#";

  /** Parameter separator for composite method signature keys. */
  public static final String PARAM_KEY_SEPARATOR = ",";

  /** Set tracking identity hash codes of initialized host ApplicationContexts. */
  public static final Set<Integer> INITIALIZED_CONTEXTS = ConcurrentHashMap.newKeySet();

  /** Cache mapping base package names to discovered classpath class name lists. */
  public static final Map<String, List<String>> PACKAGE_CLASS_NAMES_CACHE =
      new ConcurrentHashMap<>(64);

  /** Thread-local storage for active request timezone. */
  public static final ThreadLocal<ZoneId> CURRENT_ZONE_CONTEXT = new ThreadLocal<>();

  /** Thread-local storage for active datasource routing key. */
  public static final ThreadLocal<String> DATASOURCE_CONTEXT = new ThreadLocal<>();

  /** Thread-local storage for active tenant identifier. */
  public static final ThreadLocal<String> CURRENT_TENANT_CONTEXT = new ThreadLocal<>();

  /** Lazily populated singleton fallback ObjectMapper configured with ISO-8601 UTC codecs. */
  public static final AtomicReference<ObjectMapper> FALLBACK_OBJECT_MAPPER =
      new AtomicReference<>();

  private ReflectionCacheConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
