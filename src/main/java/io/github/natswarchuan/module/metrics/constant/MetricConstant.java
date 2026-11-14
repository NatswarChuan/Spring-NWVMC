package io.github.natswarchuan.module.metrics.constant;

/**
 * Constant identifiers for Micrometer metrics and Actuator health indicators.
 *
 * @author NatswarChuan
 */
public final class MetricConstant {

  /**
   * Metric name counting total dynamic entity CRUD requests.
   */
  public static final String METRIC_REQUESTS_TOTAL = "dynamic.entity.requests.total";

  /**
   * Metric name measuring execution latency of dynamic entity CRUD requests in seconds.
   */
  public static final String METRIC_DURATION_SECONDS = "dynamic.entity.duration.seconds";

  /**
   * Metric tag identifier for the target entity name.
   */
  public static final String TAG_ENTITY = "entity";

  /**
   * Metric tag identifier for the operation type.
   */
  public static final String TAG_OPERATION = "operation";

  /**
   * Metric tag identifier for the execution status.
   */
  public static final String TAG_STATUS = "status";

  /**
   * Metric tag value for successful execution.
   */
  public static final String STATUS_SUCCESS = "SUCCESS";

  /**
   * Metric tag value for failed execution.
   */
  public static final String STATUS_FAILED = "FAILED";

  /**
   * Health metadata key for total registered entities in Actuator health reports.
   */
  public static final String HEALTH_KEY_TOTAL_REGISTERED = "totalRegistered";

  /**
   * Health metadata key for registered entity names in Actuator health reports.
   */
  public static final String HEALTH_KEY_ENTITIES = "entities";

  /**
   * Metric tracking transactional outbox events dispatched total count.
   */
  public static final String METRIC_OUTBOX_DISPATCHED_TOTAL = "framework.outbox.dispatched.total";

  /**
   * Metric tracking current active SSE streaming connections count.
   */
  public static final String METRIC_REALTIME_ACTIVE_CONNECTIONS = "framework.realtime.active.connections";

  /**
   * Metric tracking datasource routing requests per target key.
   */
  public static final String METRIC_DATASOURCE_ROUTING_TOTAL = "framework.datasource.routing.total";

  /**
   * Tag identifier for target datasource key.
   */
  public static final String TAG_DATASOURCE = "datasource";

  /**
   * Metric description for total request count.
   */
  public static final String DESCRIPTION_REQUESTS = "Total count of dynamic entity CRUD operations";

  /**
   * Metric description for request execution latency.
   */
  public static final String DESCRIPTION_DURATION = "Execution latency of dynamic entity CRUD operations";

  private MetricConstant() {
    // Utility constant class
  }
}

