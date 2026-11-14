package io.github.natswarchuan.module.webhook.constant;

/**
 * Constants for the Declarative Outbound Webhook Subsystem.
 * Contains endpoint names, header keys, event actions, and log messages.
 *
 * @author NatswarChuan
 */
public final class WebhookConstant {

  private WebhookConstant() {
    // Private constructor to prevent instantiation in utility class
  }

  /**
   * HTTP header carrying the HMAC-SHA256 signature.
   */
  public static final String HEADER_WEBHOOK_SIGNATURE = "X-Webhook-Signature";

  /**
   * HTTP header carrying the timestamp of the event dispatch.
   */
  public static final String HEADER_WEBHOOK_TIMESTAMP = "X-Webhook-Timestamp";

  /**
   * HTTP header carrying the event type identifier.
   */
  public static final String HEADER_WEBHOOK_EVENT = "X-Webhook-Event";

  /**
   * HTTP header carrying the unique webhook delivery ID.
   */
  public static final String HEADER_WEBHOOK_DELIVERY_ID = "X-Webhook-Delivery-Id";

  /**
   * Event action for entity creation.
   */
  public static final String EVENT_ACTION_CREATED = "CREATED";

  /**
   * Event action for entity update.
   */
  public static final String EVENT_ACTION_UPDATED = "UPDATED";

  /**
   * Event action for entity deletion.
   */
  public static final String EVENT_ACTION_DELETED = "DELETED";

  /**
   * Event action for state machine transition.
   */
  public static final String EVENT_ACTION_STATE_CHANGED = "STATE_CHANGED";

  /**
   * HMAC algorithm used for signing webhook payloads.
   */
  public static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

  /**
   * Signature prefix for HMAC-SHA256 headers.
   */
  public static final String SIGNATURE_PREFIX = "sha256=";

  /**
   * Default timeout in milliseconds for webhook HTTP POST calls.
   */
  public static final int DEFAULT_WEBHOOK_TIMEOUT_MS = 5000;

  /**
   * Maximum retry attempts for failed webhook deliveries.
   */
  public static final int MAX_DELIVERY_RETRY_COUNT = 3;

  /**
   * Error message when secret key is empty or null.
   */
  public static final String ERR_EMPTY_SECRET_KEY = "error.webhook.empty_secret_key";

  /**
   * Error message when webhook endpoint URL is invalid or malformed.
   */
  public static final String ERR_INVALID_ENDPOINT_URL = "error.webhook.invalid_endpoint_url";

  /**
   * Error message when webhook delivery fails after max retries.
   */
  public static final String ERR_WEBHOOK_DELIVERY_FAILED = "error.webhook.delivery_failed";

  /**
   * Status indicating a successful webhook delivery.
   */
  public static final String DELIVERY_STATUS_SUCCESS = "SUCCESS";

  /**
   * Status indicating a failed webhook delivery.
   */
  public static final String DELIVERY_STATUS_FAILED = "FAILED";

  /**
   * Status indicating a retrying webhook delivery.
   */
  public static final String DELIVERY_STATUS_RETRYING = "RETRYING";

  /**
   * Log message on dispatch start.
   */
  public static final String LOG_DISPATCH_START = "Starting webhook dispatch for event: {} to destination: {}";

  /**
   * Log message on dispatch success.
   */
  public static final String LOG_DISPATCH_SUCCESS = "Finished webhook dispatch successfully. Delivery ID: {}, Status: {}";

  /**
   * Log message on dispatch failure.
   */
  public static final String LOG_DISPATCH_FAILURE = "Failed webhook dispatch to destination: {}, attempt: {} of {}";

  /**
   * Log message on HMAC signature calculation start.
   */
  public static final String LOG_SIGNATURE_START = "Starting HMAC signature computation for payload";

  /**
   * Log message on HMAC signature calculation finish.
   */
  public static final String LOG_SIGNATURE_FINISH = "Finished HMAC signature computation successfully";
}

