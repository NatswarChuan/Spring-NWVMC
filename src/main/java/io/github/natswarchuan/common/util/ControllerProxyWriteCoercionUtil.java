package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless coercion and HTTP response status helpers for dynamic write proxy dispatch.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ControllerProxyWriteCoercionUtil {

  private ControllerProxyWriteCoercionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether a CRUD proxy method name represents an update or partial patch operation.
   *
   * @param methodName invoked proxy method name
   * @return {@code true} for {@code update} or {@code patch}
   */
  public static boolean isUpdateOrPatchMethod(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_UPDATE)) {
      return true;
    }
    return Objects.equals(methodName, CommonConstant.METHOD_PATCH);
  }

  /**
   * Coerces a raw request payload object to the strongly typed entity class.
   *
   * @param <T> target entity type
   * @param rawPayload raw payload argument
   * @param entityClass target entity class
   * @return strongly typed entity instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T coerceToEntity(final Object rawPayload, final Class<T> entityClass) {
    if (Objects.isNull(rawPayload)) {
      return null;
    }
    if (entityClass.isInstance(rawPayload)) {
      return (T) rawPayload;
    }
    if (rawPayload instanceof Map<?, ?> map) {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      return mapper.convertValue(map, entityClass);
    }
    return (T) rawPayload;
  }

  /**
   * Coerces a raw list payload into a typed list of entity instances.
   *
   * @param <T> target entity type
   * @param rawList raw list argument
   * @param entityClass target entity class
   * @return strongly typed list of entities
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> List<T> coerceToEntityList(final Object rawList, final Class<T> entityClass) {
    if (Objects.isNull(rawList)) {
      return Collections.emptyList();
    }
    if (rawList instanceof List<?> list) {
      final List<T> result = new ArrayList<>(list.size());
      for (final Object item : list) {
        result.add(coerceToEntity(item, entityClass));
      }
      return result;
    }
    return (List<T>) rawList;
  }

  /**
   * Coerces a raw payload object to a typed list of RFC-6902 JSON patch operations.
   *
   * @param rawPayload raw payload argument
   * @return list of typed JSON patch operations
   */
  public static List<JsonPatchOperationDto> coerceToJsonPatchOperationList(final Object rawPayload) {
    if (Objects.isNull(rawPayload)) {
      return Collections.emptyList();
    }
    final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
    try {
      final CollectionType listType =
          mapper.getTypeFactory().constructCollectionType(List.class, JsonPatchOperationDto.class);
      if (rawPayload instanceof String jsonStr) {
        return mapper.readValue(jsonStr, listType);
      }
      if (rawPayload instanceof List<?> list) {
        return convertListToJsonPatchOperations(mapper, list);
      }
      return mapper.convertValue(rawPayload, listType);
    } catch (final Exception ex) {
      return Collections.emptyList();
    }
  }

  /**
   * Converts a raw list of items into typed {@link JsonPatchOperationDto} elements.
   *
   * @param mapper configured Jackson mapper
   * @param list source list of raw patch items
   * @return converted list of JSON patch operations
   */
  public static List<JsonPatchOperationDto> convertListToJsonPatchOperations(
      final ObjectMapper mapper, final List<?> list) {
    final List<JsonPatchOperationDto> result = new ArrayList<>(list.size());
    for (final Object item : list) {
      result.add(convertItemToJsonPatchOperation(mapper, item));
    }
    return result;
  }

  /**
   * Converts a single list element into a typed {@link JsonPatchOperationDto}.
   *
   * @param mapper configured Jackson serializer
   * @param item raw element from patch list
   * @return typed JSON patch operation DTO
   */
  public static JsonPatchOperationDto convertItemToJsonPatchOperation(
      final ObjectMapper mapper, final Object item) {
    if (item instanceof JsonPatchOperationDto op) {
      return op;
    }
    return mapper.convertValue(item, JsonPatchOperationDto.class);
  }

  /**
   * Sets the HTTP response status code on the active servlet response when inside a web request.
   *
   * @param statusCode HTTP status code
   */
  public static void setCurrentHttpResponseStatus(final int statusCode) {
    WebRequestReflectionUtil.setCurrentContextResponseStatus(statusCode);
  }
}

