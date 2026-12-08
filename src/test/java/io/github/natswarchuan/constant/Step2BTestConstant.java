package io.github.natswarchuan.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Test constants eliminating magic strings and literals across Step 2B cache, outbox, fencing, and
 * ThreadLocal restoration tests.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class Step2BTestConstant {

  private Step2BTestConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Cache region name used across L1/L2 bridge verification tests. */
  public static final String CACHE_REGION_PRODUCTS = "products";

  /** Cache key for sample product entry. */
  public static final String CACHE_KEY_PRODUCT_42 = "Product:42";

  /** Cache key for unrelated order entry. */
  public static final String CACHE_KEY_ORDER_9 = "Order:9";

  /** Prefix pattern used during prefix-based cache invalidation. */
  public static final String CACHE_PREFIX_PRODUCT = "Product:";

  /** Sample cached value populated in L2 store. */
  public static final String CACHED_VALUE_PRIMARY = "cached-item";

  /** Sample unrelated cached value preserved across prefix eviction. */
  public static final String CACHED_VALUE_OTHER = "other-item";

  /** Sample classified entity field note used to test detached masking. */
  public static final String CLASSIFIED_NOTE = "classified-42";

  /** SQL query containing a quoted `:id` literal before real `:identity` bind parameter. */
  public static final String SQL_QUOTED_LITERAL_MISMATCH =
      "SELECT * FROM orders WHERE code = ':id' AND ref_id = :identity";

  /** SQL query binding `:id` while ignoring quoted `:skip` literal. */
  public static final String SQL_QUOTED_LITERAL_MATCH =
      "SELECT * FROM orders WHERE id = :id AND tenant = ':skip'";

  /** Named SQL parameter identifier checked in parser tests. */
  public static final String PARAM_ID = "id";

  /** Sample idempotency key for fencing tests. */
  public static final String IDEMPOTENCY_KEY_1 = "k1";

  /** Sample payload hash for fencing tests. */
  public static final String PAYLOAD_HASH_1 = "hash-1";

  /** Winning claim token for fencing tests. */
  public static final String CLAIM_TOKEN_A = "claim-a";

  /** Stale competing claim token rejected by fencing tests. */
  public static final String CLAIM_TOKEN_B = "claim-b";

  /** Outbox aggregate entity name used in dispatch tests. */
  public static final String AGGREGATE_SHOP_ORDER = "ShopOrder";

  /** Outbox sample event type for test dispatch. */
  public static final String OUTBOX_EVENT_CREATED = "CREATED";

  /** Empty JSON object string payload for outbox dispatch tests. */
  public static final String EMPTY_JSON_PAYLOAD = "{}";

  /** Field name for primitive int test reflection. */
  public static final String FIELD_PRIMITIVE_INT = "primitiveIntCount";

  /** Field name for primitive long test reflection. */
  public static final String FIELD_PRIMITIVE_LONG = "primitiveLongCount";

  /** Field name for primitive double test reflection. */
  public static final String FIELD_PRIMITIVE_DOUBLE = "primitiveDoubleScore";

  /** Field name for sensitive note in schema generation test. */
  public static final String FIELD_INTERNAL_NOTE = "internalNote";

  /** Sample whole long value for numeric coercion test. */
  public static final long SAMPLE_LONG_VALUE = 99L;

  /** Sample decimal string representation for double coercion test. */
  public static final String SAMPLE_DOUBLE_STRING = "4.5";

  /** Expected coerced primitive double value. */
  public static final double SAMPLE_DOUBLE_VALUE = 4.5d;

  /** Fractional string expected to trigger invalid integer conversion. */
  public static final String INVALID_FRACTION_STRING = "1.5";

  /** HTTP If-None-Match header containing comma-separated weak/strong tags. */
  public static final String HEADER_IF_NONE_MATCH_MULTI = "\"old\", W/\"v2\"";

  /** Sample weak/strong target ETag value. */
  public static final String ETAG_V2 = "\"v2\"";

  /** HTTP wildcard If-None-Match value. */
  public static final String ETAG_WILDCARD = "*";

  /** Zod preamble expected property fragment: pageNumber. */
  public static final String ZOD_PROP_PAGE_NUMBER = "pageNumber";

  /** Zod preamble expected property fragment: pageSize. */
  public static final String ZOD_PROP_PAGE_SIZE = "pageSize";

  /** Zod preamble expected property fragment: hasNext. */
  public static final String ZOD_PROP_HAS_NEXT = "hasNext";

  /** Zod preamble expected property fragment: nextCursorId. */
  public static final String ZOD_PROP_NEXT_CURSOR_ID = "nextCursorId";

  /** Zod preamble expected property fragment: code: string. */
  public static final String ZOD_PROP_CODE_STRING = "code: string";

  /** OpenAPI component schema name matching fixture entity. */
  public static final String FIXTURE_SCHEMA_NAME = "SampleStep2BEntityFixture";

  /** Sample method name for proxy ThreadLocal resolution test. */
  public static final String METHOD_TO_CAMEL_CASE = "toCamelCase";

  /** Outer datasource routing key in ThreadLocal restoration test. */
  public static final String DS_OUTER = "outer-ds";

  /** Inner datasource routing key in ThreadLocal restoration test. */
  public static final String DS_INNER = "inner-ds";
}
