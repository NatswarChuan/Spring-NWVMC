package io.github.natswarchuan.module.storage.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Centralized constant definitions for the enterprise multi-provider File Storage subsystem.
 *
 * <p>Enforces the Zero Hard-Code and Zero Magic String/Number policies across Local Disk,
 * AWS S3, and Google Cloud Storage implementations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public final class StorageConstant {

  private StorageConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configuration prefix for storage subsystem properties in application.yml. */
  public static final String CONFIG_PREFIX_STORAGE = "app.framework.storage";

  /** Secondary configuration prefix for controller-to-api compatibility. */
  public static final String CONFIG_PREFIX_STORAGE_ALT = "controller-to-api.storage";

  /** Provider identifier for Local File System storage. */
  public static final String PROVIDER_LOCAL = "LOCAL";

  /** Provider identifier for Amazon Web Services S3 storage. */
  public static final String PROVIDER_S3 = "S3";

  /** Provider identifier for Google Cloud Storage. */
  public static final String PROVIDER_GCS = "GCS";

  /** Default base directory for local file storage. */
  public static final String DEFAULT_LOCAL_BASE_DIR = "uploads";

  /** Default URL prefix for downloading locally stored files. */
  public static final String DEFAULT_LOCAL_URL_PREFIX = "/api/v1/storage/download/";

  /** Default storage bucket name. */
  public static final String DEFAULT_BUCKET_NAME = "default-storage-bucket";

  /** Default AWS region. */
  public static final String DEFAULT_AWS_REGION = "us-east-1";

  /** Default presigned URL time-to-live in seconds (15 minutes). */
  public static final long DEFAULT_PRESIGNED_TTL_SECONDS = 900L;

  /** Maximum allowed file size in bytes (50 MegaBytes). */
  public static final long DEFAULT_MAX_FILE_SIZE_BYTES = 52428800L;

  /** Default buffer size for stream transfers (8 KiloBytes). */
  public static final int STREAM_BUFFER_SIZE = 8192;

  /** Default MIME content type for arbitrary binary streams. */
  public static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

  /** SHA-256 message digest algorithm name. */
  public static final String ALGORITHM_SHA256 = "SHA-256";

  /** HMAC-SHA256 message authentication code algorithm name. */
  public static final String ALGORITHM_HMAC_SHA256 = "HmacSHA256";

  /** Hex formatting format specifier. */
  public static final String FORMAT_HEX = "%02x";

  /** Content-Disposition header name. */
  public static final String HEADER_CONTENT_DISPOSITION = "Content-Disposition";

  /** Content-Type header name. */
  public static final String HEADER_CONTENT_TYPE = "Content-Type";

  /** Content-Length header name. */
  public static final String HEADER_CONTENT_LENGTH = "Content-Length";

  /** ETag header name. */
  public static final String HEADER_ETAG = "ETag";

  /** Attachment disposition template. */
  public static final String ATTACHMENT_FILENAME_TEMPLATE = "attachment; filename=\"%s\"";

  /** Inline disposition template. */
  public static final String INLINE_FILENAME_TEMPLATE = "inline; filename=\"%s\"";

  /** Presigned URL query parameter for token. */
  public static final String PARAM_TOKEN = "token";

  /** Presigned URL query parameter for expiration. */
  public static final String PARAM_EXPIRES = "expires";

  /** Presigned URL query parameter for AWS algorithm. */
  public static final String PARAM_X_AMZ_ALGORITHM = "X-Amz-Algorithm";

  /** Presigned URL query parameter for AWS credential. */
  public static final String PARAM_X_AMZ_CREDENTIAL = "X-Amz-Credential";

  /** Presigned URL query parameter for AWS date. */
  public static final String PARAM_X_AMZ_DATE = "X-Amz-Date";

  /** Presigned URL query parameter for AWS signed headers. */
  public static final String PARAM_X_AMZ_SIGNED_HEADERS = "X-Amz-SignedHeaders";

  /** Presigned URL query parameter for AWS signature. */
  public static final String PARAM_X_AMZ_SIGNATURE = "X-Amz-Signature";

  /** AWS SigV4 algorithm identifier. */
  public static final String AWS_SIGV4_ALGORITHM = "AWS4-HMAC-SHA256";

  /** AWS SigV4 service name for S3. */
  public static final String AWS_S3_SERVICE = "s3";

  /** AWS SigV4 request terminator string. */
  public static final String AWS4_REQUEST = "aws4_request";

  /** AWS SigV4 initial key prefix bytes. */
  public static final String AWS4_PREFIX = "AWS4";

  /** Error code for generic storage operation failure. */
  public static final String ERR_STORAGE_OPERATION_FAILED = "ERR_STORAGE_5001";

  /** Error code for file not found in storage. */
  public static final String ERR_STORAGE_FILE_NOT_FOUND = "ERR_STORAGE_4041";

  /** Error code for invalid storage configuration or parameters. */
  public static final String ERR_STORAGE_CONFIG_INVALID = "ERR_STORAGE_4001";

  /** Error code for payload size exceeding allowable threshold. */
  public static final String ERR_STORAGE_PAYLOAD_TOO_LARGE = "ERR_STORAGE_4131";

  /** Default log message prefix for starting file upload. */
  public static final String LOG_STARTING_FILE_UPLOAD = "Starting file upload for fileName: {}, size: {} bytes";

  /** Default log message prefix for finished file upload. */
  public static final String LOG_FINISHED_FILE_UPLOAD = "Finished file upload successfully with fileId: {}, path: {}";

  /** Default log message prefix for starting file download. */
  public static final String LOG_STARTING_FILE_DOWNLOAD = "Starting file download for identifier: {}";

  /** Default log message prefix for finished file download. */
  public static final String LOG_FINISHED_FILE_DOWNLOAD = "Finished file download successfully for identifier: {}";

  /** Default log message prefix for starting file delete. */
  public static final String LOG_STARTING_FILE_DELETE = "Starting file delete for identifier: {}";

  /** Default log message prefix for finished file delete. */
  public static final String LOG_FINISHED_FILE_DELETE = "Finished file delete with outcome: {} for identifier: {}";

  /** Default log message prefix for generating presigned URL. */
  public static final String LOG_GENERATING_PRESIGNED_URL = "Generating presigned URL for fileId: {}, method: {}";

  /** Error log template when storage controller encounters an unexpected system failure. */
  public static final String LOG_UNEXPECTED_STORAGE_FAILURE = "Unexpected failure while processing file upload target={}";

  /** Plain HTTP scheme prefix used by local or test S3-compatible object storage endpoints. */
  public static final String PROTOCOL_HTTP = "http://";

  /** HTTPS scheme prefix used by TLS-enabled object storage endpoints. */
  public static final String PROTOCOL_HTTPS = "https://";

  /** Case-insensitive regex matching leading {@code http://} or {@code https://} schemes. */
  public static final String REGEX_HTTP_OR_HTTPS_PREFIX = "(?i)^https?://";

  /** Default AWS S3 regional service subdomain prefix for path-style requests. */
  public static final String AWS_S3_HOST_PREFIX = "s3.";

  /** HTTP HEAD request method used to probe S3 object existence and metadata. */
  public static final String HTTP_METHOD_HEAD = "HEAD";

  /** Configuration property name identifying GCS service account credentials path. */
  public static final String CONFIG_GCS_CREDENTIALS = "app.framework.storage.gcs.credentialsPath";

  /** Reason reported when the storage subsystem is explicitly disabled via configuration. */
  public static final String ERR_STORAGE_DISABLED =
      "File storage subsystem is disabled via app.framework.storage.enabled=false";

  /** Reason reported when a resolved local disk path attempts to escape configured root dir. */
  public static final String ERR_LOCAL_PATH_OUTSIDE_ROOT =
      "Resolved storage path escapes configured base directory";

  /** Reason reported when S3 remote endpoint returns a non-2xx HTTP status code. */
  public static final String ERR_S3_HTTP_STATUS = "Remote S3 endpoint returned error HTTP status";

  /** Reason reported when unconfigured GCS stub provider is invoked. */
  public static final String ERR_GCS_UNCONFIGURED =
      "Google Cloud Storage native REST/IAM signing requires configured credentials or custom FileStorageProvider bean";

  /** Log message emitted when remote S3 HTTP transport fails. */
  public static final String LOG_S3_HTTP_CALL_FAILED =
      "S3 HTTP transport failed: operation={}, status={}, target={}";

  /** OpenAPI tag name for file storage operations. */
  public static final String OPENAPI_TAG_STORAGE = "File Storage Subsystem";

  /** OpenAPI tag description. */
  public static final String OPENAPI_TAG_STORAGE_DESC = "Enterprise Multi-Provider Storage API supporting Local Disk, AWS S3, and Google Cloud Storage";

  /** Percent-encoded asterisk required by AWS SigV4 RFC 3986 canonical URI/query encoding. */
  public static final String PCT_ASTERISK = "%2A";

  /** Uppercase percent-encoded tilde normalized back to literal tilde for AWS SigV4. */
  public static final String PCT_TILDE_UPPER = "%7E";

  /** Literal tilde unreserved character per RFC 3986. */
  public static final String TILDE = "~";
}

