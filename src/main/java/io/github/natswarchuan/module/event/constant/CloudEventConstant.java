package io.github.natswarchuan.module.event.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining the CNCF CloudEvents 1.0 specification fields, headers, and event types.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class CloudEventConstant {

  private CloudEventConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** CNCF CloudEvents specification version. */
  public static final String SPEC_VERSION_1_0 = "1.0";

  /** Standard JSON data content type for CloudEvents. */
  public static final String CONTENT_TYPE_JSON = "application/json";

  /** Prefix for auto-derived CloudEvent types. */
  public static final String EVENT_TYPE_PREFIX = "io.github.natswarchuan.";

  /** Event action suffix for created entities. */
  public static final String ACTION_CREATED = ".created";

  /** Event action suffix for updated entities. */
  public static final String ACTION_UPDATED = ".updated";

  /** Event action suffix for deleted entities. */
  public static final String ACTION_DELETED = ".deleted";

  /** Event action suffix for state machine transitions. */
  public static final String ACTION_TRANSITIONED = ".transitioned";

  /** CloudEvents HTTP header for specification version. */
  public static final String HEADER_CE_SPECVERSION = "ce-specversion";

  /** CloudEvents HTTP header for event type. */
  public static final String HEADER_CE_TYPE = "ce-type";

  /** CloudEvents HTTP header for event source URI. */
  public static final String HEADER_CE_SOURCE = "ce-source";

  /** CloudEvents HTTP header for unique event ID. */
  public static final String HEADER_CE_ID = "ce-id";

  /** CloudEvents HTTP header for event generation timestamp. */
  public static final String HEADER_CE_TIME = "ce-time";

  /** CloudEvents HTTP header for W3C distributed traceparent. */
  public static final String HEADER_CE_TRACEPARENT = "ce-traceparent";

  /** Log message for starting CloudEvent publication. */
  public static final String LOG_START_PUBLISH_EVENT = "Starting CloudEvent publication: id={}, type={}, source={}";

  /** Log message for finished CloudEvent publication. */
  public static final String LOG_FINISH_PUBLISH_EVENT = "Finished CloudEvent publication successfully: id={}";
}

