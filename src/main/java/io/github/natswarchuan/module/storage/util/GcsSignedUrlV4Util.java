package io.github.natswarchuan.module.storage.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.GcsServiceAccountDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.Signature;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure-Java Google Cloud Storage V4 Signed URL ({@code GOOG4-RSA-SHA256}) generator.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class GcsSignedUrlV4Util {

  private GcsSignedUrlV4Util() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Signs a canonical GCS V4 URL using the service account RSA private key. */
  public static String generateSignedUrl(
      final GcsServiceAccountDto account,
      final String endpointBaseUrl,
      final String canonicalObjectPath,
      final String httpMethod,
      final long ttlSeconds) {
    try {
      final Instant now = Instant.now();
      final String dateStamp =
          DateTimeFormatter.ofPattern(StorageConstant.FORMAT_GCS_DATE)
              .withZone(ZoneOffset.UTC)
              .format(now);
      final String timestamp =
          DateTimeFormatter.ofPattern(StorageConstant.FORMAT_GCS_TIMESTAMP)
              .withZone(ZoneOffset.UTC)
              .format(now);
      final long safeTtl = clampTtl(ttlSeconds);
      final URI baseUri = URI.create(stripTrailingSlash(endpointBaseUrl));
      final String hostHeader = resolveHostHeader(baseUri);
      final String credentialScope = dateStamp + StorageConstant.GCS_CREDENTIAL_SCOPE_SUFFIX;
      final String credential =
          account.getClientEmail() + CommonConstant.SLASH_SEPARATOR + credentialScope;
      final String query = buildCanonicalQuery(credential, timestamp, safeTtl);
      final String canonicalRequest =
          buildCanonicalRequest(httpMethod, canonicalObjectPath, query, hostHeader);
      final String stringToSign =
          StorageConstant.GCS_V4_ALGORITHM
              + CommonConstant.NEW_LINE
              + timestamp
              + CommonConstant.NEW_LINE
              + credentialScope
              + CommonConstant.NEW_LINE
              + sha256Hex(canonicalRequest);
      final String signatureHex = signHex(account, stringToSign);
      return baseUri
          + canonicalObjectPath
          + StorageConstant.QUERY_STRING_DELIMITER
          + query
          + StorageConstant.GCS_V4_QUERY_SIGNATURE
          + signatureHex;
    } catch (final Exception ex) {
      throw new StorageConfigurationException(
          StorageConstant.CONFIG_GCS_CREDENTIALS, ex.getMessage());
    }
  }

  /** Clamps requested TTL between 1 second and GCS V4 7-day ceiling. */
  public static long clampTtl(final long requestedSeconds) {
    if (requestedSeconds <= CommonConstant.ZERO_LONG) {
      return StorageConstant.DEFAULT_PRESIGNED_TTL_SECONDS;
    }
    return Math.min(requestedSeconds, StorageConstant.GCS_MAX_V4_TTL_SECONDS);
  }

  /** Builds sorted canonical query string required by GCS V4 signing. */
  public static String buildCanonicalQuery(
      final String credential, final String timestamp, final long ttlSeconds) {
    return StorageConstant.GCS_V4_QUERY_ALGORITHM
        + StorageConstant.GCS_V4_ALGORITHM
        + StorageConstant.GCS_V4_QUERY_CREDENTIAL
        + urlEncode(credential)
        + StorageConstant.GCS_V4_QUERY_DATE
        + timestamp
        + StorageConstant.GCS_V4_QUERY_EXPIRES
        + ttlSeconds
        + StorageConstant.GCS_V4_QUERY_SIGNED_HEADERS;
  }

  /** Builds canonical HTTP request string for GCS V4 signing. */
  public static String buildCanonicalRequest(
      final String method, final String resource, final String query, final String hostHeader) {
    return method.toUpperCase(Locale.ROOT)
        + CommonConstant.NEW_LINE
        + resource
        + CommonConstant.NEW_LINE
        + query
        + CommonConstant.NEW_LINE
        + StorageConstant.GCS_V4_HOST_PREFIX
        + hostHeader
        + StorageConstant.GCS_V4_HOST_TERMINATOR
        + StorageConstant.GCS_UNSIGNED_PAYLOAD;
  }

  /** Signs text with RSA SHA-256 and encodes signature as lowercase hex. */
  public static String signHex(final GcsServiceAccountDto account, final String text)
      throws Exception {
    final Signature signer = Signature.getInstance(StorageConstant.ALG_SHA256_WITH_RSA);
    signer.initSign(account.getPrivateKey());
    signer.update(text.getBytes(StandardCharsets.UTF_8));
    return bytesToHex(signer.sign());
  }

  /** Computes lowercase hex SHA-256 digest of a UTF-8 string. */
  public static String sha256Hex(final String input) throws Exception {
    final MessageDigest digest = MessageDigest.getInstance(StorageConstant.ALGORITHM_SHA256);
    return bytesToHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
  }

  /** Encodes raw byte array as lowercase hexadecimal string. */
  public static String bytesToHex(final byte[] bytes) {
    final char[] digits = StorageConstant.HEX_DIGITS.toCharArray();
    final char[] out = new char[bytes.length * CommonConstant.TWO];
    for (int i = CommonConstant.ZERO; i < bytes.length; i++) {
      final int value = bytes[i] & 0xFF;
      out[i * CommonConstant.TWO] = digits[value >>> CommonConstant.FOUR];
      out[i * CommonConstant.TWO + CommonConstant.ONE] = digits[value & 0x0F];
    }
    return new String(out);
  }

  /** Resolves {@code host} or {@code host:port} header value. */
  public static String resolveHostHeader(final URI uri) {
    if (uri.getPort() > CommonConstant.ZERO) {
      return uri.getHost() + CommonConstant.COLON_SEPARATOR + uri.getPort();
    }
    return Objects.requireNonNullElse(uri.getHost(), StorageConstant.GCS_DEFAULT_HOST);
  }

  /** Strips a trailing slash from an endpoint base URL. */
  public static String stripTrailingSlash(final String url) {
    if (url.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      return url.substring(CommonConstant.ZERO, url.length() - CommonConstant.ONE);
    }
    return url;
  }

  /** RFC 3986 percent-encodes a query parameter value. */
  public static String urlEncode(final String raw) {
    return URLEncoder.encode(raw, StandardCharsets.UTF_8)
        .replace(CommonConstant.PLUS_CHAR_TOKEN, StorageConstant.PCT_SPACE)
        .replace(StorageConstant.LITERAL_ASTERISK, StorageConstant.PCT_ASTERISK)
        .replace(StorageConstant.PCT_TILDE_UPPER, StorageConstant.TILDE);
  }
}
