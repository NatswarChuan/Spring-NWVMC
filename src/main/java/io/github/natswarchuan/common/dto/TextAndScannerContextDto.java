package io.github.natswarchuan.common.dto;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying classpath scanning, CSV quote parsing, role-text extraction, and
 * Levenshtein row computation parameters.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class TextAndScannerContextDto {

  /** Filesystem path to an outer executable fat JAR. */
  private final String outerPath;

  /** Opened outer {@link JarFile} archive. */
  private final JarFile outerJar;

  /** Inner nested JAR entry path. */
  private final String innerEntrySpec;

  /** Slash-separated base package path. */
  private final String packagePath;

  /** Destination list collecting discovered class names. */
  private final List<String> classNames;

  /** Candidate fully qualified class name. */
  private final String className;

  /** Active class loader used for no-init loading. */
  private final ClassLoader classLoader;

  /** Target marker annotation class. */
  private final Class<? extends Annotation> annotationClass;

  /** Destination list collecting matching loaded classes. */
  private final List<Class<?>> matchingClasses;

  /** Raw CSV line or policy sentence text. */
  private final String text;

  /** Current character or row index. */
  private final int index;

  /** String accumulator for CSV parsing. */
  private final StringBuilder cellBuilder;

  /** Active quote state flag. */
  private final boolean inQuotes;

  /** Primary security keyword. */
  private final String keyword;

  /** Fallback security keyword. */
  private final String altKeyword;

  /** Destination role set. */
  private final Set<String> roles;

  /** Current character for Levenshtein row evaluation. */
  private final char leftChar;

  /** Previous DP row array. */
  private final int[] prevRow;
}
