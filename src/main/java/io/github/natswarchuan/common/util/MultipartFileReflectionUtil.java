package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java reflection utility extracting multipart file objects from servlet requests.
 *
 * <p>Traverses {@code ServletRequestWrapper} hierarchies using cached method metadata to locate
 * multipart file attributes with zero compile-time Spring Web or Servlet wrapper imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class MultipartFileReflectionUtil {

  private MultipartFileReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts a multipart file object from {@code NativeWebRequest} wrapper chain if present.
   *
   * @param webRequest native web request instance
   * @param paramName multipart form parameter name
   * @return resolved multipart file object or {@code null}
   */
  public static Object extractMultipartFile(final Object webRequest, final String paramName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method getNativeReq = ReflectionMetadataCacheUtil.resolveMethod(
          webRequest.getClass(), CommonConstant.STR_GET_NATIVE_REQUEST);
      if (Objects.isNull(getNativeReq)) {
        return null;
      }
      Object currentReq = getNativeReq.invoke(webRequest);
      while (Objects.nonNull(currentReq)) {
        final Object file = tryExtractFileFromRequest(currentReq, paramName);
        if (Objects.nonNull(file)) {
          return file;
        }
        currentReq = unwrapServletRequest(currentReq);
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  /**
   * Attempts to invoke {@code getFile(String)} reflectively on a candidate request object.
   *
   * @param requestCandidate candidate request or wrapper instance
   * @param paramName multipart form parameter name
   * @return resolved multipart file instance or {@code null}
   */
  public static Object tryExtractFileFromRequest(
      final Object requestCandidate, final String paramName) {
    if (Objects.isNull(requestCandidate)) {
      return null;
    }
    try {
      final Method getFileMethod = ReflectionMetadataCacheUtil.resolveMethod(
          requestCandidate.getClass(), CommonConstant.STR_GET_FILE, String.class);
      if (Objects.isNull(getFileMethod)) {
        return null;
      }
      return getFileMethod.invoke(requestCandidate, paramName);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Unwraps a {@code ServletRequestWrapper} reflectively via {@code getRequest()}.
   *
   * @param requestCandidate candidate request wrapper
   * @return wrapped inner servlet request or {@code null}
   */
  public static Object unwrapServletRequest(final Object requestCandidate) {
    if (Objects.isNull(requestCandidate)) {
      return null;
    }
    try {
      final Method getRequestMethod = ReflectionMetadataCacheUtil.resolveMethod(
          requestCandidate.getClass(), CommonConstant.STR_GET_REQUEST);
      if (Objects.isNull(getRequestMethod)) {
        return null;
      }
      final Object inner = getRequestMethod.invoke(requestCandidate);
      if (Objects.equals(inner, requestCandidate)) {
        return null;
      }
      return inner;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Reads the binary content bytes of a multipart file reflectively.
   *
   * @param file multipart file or {@code byte[]} instance
   * @return file bytes or empty array
   * @throws Exception if reflective invocation fails
   */
  public static byte[] readBytes(final Object file) throws Exception {
    if (Objects.isNull(file)) {
      return new byte[CommonConstant.ZERO];
    }
    if (file instanceof byte[] byteArray) {
      return byteArray;
    }
    final Method getBytesMethod =
        ReflectionMetadataCacheUtil.resolveMethod(file.getClass(), CommonConstant.STR_GET_BYTES);
    if (Objects.isNull(getBytesMethod)) {
      return new byte[CommonConstant.ZERO];
    }
    final Object result = getBytesMethod.invoke(file);
    if (result instanceof byte[] byteArray) {
      return byteArray;
    }
    return new byte[CommonConstant.ZERO];
  }

  /**
   * Resolves the original filename of a multipart file reflectively.
   *
   * @param file multipart file object
   * @return original filename or empty string
   */
  public static String resolveOriginalFilename(final Object file) {
    return invokeStringAccessor(
        file, CommonConstant.STR_GET_ORIGINAL_FILENAME, CommonConstant.EMPTY_STRING);
  }

  /**
   * Resolves the MIME content type of a multipart file reflectively.
   *
   * @param file multipart file object
   * @return content type string or {@code application/octet-stream}
   */
  public static String resolveContentType(final Object file) {
    return invokeStringAccessor(
        file, CommonConstant.STR_GET_CONTENT_TYPE, CommonConstant.STR_APPLICATION_OCTET_STREAM);
  }

  /**
   * Resolves the size in bytes of a multipart file reflectively.
   *
   * @param file multipart file object
   * @return file size in bytes or zero
   */
  public static long resolveSize(final Object file) {
    if (Objects.isNull(file)) {
      return CommonConstant.ZERO_LONG;
    }
    if (file instanceof byte[] byteArray) {
      return byteArray.length;
    }
    try {
      final Method getSizeMethod =
          ReflectionMetadataCacheUtil.resolveMethod(file.getClass(), CommonConstant.STR_GET_SIZE);
      if (Objects.isNull(getSizeMethod)) {
        return CommonConstant.ZERO_LONG;
      }
      final Object result = getSizeMethod.invoke(file);
      if (result instanceof Number numericSize) {
        return numericSize.longValue();
      }
    } catch (final Exception ignored) {
      return CommonConstant.ZERO_LONG;
    }
    return CommonConstant.ZERO_LONG;
  }

  /**
   * Invokes a zero-argument String accessor method reflectively via metadata cache.
   *
   * @param target target object
   * @param methodName accessor method name
   * @param fallback default value when null or invocation fails
   * @return resolved string or fallback
   */
  public static String invokeStringAccessor(
      final Object target, final String methodName, final String fallback) {
    if (Objects.isNull(target)) {
      return fallback;
    }
    try {
      final Method accessor =
          ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName);
      if (Objects.isNull(accessor)) {
        return fallback;
      }
      final Object result = accessor.invoke(target);
      if (result instanceof String text) {
        return text;
      }
    } catch (final Exception ignored) {
      return fallback;
    }
    return fallback;
  }
}
