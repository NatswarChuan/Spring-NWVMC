package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPost;
import jakarta.validation.Valid;

/**
 * Composable AI integration capability exposing structured LLM context metadata and natural
 * language query execution endpoints for an entity.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoAiApi<E> {

  /**
   * Generates AI context prompt describing entity structure.
   *
   * @return AI system context string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_AI_CONTEXT,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<String> getAiContext();

  /**
   * Executes AI natural language query against entity data.
   *
   * @param requestDto query request DTO
   * @return query execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_AI_QUERY,
      consumes = StandardMediaTypeConstant.APPLICATION_JSON_VALUE,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<AiQueryExecutionResultDto> queryAi(@Valid @AutoBody AiQueryRequestDto requestDto);
}
