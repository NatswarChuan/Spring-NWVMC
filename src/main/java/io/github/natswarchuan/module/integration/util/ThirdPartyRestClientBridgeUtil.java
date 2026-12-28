package io.github.natswarchuan.module.integration.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless reflection bridge assembling Spring {@code RestClient} request specs without
 * compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class ThirdPartyRestClientBridgeUtil {

  private ThirdPartyRestClientBridgeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a configured reflective {@code RestClient} request specification. */
  public static Object buildRequestSpec(
      final Object activeRestClient,
      final ThirdPartyCallRequestDto request,
      final Map<String, String> headers)
      throws Exception {
    final Class<?> httpMethodClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_METHOD);
    final Method valueOfMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            httpMethodClass, CommonConstant.STR_VALUE_OF, String.class);
    final Object httpMethod =
        valueOfMethod.invoke(null, request.getHttpMethod().toUpperCase(Locale.ROOT));
    final Method methodFn =
        ReflectionMetadataCacheUtil.resolveMethod(
            activeRestClient.getClass(), CommonConstant.FIELD_METHOD, httpMethodClass);
    methodFn.trySetAccessible();
    Object requestSpec = methodFn.invoke(activeRestClient, httpMethod);
    final Method uriFn =
        ReflectionMetadataCacheUtil.resolveMethod(
            requestSpec.getClass(), CommonConstant.STR_URI, String.class, Object[].class);
    uriFn.trySetAccessible();
    requestSpec = uriFn.invoke(requestSpec, request.getTargetUrl(), new Object[CommonConstant.ZERO]);
    requestSpec = applyJsonContentTypeAndHeaders(requestSpec, headers);
    return attachPayloadIfPresent(requestSpec, request.getPayload());
  }

  /** Applies JSON content type and merged trace headers onto a {@code RestClient} spec. */
  public static Object applyJsonContentTypeAndHeaders(
      final Object spec, final Map<String, String> headers) throws Exception {
    final Class<?> mediaTypeClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MEDIA_TYPE);
    final Method parseMediaType =
        ReflectionMetadataCacheUtil.resolveMethod(
            mediaTypeClass, CommonConstant.STR_PARSE_MEDIA_TYPE, String.class);
    final Object jsonMediaType =
        parseMediaType.invoke(null, StandardMediaTypeConstant.APPLICATION_JSON);
    final Method contentTypeFn =
        ReflectionMetadataCacheUtil.resolveMethod(
            spec.getClass(), CommonConstant.STR_CONTENT_TYPE_2, mediaTypeClass);
    contentTypeFn.trySetAccessible();
    final Object updated = contentTypeFn.invoke(spec, jsonMediaType);
    final Method headerFn =
        ReflectionMetadataCacheUtil.resolveMethod(
            updated.getClass(), CommonConstant.STR_HEADER, String.class, String[].class);
    headerFn.trySetAccessible();
    for (final Map.Entry<String, String> entry : headers.entrySet()) {
      headerFn.invoke(updated, entry.getKey(), (Object) new String[] {entry.getValue()});
    }
    return updated;
  }

  /** Attaches serialized request body onto {@code RestClient} spec when non-null. */
  public static Object attachPayloadIfPresent(final Object spec, final Object payload)
      throws Exception {
    if (Objects.isNull(payload)) {
      return spec;
    }
    final Method bodyFn =
        ReflectionMetadataCacheUtil.resolveMethod(
            spec.getClass(), CommonConstant.STR_BODY, Object.class);
    bodyFn.trySetAccessible();
    return bodyFn.invoke(spec, payload);
  }
}
