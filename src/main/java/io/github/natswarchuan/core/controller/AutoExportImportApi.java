package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPost;
import java.util.Map;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * Composable bulk data egestion and ingestion capability supporting true O(1) HTTP streaming CSV
 * and JSON Lines (NDJSON) exports.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-20
 */
public interface AutoExportImportApi<E> {

  /**
   * Streams matching records as RFC-4180 CSV format directly onto the HTTP output stream.
   *
   * @param queryParams filter criteria
   * @return streaming CSV response body
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_CSV,
      produces = ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8)
  StreamingResponseBody exportCsv(@AutoParam Map<String, String> queryParams);

  /**
   * Streams matching records as JSON Lines (NDJSON) directly onto the HTTP output stream.
   *
   * @param queryParams filter criteria
   * @return streaming NDJSON response body
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_JSONL,
      produces = ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE)
  StreamingResponseBody exportJsonl(@AutoParam Map<String, String> queryParams);

  /**
   * Imports multiple records from standard RFC-4180 CSV content.
   *
   * @param csvContent raw CSV string
   * @return batch execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_IMPORT_CSV,
      consumes = {
        ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8,
        StandardMediaTypeConstant.TEXT_PLAIN_VALUE,
        StandardMediaTypeConstant.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<BatchExecutionResultDto> importCsv(@AutoBody String csvContent);

  /**
   * Imports multiple records from streaming JSON Lines (NDJSON).
   *
   * @param jsonlContent raw JSONL string
   * @return batch execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_IMPORT_JSONL,
      consumes = {
        ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE,
        ApiEndpointConstant.MEDIA_TYPE_APPLICATION_JSONL_VALUE,
        StandardMediaTypeConstant.TEXT_PLAIN_VALUE,
        StandardMediaTypeConstant.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<BatchExecutionResultDto> importJsonl(@AutoBody String jsonlContent);
}
