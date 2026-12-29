package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility writing binary file downloads and resolving UTF-8 string MIME content types.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ResponsePayloadWriterUtil {

  private ResponsePayloadWriterUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Streams binary file download payload and headers into the HTTP servlet response.
   *
   * @param response servlet HTTP response
   * @param downloadDto binary download payload descriptor
   * @throws IOException when I/O error occurs writing bytes
   */
  public static void writeFileDownloadResponse(
      final HttpServletResponse response,
      final FileDownloadDto downloadDto) throws IOException {
    if (Objects.isNull(response)) {
      return;
    }
    if (Objects.isNull(downloadDto)) {
      return;
    }
    if (Objects.nonNull(downloadDto.getContentType())) {
      response.setContentType(stripHeaderControlChars(downloadDto.getContentType()));
    }
    if (Objects.nonNull(downloadDto.getFileName())) {
      final String cleanHeaderName = sanitizeDispositionFilename(downloadDto.getFileName());
      response.setHeader(
          CommonConstant.STR_CONTENT_DISPOSITION,
          CommonConstant.STR_ATTACHMENT_FILENAME
              + cleanHeaderName
              + CommonConstant.STR_SYMBOL_8);
    }
    if (Objects.nonNull(downloadDto.getEtag())) {
      response.setHeader(CommonConstant.STR_ETAG, stripHeaderControlChars(downloadDto.getEtag()));
    }
    response.setHeader(
        io.github.natswarchuan.module.storage.constant.StorageConstant.HEADER_X_CONTENT_TYPE_OPTIONS,
        io.github.natswarchuan.module.storage.constant.StorageConstant.HEADER_VALUE_NOSNIFF);
    response.setHeader(
        io.github.natswarchuan.module.storage.constant.StorageConstant.HEADER_CONTENT_SECURITY_POLICY,
        io.github.natswarchuan.module.storage.constant.StorageConstant.HEADER_VALUE_CSP_SANDBOX);
    final byte[] contentBytes = downloadDto.getContentBytes();
    if (Objects.nonNull(contentBytes)) {
      response.setContentLength(contentBytes.length);
      final OutputStream out = response.getOutputStream();
      out.write(contentBytes);
      out.flush();
      return;
    }
    writeContentStreamIfPresent(response, downloadDto);
  }

  /** Streams download content from {@link FileDownloadDto#getContentStream()} when bytes are absent. */
  public static void writeContentStreamIfPresent(
      final HttpServletResponse response, final FileDownloadDto downloadDto) throws IOException {
    if (Objects.isNull(downloadDto.getContentStream())) {
      return;
    }
    if (downloadDto.getContentLength() > CommonConstant.ZERO_LONG) {
      response.setContentLengthLong(downloadDto.getContentLength());
    }
    try (final InputStream in = downloadDto.getContentStream()) {
      final OutputStream out = response.getOutputStream();
      in.transferTo(out);
      out.flush();
    }
  }

  /** Strips CR, LF, and control chars from response header values preventing CRLF injection. */
  public static String stripHeaderControlChars(final String rawHeaderValue) {
    if (Objects.isNull(rawHeaderValue)) {
      return CommonConstant.EMPTY_STRING;
    }
    final StringBuilder safe = new StringBuilder(rawHeaderValue.length());
    for (int i = CommonConstant.ZERO; i < rawHeaderValue.length(); i++) {
      final char ch = rawHeaderValue.charAt(i);
      if (ch >= CommonConstant.ASCII_PRINTABLE_MIN) {
        if (ch != CommonConstant.ASCII_DEL) {
          safe.append(ch);
        }
      }
    }
    return safe.toString().trim();
  }

  /** Strips control chars, quotes, semicolons, and path slashes to prevent header injection. */
  public static String sanitizeDispositionFilename(final String rawFileName) {
    if (Objects.isNull(rawFileName)) {
      return CommonConstant.STR_FILE_BIN;
    }
    final StringBuilder out = new StringBuilder(rawFileName.length());
    for (int i = CommonConstant.ZERO; i < rawFileName.length(); i++) {
      final char ch = rawFileName.charAt(i);
      if (isSafeDispositionChar(ch)) {
        out.append(ch);
      }
    }
    final String stripped = out.toString().trim();
    if (stripped.isEmpty()) {
      return CommonConstant.STR_FILE_BIN;
    }
    return stripped;
  }

  /** Rejects CR/LF/control chars, quotes, semicolons, and slash delimiters in download filenames. */
  public static boolean isSafeDispositionChar(final char ch) {
    if (ch < CommonConstant.ASCII_PRINTABLE_MIN) {
      return false;
    }
    if (ch == CommonConstant.ASCII_DEL) {
      return false;
    }
    if (ch == '"') {
      return false;
    }
    if (ch == ';') {
      return false;
    }
    if (ch == CommonConstant.CHAR_BACKSLASH) {
      return false;
    }
    return ch != CommonConstant.SLASH_CHAR;
  }

  /**
   * Resolves the appropriate MIME Content-Type for a raw String response payload.
   *
   * @param strVal raw string response
   * @return MIME content type with UTF-8 charset
   */
  public static String resolveStringMediaType(final String strVal) {
    if (Objects.isNull(strVal)) {
      return ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8;
    }
    final String trimmed = strVal.trim();
    if (trimmed.startsWith(CommonConstant.STR_DOCTYPE_HTML)) {
      return CommonConstant.STR_TEXT_HTML_CHARSET_UTF_8;
    }
    if (trimmed.startsWith(CommonConstant.STR_HTML)) {
      return CommonConstant.STR_TEXT_HTML_CHARSET_UTF_8;
    }
    if (trimmed.startsWith(CommonConstant.STR_SYMBOL_9)) {
      return CommonConstant.STR_TEXT_PLAIN_CHARSET_UTF_8;
    }
    if (trimmed.startsWith(CommonConstant.STR_SYMBOL_10)) {
      return CommonConstant.STR_TEXT_PLAIN_CHARSET_UTF_8;
    }
    return ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8;
  }

  /**
   * Reflectively copies all HTTP headers from a host {@code ResponseEntity} onto the active
   * {@link HttpServletResponse} so headers such as {@code ETag} and {@code Cache-Control} are
   * preserved when unwrapping dynamic proxy responses.
   *
   * @param response servlet HTTP response
   * @param responseEntity host ResponseEntity instance
   */
  public static void copyResponseEntityHeaders(
      final HttpServletResponse response, final Object responseEntity) {
    if (Objects.isNull(response)) {
      return;
    }
    if (Objects.isNull(responseEntity)) {
      return;
    }
    try {
      final Method headersMethod = ReflectionMetadataCacheUtil.resolveMethod(
          responseEntity.getClass(), CommonConstant.STR_GET_HEADERS);
      if (Objects.isNull(headersMethod)) {
        return;
      }
      final Object headersObj = headersMethod.invoke(responseEntity);
      if (!(headersObj instanceof Map<?, ?> headersMap)) {
        return;
      }
      copyHeaderMapEntries(response, headersMap);
    } catch (final Exception ignored) {
      // Preserve body streaming even if reflective header inspection fails
    }
  }

  /**
   * Copies string-keyed multi-value header entries onto the servlet response without nesting.
   *
   * @param response servlet HTTP response
   * @param headersMap multi-value header map
   */
  public static void copyHeaderMapEntries(
      final HttpServletResponse response, final Map<?, ?> headersMap) {
    for (final Map.Entry<?, ?> entry : headersMap.entrySet()) {
      if (!(entry.getKey() instanceof String headerName)) {
        continue;
      }
      if (!(entry.getValue() instanceof List<?> headerValues)) {
        continue;
      }
      applyHeaderValues(response, headerName, headerValues);
    }
  }

  /**
   * Appends non-null header values for a single header name onto the servlet response.
   *
   * @param response servlet HTTP response
   * @param headerName HTTP header name
   * @param headerValues list of header values
   */
  public static void applyHeaderValues(
      final HttpServletResponse response,
      final String headerName,
      final List<?> headerValues) {
    for (final Object rawVal : headerValues) {
      if (Objects.nonNull(rawVal)) {
        response.addHeader(headerName, String.valueOf(rawVal));
      }
    }
  }
}
