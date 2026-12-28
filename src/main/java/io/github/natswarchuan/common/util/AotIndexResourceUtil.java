package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility reading and writing the build-time {@code META-INF/nwvmc-aot-index.properties}
 * class discovery manifest so GraalVM Native Image avoids unsupported {@code resource:} scanning.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class AotIndexResourceUtil {

  private AotIndexResourceUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Looks up pre-indexed class names for a base package from {@code nwvmc-aot-index.properties}.
   *
   * @param basePackage package prefix to resolve
   * @return discovered class names list (empty if manifest or entry is absent)
   */
  public static List<String> lookupIndexedClassNames(final String basePackage) {
    return lookupIndexedClassNames(basePackage, Thread.currentThread().getContextClassLoader());
  }

  /**
   * Looks up pre-indexed class names using an explicit {@link ClassLoader}.
   *
   * @param basePackage package prefix to resolve
   * @param classLoader class loader used to read the index resource
   * @return discovered class names list (empty if manifest or entry is absent)
   */
  public static List<String> lookupIndexedClassNames(
      final String basePackage, final ClassLoader classLoader) {
    final List<String> result = new ArrayList<>();
    if (Objects.isNull(basePackage)) {
      return result;
    }
    final Properties props = loadIndexProperties(classLoader);
    if (props.isEmpty()) {
      return result;
    }
    final Set<String> unique = new LinkedHashSet<>();
    for (final String key : props.stringPropertyNames()) {
      if (isMatchingPackageKey(key, basePackage)) {
        addSplitClassNames(props.getProperty(key), unique);
      }
    }
    result.addAll(unique);
    return result;
  }

  /**
   * Returns {@code true} when an indexed package key equals or nests under {@code basePackage}.
   *
   * @param key indexed package key
   * @param basePackage requested package prefix
   * @return {@code true} when matching
   */
  public static boolean isMatchingPackageKey(final String key, final String basePackage) {
    if (Objects.equals(key, basePackage)) {
      return true;
    }
    return key.startsWith(basePackage + CommonConstant.DOT_SEPARATOR);
  }

  /**
   * Splits comma-separated class names from a manifest entry into {@code target}.
   *
   * @param raw comma-separated FQCNs
   * @param target accumulator set
   */
  public static void addSplitClassNames(final String raw, final Set<String> target) {
    if (Objects.isNull(raw)) {
      return;
    }
    for (final String entry : raw.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = entry.trim();
      if (!trimmed.isEmpty()) {
        target.add(trimmed);
      }
    }
  }

  /**
   * Loads {@code META-INF/nwvmc-aot-index.properties} from the active context class loader.
   *
   * @return loaded {@link Properties} (empty when unavailable)
   */
  public static Properties loadIndexProperties() {
    return loadIndexProperties(Thread.currentThread().getContextClassLoader());
  }

  /**
   * Loads {@code META-INF/nwvmc-aot-index.properties} from an explicit {@link ClassLoader}.
   *
   * @param classLoader class loader to search
   * @return loaded {@link Properties} (empty when unavailable)
   */
  public static Properties loadIndexProperties(final ClassLoader classLoader) {
    final Properties props = new Properties();
    if (Objects.isNull(classLoader)) {
      return props;
    }
    try (final InputStream in = classLoader.getResourceAsStream(AotConstant.RESOURCE_AOT_INDEX)) {
      if (Objects.nonNull(in)) {
        props.load(in);
      }
    } catch (final IOException ex) {
      log.debug(AotConstant.LOG_AOT_INDEX_IO_ERROR, AotConstant.RESOURCE_AOT_INDEX, ex.getMessage());
    }
    return props;
  }

  /**
   * Builds deterministic UTF-8 properties text mapping each base package to comma-separated FQCNs.
   *
   * @param packageIndex package-to-classes mapping
   * @return serialized properties content
   */
  public static String formatIndexContent(final Map<String, Set<String>> packageIndex) {
    final StringBuilder builder = new StringBuilder();
    if (Objects.isNull(packageIndex)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Map<String, Set<String>> safeMap = new LinkedHashMap<>(packageIndex);
    for (final Map.Entry<String, Set<String>> entry : safeMap.entrySet()) {
      if (entry.getValue().isEmpty()) {
        continue;
      }
      builder.append(entry.getKey()).append(AotConstant.EQUALS_SEPARATOR);
      builder.append(String.join(CommonConstant.COMMA_SEPARATOR, entry.getValue()));
      builder.append(CommonConstant.NEW_LINE);
    }
    return builder.toString();
  }

  /**
   * Reflectively writes {@code META-INF/nwvmc-aot-index.properties} via Spring AOT {@code
   * GenerationContext#getGeneratedFiles()}.
   *
   * @param generationContext Spring AOT {@code GenerationContext} instance
   * @param content serialized index content
   */
  public static void writeIndexToGenerationContext(
      final Object generationContext, final String content) {
    if (Objects.isNull(generationContext)) {
      return;
    }
    if (Objects.isNull(content)) {
      return;
    }
    try {
      final Method getGeneratedFiles =
          ReflectionMetadataCacheUtil.resolveMethod(
              generationContext.getClass(), AotConstant.METHOD_GET_GENERATED_FILES);
      if (Objects.isNull(getGeneratedFiles)) {
        return;
      }
      final Object generatedFiles = getGeneratedFiles.invoke(generationContext);
      if (Objects.isNull(generatedFiles)) {
        return;
      }
      final Method addResourceFile =
          findAddResourceFileMethod(generatedFiles.getClass());
      if (Objects.isNull(addResourceFile)) {
        return;
      }
      addResourceFile.invoke(generatedFiles, AotConstant.RESOURCE_AOT_INDEX, content);
    } catch (final Exception ex) {
      log.warn(AotConstant.LOG_AOT_INDEX_IO_ERROR, AotConstant.RESOURCE_AOT_INDEX, ex.getMessage());
    }
  }

  /**
   * Locates {@code GeneratedFiles#addResourceFile(String, CharSequence)} across public types.
   *
   * @param generatedFilesClass concrete {@code GeneratedFiles} class
   * @return resolved {@link Method} or {@code null}
   */
  public static Method findAddResourceFileMethod(final Class<?> generatedFilesClass) {
    return ReflectionMetadataCacheUtil.resolveMethod(
        generatedFilesClass, AotConstant.METHOD_ADD_RESOURCE_FILE, String.class, CharSequence.class);
  }
}
