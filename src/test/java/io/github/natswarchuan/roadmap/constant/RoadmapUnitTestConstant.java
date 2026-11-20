package io.github.natswarchuan.roadmap.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Shared constants eliminating magic literals across framework roadmap unit tests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public final class RoadmapUnitTestConstant {

  private RoadmapUnitTestConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Lock key used in active lease retention concurrency unit tests. */
  public static final String LOCK_KEY_01 = "ROADMAP-LOCK-01";

  /** Idempotency key used in concurrent race condition tests. */
  public static final String IDEM_KEY_01 = "idem-race-key-01";

  /** Sample JSON payload used for idempotency hash verification. */
  public static final String JSON_AMOUNT_TEN = "{\"amount\":10}";

  /** SQL constraint identifier for Hibernate unique violation mapping tests. */
  public static final String SQL_UNIQUE_SKU = "unique_sku";

  /** Database constraint name for Hibernate unique violation mapping tests. */
  public static final String CONSTRAINT_UK_SKU = "uk_products_sku";

  /** Method name on {@code SampleStandardSpringMvcParams}. */
  public static final String METHOD_HANDLE_STANDARD = "handleStandardParams";

  /** Method name testing explicit named standard Spring MVC params. */
  public static final String METHOD_HANDLE_NAMED_STANDARD = "handleNamedStandardParams";

  /** Explicit {@code @RequestParam} attribute name. */
  public static final String PARAM_CUSTOM_Q = "custom_q";

  /** Explicit {@code @PathVariable} attribute name. */
  public static final String VAR_CUSTOM_ID = "custom_id";

  /** Annotation attribute name {@code readDto}. */
  public static final String ATTR_READ_DTO = "readDto";

  /** Annotation attribute name {@code createDto}. */
  public static final String ATTR_CREATE_DTO = "createDto";

  /** Annotation attribute name {@code updateDto}. */
  public static final String ATTR_UPDATE_DTO = "updateDto";

  /** Lowercase descending sort direction input. */
  public static final String DIR_DESC_LOWER = "desc";

  /** Lowercase ascending sort direction input. */
  public static final String DIR_ASC_LOWER = "asc";

  /** Sample keyset slice item A. */
  public static final String SLICE_ITEM_A = "a";

  /** Sample keyset slice item B. */
  public static final String SLICE_ITEM_B = "b";

  /** Sample keyset slice item C. */
  public static final String SLICE_ITEM_C = "c";

  /** Cache key prefix format suffix separator used in cache eviction test. */
  public static final String SAMPLE_CACHE_VAL_A = "cached-product";

  /** Sample secondary cache value retained during scoped eviction. */
  public static final String SAMPLE_CACHE_VAL_B = "cached-category";

  /** Entity not found detail message for exception classification test. */
  public static final String MSG_ENTITY_NOT_FOUND = "Entity 123 not found";

  /** Jakarta validation violation message for exception classification test. */
  public static final String MSG_INVALID_DTO = "DTO validation violation";

  /** Sample SKU code for stub association test. */
  public static final String SAMPLE_SKU = "SKU-ASSOC-001";

  /** Sample category code for stub association test. */
  public static final String SAMPLE_CAT_CODE = "CAT-ELECTRONICS";

  /** Field name for category association on Product. */
  public static final String FIELD_CATEGORY = "category";

  /** Scalar field name on Product. */
  public static final String FIELD_SKU = "sku";

  /** Worker thread count for concurrent idempotency race tests. */
  public static final int THREAD_COUNT_8 = 8;

  /** Latch count one. */
  public static final int LATCH_ONE = 1;

  /** Parameter index two. */
  public static final int INDEX_TWO = 2;

  /** Expected default guardrail max unpaged limit. */
  public static final int EXPECTED_MAX_UNPAGED = 5000;

  /** Short timeout in milliseconds. */
  public static final long MILLIS_20 = 20L;

  /** Short acquisition timeout in milliseconds. */
  public static final long MILLIS_25 = 25L;

  /** One millisecond lease duration. */
  public static final long MILLIS_1 = 1L;

  /** Standard one second wait timeout in milliseconds. */
  public static final long MILLIS_1000 = 1000L;

  /** Thread join timeout in milliseconds. */
  public static final long MILLIS_2000 = 2000L;

  /** Latch timeout in seconds. */
  public static final long SECONDS_3 = 3L;

  /** Extended latch timeout in seconds. */
  public static final long SECONDS_5 = 5L;

  /** Sixty-second idempotency TTL window. */
  public static final long SECONDS_60 = 60L;

  /** Optimistic lock version one. */
  public static final long VERSION_1 = 1L;

  /** Optimistic lock version two. */
  public static final long VERSION_2 = 2L;

  /** Sample entity name field key. */
  public static final String KEY_NAME = "name";

  /** Sample DTO code field key. */
  public static final String KEY_CODE = "code";

  /** Sample DTO email field key. */
  public static final String KEY_EMAIL = "email";

  /** Sample DTO priority field key. */
  public static final String KEY_PRIORITY = "priority";

  /** Sample DTO active field key. */
  public static final String KEY_ACTIVE = "active";

  /** Sample DTO product name value. */
  public static final String SAMPLE_DTO_NAME = "Projected Speaker";

  /** Sample valid email for DTO Bean Validation. */
  public static final String SAMPLE_VALID_EMAIL = "buyer@example.com";

  /** Sample malformed email triggering Bean Validation violation. */
  public static final String SAMPLE_INVALID_EMAIL = "not-an-email";

  /** Sample distinct scalar string value returned by {@code /distinct}. */
  public static final String DISTINCT_SCALAR_VAL = "electronics";

  /** Sample product SKU value for DTO unit verification. */
  public static final String SAMPLE_PRODUCT_SKU = "SKU-CONTRACT-01";

  /** Sample product price string value. */
  public static final String SAMPLE_PRICE_99 = "99.50";

  /** Sample count return scalar value. */
  public static final long COUNT_FORTY_TWO = 42L;

  /** Valid positive integer priority. */
  public static final int PRIORITY_FIVE = 5;
}
