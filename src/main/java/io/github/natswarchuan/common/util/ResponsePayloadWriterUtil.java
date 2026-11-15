package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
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
      response.setContentType(downloadDto.getContentType());
    }
    if (Objects.nonNull(downloadDto.getFileName())) {
      response.setHeader(
          CommonConstant.STR_CONTENT_DISPOSITION,
          CommonConstant.STR_ATTACHMENT_FILENAME
              + downloadDto.getFileName()
              + CommonConstant.STR_SYMBOL_8);
    }
    if (Objects.nonNull(downloadDto.getEtag())) {
      response.setHeader(CommonConstant.STR_ETAG, downloadDto.getEtag());
    }
    final byte[] contentBytes = downloadDto.getContentBytes();
    if (Objects.nonNull(contentBytes)) {
      response.setContentLength(contentBytes.length);
      final OutputStream out = response.getOutputStream();
      out.write(contentBytes);
      out.flush();
    }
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
}

