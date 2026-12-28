package io.github.natswarchuan.module.storage.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.List;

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

  /** MIME token identifying script-executable JavaScript payloads. */
  public static final String TOKEN_MIME_JAVASCRIPT = "javascript";

  /** Default active web extensions blocked unless explicitly overridden by configuration. */
  public static final List<String> DEFAULT_BLOCKED_EXTENSIONS =
      List.of("html", "htm", "svg", "js", "mjs", "xhtml", "xml");

  /** Maximum allowed presigned URL lifetime in seconds (1 hour). */
  public static final long MAX_PRESIGNED_TTL_SECONDS = 3600L;

  /** Allowed HTTP verbs for generated presigned storage URLs. */
  public static final java.util.Set<String> ALLOWED_PRESIGNED_METHODS =
      java.util.Set.of("GET", "PUT");

  /** Response header preventing MIME sniffing on downloaded files. */
  public static final String HEADER_X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

  /** Header value forcing strict MIME adherence. */
  public static final String HEADER_VALUE_NOSNIFF = "nosniff";

  /** Response header applying sandbox Content-Security-Policy on downloads. */
  public static final String HEADER_CONTENT_SECURITY_POLICY = "Content-Security-Policy";

  /** Strict sandbox CSP directive neutralizing active scripts inside downloaded objects. */
  public static final String HEADER_VALUE_CSP_SANDBOX = "sandbox";

  /** Blocked MIME type token for XHTML documents. */
  public static final String TOKEN_MIME_XHTML = "application/xhtml+xml";

  /** Blocked MIME type token for XML documents. */
  public static final String TOKEN_MIME_XML = "xml";

  /** Actionable suffix pointing operators to the blocked-extensions override property. */
  public static final String ERR_BLOCKED_EXTENSION_OVERRIDE_HINT =
      " (override via app.framework.storage.blocked-extensions if explicitly required)";

  /** Redacted replacement query string token preventing signed URL leakage in errors/logs. */
  public static final String REDACTED_QUERY_MARKER = "?[REDACTED]";

  /** Regex matching any URL query string segment inside exception messages or logs. */
  public static final java.util.regex.Pattern PATTERN_URL_QUERY_SEGMENT =
      java.util.regex.Pattern.compile("\\?[^\\s\"']+");

  /** Default S3 HTTP transport timeout in seconds. */
  public static final int DEFAULT_STORAGE_HTTP_TIMEOUT_SECONDS = 30;

  /** Relative parent directory token rejected inside S3 object keys. */
  public static final String KEY_TRAVERSAL_DOUBLE_DOT = "..";

  /** Backslash path separator rejected inside S3 object keys. */
  public static final String KEY_TRAVERSAL_BACKSLASH = "\\";

  /** File extension token for PNG images. */
  public static final String EXT_PNG = "png";

  /** File extension token for JPEG images (short form). */
  public static final String EXT_JPG = "jpg";

  /** File extension token for JPEG images (long form). */
  public static final String EXT_JPEG = "jpeg";

  /** File extension token for GIF images. */
  public static final String EXT_GIF = "gif";

  /** File extension token for PDF documents. */
  public static final String EXT_PDF = "pdf";

  /** File extension token for ZIP archives. */
  public static final String EXT_ZIP = "zip";

  /** Diagnostic error text when active script/markup extension upload is rejected. */
  public static final String ERR_BLOCKED_EXTENSION =
      "Active content extension is blocked by default security policy: ";

  /** Diagnostic error text when file header magic bytes contradict declared extension. */
  public static final String ERR_MIME_MAGIC_MISMATCH =
      "File content signature does not match declared extension: ";

  /** Error token for cross-tenant or cross-owner file access denial. */
  public static final String ERR_STORAGE_ACCESS_DENIED = "storage.access.denied";

  /** Diagnostic label for storage object ownership checks. */
  public static final String OP_STORAGE_TENANT_ACCESS = "storageAccess";

  /** OpenAPI summary for multipart upload endpoint. */
  public static final String OPENAPI_UPLOAD_SUMMARY = "Upload binary file";

  /** OpenAPI description for multipart upload endpoint. */
  public static final String OPENAPI_UPLOAD_DESC =
      "Uploads a multipart file to the configured storage medium (Local, AWS S3, or GCS)";

  /** OpenAPI parameter description for multipart file payload. */
  public static final String OPENAPI_PARAM_FILE_DESC = "Multipart binary file to persist";

  /** OpenAPI parameter description for optional storage subfolder. */
  public static final String OPENAPI_PARAM_FOLDER_DESC = "Optional sub-folder or category partition";

  /** OpenAPI summary for download endpoint. */
  public static final String OPENAPI_DOWNLOAD_SUMMARY = "Download stored file";

  /** OpenAPI description for download endpoint. */
  public static final String OPENAPI_DOWNLOAD_DESC =
      "Retrieves stored file content with appropriate Content-Disposition and MIME headers";

  /** OpenAPI parameter description for file identifier. */
  public static final String OPENAPI_PARAM_FILE_ID_DESC =
      "Unique file identifier or relative storage path";

  /** OpenAPI summary for metadata endpoint. */
  public static final String OPENAPI_METADATA_SUMMARY = "Get file metadata";

  /** OpenAPI description for metadata endpoint. */
  public static final String OPENAPI_METADATA_DESC =
      "Retrieves size, MIME type, checksum, and timestamps for a stored file";

  /** OpenAPI summary for delete endpoint. */
  public static final String OPENAPI_DELETE_SUMMARY = "Delete stored file";

  /** OpenAPI description for delete endpoint. */
  public static final String OPENAPI_DELETE_DESC =
      "Permanently deletes a file from the active storage medium";

  /** OpenAPI summary for presigned URL endpoint. */
  public static final String OPENAPI_PRESIGNED_SUMMARY = "Generate presigned access URL";

  /** OpenAPI description for presigned URL endpoint. */
  public static final String OPENAPI_PRESIGNED_DESC =
      "Generates a temporary signed URL for direct GET download or PUT upload";

  /** OpenAPI summary for file existence endpoint. */
  public static final String OPENAPI_EXISTS_SUMMARY = "Check file existence";

  /** OpenAPI description for file existence endpoint. */
  public static final String OPENAPI_EXISTS_DESC =
      "Verifies whether a file exists in the active storage provider";

  /** OpenAPI multipart form parameter name for uploaded file. */
  public static final String PARAM_FILE = "file";

  /** OpenAPI query/form parameter name for destination folder. */
  public static final String PARAM_FOLDER = "folder";

  /** Path variable name for storage file identifier. */
  public static final String PARAM_FILE_ID = "fileId";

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
  public static final String CONFIG_GCS_CREDENTIALS = "app.framework.storage.gcs.credentials-path";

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

  /** Query string delimiter stripped from presigned URLs before writing diagnostic logs. */
  public static final String QUERY_STRING_DELIMITER = "?";

  /** Reflective MultipartFile#getInputStream method name for bounded streaming uploads. */
  public static final String METHOD_GET_INPUT_STREAM = "getInputStream";
}

