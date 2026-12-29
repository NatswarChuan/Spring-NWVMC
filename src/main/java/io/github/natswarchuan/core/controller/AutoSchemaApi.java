package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import java.util.Map;

/**
 * Composable schema introspection capability exporting entity metadata, TypeScript interfaces,
 * Draft-07 JSON Schema, Zod schemas, and typed Fetch API clients.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoSchemaApi<E> {

  /**
   * Retrieves schema metadata descriptor.
   *
   * @return entity metadata DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_METADATA,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<EntityMetadataDto> getMetadata();

  /**
   * Generates TypeScript interface definitions.
   *
   * @return TypeScript type definition string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_TYPESCRIPT_SCHEMA,
      produces = StandardMediaTypeConstant.TEXT_PLAIN_VALUE)
  String generateTypeScript();

  /**
   * Generates JSON Schema draft-07.
   *
   * @return JSON Schema map
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_JSON_SCHEMA,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<Map<String, Object>> getJsonSchema();

  /**
   * Generates TypeScript Zod validation schema from entity fields and Jakarta Validation rules.
   *
   * @return Zod validation module code string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_SCHEMA_ZOD,
      produces = StandardMediaTypeConstant.TEXT_PLAIN_VALUE)
  String generateZodSchema();

  /**
   * Generates a typed, zero-dependency TypeScript Fetch REST API client targeting entity endpoints.
   *
   * @return TypeScript Fetch client module source code
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_SCHEMA_CLIENT,
      produces = StandardMediaTypeConstant.TEXT_PLAIN_VALUE)
  String generateTypedApiClient();

  /**
   * Generates typed {@code @tanstack/react-query} v5 hooks targeting entity endpoints.
   *
   * @return TanStack React Query hooks TypeScript module source code
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_SCHEMA_TANSTACK,
      produces = StandardMediaTypeConstant.TEXT_PLAIN_VALUE)
  String generateTanStackQueryHooks();
}
