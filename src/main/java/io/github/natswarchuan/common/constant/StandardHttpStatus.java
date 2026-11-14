package io.github.natswarchuan.common.constant;

import java.io.Serializable;
import java.util.Objects;

/**
 * Pure Java HTTP status representation replacing host framework {@code HttpStatus}.
 *
 * <p>Enables zero-dependency HTTP status handling across all Java environments,
 * frameworks, and servlet containers without locking to Spring versions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class StandardHttpStatus implements Serializable {

  private static final long serialVersionUID = 1L;

  public static final StandardHttpStatus OK = new StandardHttpStatus(200, "OK");
  public static final StandardHttpStatus CREATED = new StandardHttpStatus(201, "Created");
  public static final StandardHttpStatus ACCEPTED = new StandardHttpStatus(202, "Accepted");
  public static final StandardHttpStatus NO_CONTENT = new StandardHttpStatus(204, "No Content");
  public static final StandardHttpStatus MOVED_PERMANENTLY = new StandardHttpStatus(301, "Moved Permanently");
  public static final StandardHttpStatus FOUND = new StandardHttpStatus(302, "Found");
  public static final StandardHttpStatus NOT_MODIFIED = new StandardHttpStatus(304, "Not Modified");
  public static final StandardHttpStatus BAD_REQUEST = new StandardHttpStatus(400, "Bad Request");
  public static final StandardHttpStatus UNAUTHORIZED = new StandardHttpStatus(401, "Unauthorized");
  public static final StandardHttpStatus FORBIDDEN = new StandardHttpStatus(403, "Forbidden");
  public static final StandardHttpStatus NOT_FOUND = new StandardHttpStatus(404, "Not Found");
  public static final StandardHttpStatus METHOD_NOT_ALLOWED = new StandardHttpStatus(405, "Method Not Allowed");
  public static final StandardHttpStatus NOT_ACCEPTABLE = new StandardHttpStatus(406, "Not Acceptable");
  public static final StandardHttpStatus CONFLICT = new StandardHttpStatus(409, "Conflict");
  public static final StandardHttpStatus GONE = new StandardHttpStatus(410, "Gone");
  public static final StandardHttpStatus PRECONDITION_FAILED = new StandardHttpStatus(412, "Precondition Failed");
  public static final StandardHttpStatus PAYLOAD_TOO_LARGE = new StandardHttpStatus(413, "Payload Too Large");
  public static final StandardHttpStatus UNSUPPORTED_MEDIA_TYPE = new StandardHttpStatus(415, "Unsupported Media Type");
  public static final StandardHttpStatus UNPROCESSABLE_ENTITY = new StandardHttpStatus(422, "Unprocessable Entity");
  public static final StandardHttpStatus TOO_MANY_REQUESTS = new StandardHttpStatus(429, "Too Many Requests");
  public static final StandardHttpStatus REQUEST_HEADER_FIELDS_TOO_LARGE = new StandardHttpStatus(431, "Request Header Fields Too Large");
  public static final StandardHttpStatus INTERNAL_SERVER_ERROR = new StandardHttpStatus(500, "Internal Server Error");
  public static final StandardHttpStatus NOT_IMPLEMENTED = new StandardHttpStatus(501, "Not Implemented");
  public static final StandardHttpStatus BAD_GATEWAY = new StandardHttpStatus(502, "Bad Gateway");
  public static final StandardHttpStatus SERVICE_UNAVAILABLE = new StandardHttpStatus(503, "Service Unavailable");
  public static final StandardHttpStatus GATEWAY_TIMEOUT = new StandardHttpStatus(504, "Gateway Timeout");

  private final int statusCode;
  private final String reasonPhrase;

  /**
   * Constructs an HTTP status with code and reason phrase.
   *
   * @param statusCode numeric HTTP status code
   * @param reasonPhrase human-readable status description
   */
  public StandardHttpStatus(final int statusCode, final String reasonPhrase) {
    this.statusCode = statusCode;
    this.reasonPhrase = Objects.requireNonNull(reasonPhrase, "Reason phrase cannot be null");
  }

  /**
   * Gets the integer status code.
   *
   * @return HTTP status code
   */
  public int value() {
    return this.statusCode;
  }

  /**
   * Gets the integer status code (alias for value()).
   *
   * @return HTTP status code
   */
  public int getCode() {
    return this.statusCode;
  }

  /**
   * Gets the reason phrase description.
   *
   * @return reason phrase
   */
  public String getReasonPhrase() {
    return this.reasonPhrase;
  }

  /**
   * Checks if status is in 2xx family.
   *
   * @return true if status code is between 200 and 299 inclusive
   */
  public boolean is2xxSuccessful() {
    if (this.statusCode < 200) {
      return false;
    }
    return this.statusCode <= 299;
  }

  /**
   * Checks if status is in 4xx client error family.
   *
   * @return true if status code is between 400 and 499 inclusive
   */
  public boolean is4xxClientError() {
    if (this.statusCode < 400) {
      return false;
    }
    return this.statusCode <= 499;
  }

  /**
   * Checks if status is in 5xx server error family.
   *
   * @return true if status code is between 500 and 599 inclusive
   */
  public boolean is5xxServerError() {
    if (this.statusCode < 500) {
      return false;
    }
    return this.statusCode <= 599;
  }

  /**
   * Resolves a {@link StandardHttpStatus} for an HTTP status code, or null if unknown.
   *
   * @param code numeric status code
   * @return matching status or null
   */
  public static StandardHttpStatus resolve(final int code) {
    return valueOf(code);
  }

  /**
   * Resolves or constructs a {@link StandardHttpStatus} for a given integer status code.
   *
   * @param code numeric status code
   * @return resolved StandardHttpStatus instance
   */
  public static StandardHttpStatus valueOf(final int code) {
    if (code == 200) {
      return OK;
    }
    if (code == 201) {
      return CREATED;
    }
    if (code == 202) {
      return ACCEPTED;
    }
    if (code == 204) {
      return NO_CONTENT;
    }
    if (code == 400) {
      return BAD_REQUEST;
    }
    if (code == 401) {
      return UNAUTHORIZED;
    }
    if (code == 403) {
      return FORBIDDEN;
    }
    if (code == 404) {
      return NOT_FOUND;
    }
    if (code == 405) {
      return METHOD_NOT_ALLOWED;
    }
    if (code == 409) {
      return CONFLICT;
    }
    if (code == 413) {
      return PAYLOAD_TOO_LARGE;
    }
    if (code == 415) {
      return UNSUPPORTED_MEDIA_TYPE;
    }
    if (code == 422) {
      return UNPROCESSABLE_ENTITY;
    }
    if (code == 429) {
      return TOO_MANY_REQUESTS;
    }
    if (code == 500) {
      return INTERNAL_SERVER_ERROR;
    }
    if (code == 502) {
      return BAD_GATEWAY;
    }
    if (code == 503) {
      return SERVICE_UNAVAILABLE;
    }
    if (code == 504) {
      return GATEWAY_TIMEOUT;
    }
    return new StandardHttpStatus(code, "HTTP " + code);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) {
      return true;
    }
    if (Objects.isNull(other)) {
      return false;
    }
    if (getClass() != other.getClass()) {
      return false;
    }
    final StandardHttpStatus that = (StandardHttpStatus) other;
    return this.statusCode == that.statusCode;
  }

  @Override
  public int hashCode() {
    return Integer.hashCode(this.statusCode);
  }

  @Override
  public String toString() {
    return this.statusCode + " " + this.reasonPhrase;
  }
}
