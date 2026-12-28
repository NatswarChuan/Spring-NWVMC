package io.github.natswarchuan.module.storage.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.constant.StorageSignatureConstant;
import io.github.natswarchuan.module.storage.dto.PresignedUrlSigningRequestDto;
import io.github.natswarchuan.module.storage.dto.SigV4SigningScopeDto;
import io.github.natswarchuan.module.storage.dto.SigV4StringToSignDto;
import io.github.natswarchuan.module.storage.exception.StorageException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.ZonedDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;

/**
 * Pure Java helper implementing AWS Signature Version 4 (SigV4) for S3 and S3-compatible presigned URLs.
 *
 * <p>Requires zero external AWS SDK dependencies, guaranteeing lightweight, self-contained execution.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@AutoComponent
@RequiredArgsConstructor
public final class StorageAwsSigV4Helper {

  private final StorageChecksumHelper checksumHelper;

  /**
   * Computes HMAC-SHA256 of data using the given raw key bytes.
   *
   * @param key raw key bytes
   * @param data payload string to authenticate
   * @return HMAC-SHA256 result bytes
   */
  public byte[] hmacSha256(final byte[] key, final String data) {
    if (Objects.isNull(key)) {
      throw new StorageException(CommonConstant.STR_HMAC_SHA256, CommonConstant.STR_KEY, CommonConstant.STR_SIGNING_KEY_MUST_NOT_BE_NULL);
    }
    if (Objects.isNull(data)) {
      throw new StorageException(CommonConstant.STR_HMAC_SHA256, CommonConstant.STR_DATA, CommonConstant.STR_PAYLOAD_TO_SIGN_MUST_NOT_BE_NULL);
    }
    try {
      final Mac mac = Mac.getInstance(StorageConstant.ALGORITHM_HMAC_SHA256);
      mac.init(new SecretKeySpec(key, StorageConstant.ALGORITHM_HMAC_SHA256));
      return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    } catch (final NoSuchAlgorithmException | InvalidKeyException ex) {
      throw new StorageException(CommonConstant.STR_HMAC_SHA256, CommonConstant.STR_SIGNING, ex.getMessage());
    }
  }

  /**
   * Derives the AWS SigV4 4-tier signing key for the requested credential scope.
   *
   * @param secretKey AWS secret access key
   * @param scope SigV4 signing scope (date stamp, region, service)
   * @return derived signing key bytes
   */
  public byte[] deriveSigningKey(final String secretKey, final SigV4SigningScopeDto scope) {
    final byte[] kSecret =
        (StorageConstant.AWS4_PREFIX + secretKey).getBytes(StandardCharsets.UTF_8);
    final byte[] kDate = hmacSha256(kSecret, scope.getDateStamp());
    final byte[] kRegion = hmacSha256(kDate, scope.getRegionName());
    final byte[] kService = hmacSha256(kRegion, scope.getServiceName());
    return hmacSha256(kService, StorageConstant.AWS4_REQUEST);
  }

  /**
   * Builds an AWS SigV4 presigned URL for direct GET or PUT access using cached UTC formatters.
   *
   * @param requestDto immutable presigned URL signing parameters
   * @return fully authenticated presigned URL
   */
  public String buildPresignedUrl(final PresignedUrlSigningRequestDto requestDto) {
    if (Objects.isNull(requestDto)) {
      throw new StorageException(
          CommonConstant.STR_GENERATE_PRESIGNED_URL,
          CommonConstant.STR_REQUEST_DTO,
          CommonConstant.STR_REQUEST_DESCRIPTOR_MUST_NOT_BE_NULL);
    }
    final ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
    final String dateStamp = StorageSignatureConstant.DATE_STAMP_FORMATTER.format(now);
    final String amzDate = StorageSignatureConstant.AMZ_DATE_FORMATTER.format(now);
    final String region = requestDto.getRegion();
    final SigV4SigningScopeDto scope = SigV4SigningScopeDto.builder()
        .dateStamp(dateStamp).regionName(region).serviceName(StorageConstant.AWS_S3_SERVICE).build();
    final String credentialScope = formatCredentialScope(dateStamp, region);
    final String queryPrefix = buildQueryPrefix(requestDto, credentialScope, amzDate);
    final String canonicalUri = normalizeCanonicalUri(requestDto.getResourcePath());
    final String stringToSign = buildStringToSign(
        SigV4StringToSignDto.builder()
            .httpMethod(requestDto.getHttpMethod()).host(requestDto.getHost())
            .canonicalUri(canonicalUri).queryPrefix(queryPrefix)
            .amzDate(amzDate).credentialScope(credentialScope).build());
    final String signature = checksumHelper.encodeHex(hmacSha256(deriveSigningKey(requestDto.getSecretKey(), scope), stringToSign));
    return resolveProtocolPrefixForRequest(requestDto) + requestDto.getHost() + canonicalUri
        + CommonConstant.STR_SYMBOL_20 + queryPrefix + CommonConstant.STR_SYMBOL_19
        + StorageConstant.PARAM_X_AMZ_SIGNATURE + CommonConstant.STR_SYMBOL_18 + signature;
  }

  /** Formats AWS SigV4 credential scope string for date stamp and region. */
  public String formatCredentialScope(final String dateStamp, final String region) {
    return dateStamp + CommonConstant.SLASH_SEPARATOR + region + CommonConstant.SLASH_SEPARATOR
        + StorageConstant.AWS_S3_SERVICE + CommonConstant.SLASH_SEPARATOR + StorageConstant.AWS4_REQUEST;
  }

  /**
   * Resolves explicit scheme override on signing request or infers HTTPS when omitted.
   *
   * @param requestDto signing parameters
   * @return URL scheme prefix or empty string when already embedded in host
   */
  public String resolveProtocolPrefixForRequest(final PresignedUrlSigningRequestDto requestDto) {
    final String explicitScheme = requestDto.getScheme();
    if (Objects.isNull(explicitScheme)) {
      return resolveProtocolPrefix(requestDto.getHost());
    }
    if (explicitScheme.isBlank()) {
      return resolveProtocolPrefix(requestDto.getHost());
    }
    return explicitScheme.trim();
  }

  /**
   * Builds URL query parameters for AWS SigV4 authentication.
   *
   * @param requestDto signing request parameters
   * @param credentialScope full AWS SigV4 credential scope string
   * @param amzDate ISO-8601 basic AMZ timestamp
   * @return URL query prefix string
   */
  public String buildQueryPrefix(
      final PresignedUrlSigningRequestDto requestDto,
      final String credentialScope,
      final String amzDate) {
    final String encodedCredential =
        requestDto.getAccessKey() + CommonConstant.SLASH_SEPARATOR + credentialScope;
    return StorageConstant.PARAM_X_AMZ_ALGORITHM
        + CommonConstant.STR_SYMBOL_18
        + StorageConstant.AWS_SIGV4_ALGORITHM
        + CommonConstant.STR_SYMBOL_19
        + StorageConstant.PARAM_X_AMZ_CREDENTIAL
        + CommonConstant.STR_SYMBOL_18
        + urlEncode(encodedCredential)
        + CommonConstant.STR_SYMBOL_19
        + StorageConstant.PARAM_X_AMZ_DATE
        + CommonConstant.STR_SYMBOL_18
        + amzDate
        + CommonConstant.STR_SYMBOL_19
        + CommonConstant.STR_X_AMZ_EXPIRES
        + CommonConstant.STR_SYMBOL_18
        + requestDto.getExpirationSeconds()
        + CommonConstant.STR_SYMBOL_19
        + StorageConstant.PARAM_X_AMZ_SIGNED_HEADERS
        + CommonConstant.STR_HOST;
  }

  /**
   * Constructs the canonical request hash and AWS SigV4 string-to-sign envelope.
   *
   * @param request canonical string-to-sign inputs
   * @return complete string-to-sign payload
   */
  public String buildStringToSign(final SigV4StringToSignDto request) {
    final String canonicalHeaders =
        CommonConstant.STR_HOST_2 + request.getHost().toLowerCase(java.util.Locale.ROOT) + CommonConstant.NEW_LINE;
    final String canonicalRequest =
        request.getHttpMethod().toUpperCase(java.util.Locale.ROOT)
            + CommonConstant.NEW_LINE
            + request.getCanonicalUri()
            + CommonConstant.NEW_LINE
            + request.getQueryPrefix()
            + CommonConstant.NEW_LINE
            + canonicalHeaders
            + CommonConstant.NEW_LINE
            + CommonConstant.STR_HOST_3
            + CommonConstant.NEW_LINE
            + CommonConstant.STR_UNSIGNED_PAYLOAD;
    final String canonicalRequestHash =
        checksumHelper.calculateSha256(canonicalRequest.getBytes(StandardCharsets.UTF_8));
    return StorageConstant.AWS_SIGV4_ALGORITHM
        + CommonConstant.NEW_LINE
        + request.getAmzDate()
        + CommonConstant.NEW_LINE
        + request.getCredentialScope()
        + CommonConstant.NEW_LINE
        + canonicalRequestHash;
  }

  /**
   * Normalizes resource URI paths to always begin with a leading slash.
   *
   * @param resourcePath candidate URI path
   * @return normalized URI path
   */
  public String normalizeCanonicalUri(final String resourcePath) {
    if (Objects.isNull(resourcePath)) {
      return CommonConstant.SLASH_SEPARATOR;
    }
    if (resourcePath.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      return encodeCanonicalUriSegments(resourcePath);
    }
    return encodeCanonicalUriSegments(CommonConstant.SLASH_SEPARATOR + resourcePath);
  }

  /** Encodes each path segment cleanly per AWS SigV4 RFC 3986 without altering slash delimiters. */
  public String encodeCanonicalUriSegments(final String rawPath) {
    final StringBuilder encoded = new StringBuilder();
    final String[] segments = rawPath.split(CommonConstant.SLASH_SEPARATOR, CommonConstant.NEGATIVE_ONE);
    for (int i = CommonConstant.ZERO; i < segments.length; i++) {
      if (i > CommonConstant.ZERO) {
        encoded.append(CommonConstant.SLASH_SEPARATOR);
      }
      if (!segments[i].isEmpty()) {
        encoded.append(urlEncode(segments[i]));
      }
    }
    if (encoded.isEmpty()) {
      return CommonConstant.SLASH_SEPARATOR;
    }
    return encoded.toString();
  }

  /**
   * Resolves URL protocol prefix avoiding duplicate schemes when endpoint already provides one.
   *
   * @param host S3 host or endpoint URL
   * @return HTTPS scheme prefix or empty string
   */
  public String resolveProtocolPrefix(final String host) {
    if (Objects.isNull(host)) {
      return CommonConstant.STR_HTTPS;
    }
    if (host.startsWith(CommonConstant.STR_HTTP)) {
      return CommonConstant.EMPTY_STRING;
    }
    return CommonConstant.STR_HTTPS;
  }

  /**
   * Encodes a string component safely using URL encoding.
   *
   * @param value raw string
   * @return percent-encoded string
   */
  public String urlEncode(final String value) {
    if (Objects.isNull(value)) {
      return CommonConstant.EMPTY_STRING;
    }
    return URLEncoder.encode(value, StandardCharsets.UTF_8)
        .replace(CommonConstant.STR_SYMBOL_21, CommonConstant.STR_20)
        .replace(CommonConstant.STR_SYMBOL_15, StorageConstant.PCT_ASTERISK)
        .replace(StorageConstant.PCT_TILDE_UPPER, StorageConstant.TILDE);
  }
}

