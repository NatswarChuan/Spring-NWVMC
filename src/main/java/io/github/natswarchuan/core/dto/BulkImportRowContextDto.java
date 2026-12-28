package io.github.natswarchuan.core.dto;

import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import java.lang.reflect.Field;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying CSV/JSONL bulk ingestion payloads, field guards, and error buffers.
 *
 * @param <E> target entity type
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class BulkImportRowContextDto<E> {

  /** Target entity class. */
  private final Class<E> entityClass;

  /** Raw CSV or JSONL payload text. */
  private final String content;

  /** Persistence batch chunk size. */
  private final int chunkSize;

  /** Bundled runtime proxy invocation dependencies. */
  private final ProxyInvocationDependenciesHelper deps;

  /** Raw lines list for JSONL iteration. */
  private final List<String> rawLines;

  /** Current CSV/JSONL data line text. */
  private final String dataLine;

  /** Resolved target fields matched to CSV headers. */
  private final List<Field> targetFields;

  /** Parsed row tokens for CSV column population. */
  private final List<String> tokens;

  /** Target entity instance being populated. */
  private final E instance;

  /** Current 1-based row number or 0-based column index. */
  private final int index;

  /** Destination list accumulating valid parsed entity instances. */
  private final List<E> validEntities;

  /** Destination list accumulating parse/validation row errors. */
  private final List<BatchRowErrorDto> parseErrors;

  /** Property or column name under security check. */
  private final String fieldName;

  /** Reflected field descriptor under security check. */
  private final Field field;

  /** Declared multi-tenant discriminator field name. */
  private final String tenantFieldName;

  /** Declared owner field name. */
  private final String ownerField;
}
