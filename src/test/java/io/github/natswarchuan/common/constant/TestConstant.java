package io.github.natswarchuan.common.constant;

/**
 * Shared constants for test classes under {@code src/test/java}, eliminating 100% of Magic
 * Strings and Magic Numbers and complying with the rule that forbids {@code static final}
 * declarations outside Constant classes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class TestConstant {

  /** Test categories table name. */
  public static final String TABLE_CATEGORIES = "categories";

  /** Category code index name. */
  public static final String IDX_CATEGORY_CODE = "idx_category_code";

  /** Test products table name. */
  public static final String TABLE_PRODUCTS = "products";

  /** Product SKU column name. */
  public static final String COL_SKU = "sku";

  /** Product price column name. */
  public static final String COL_PRICE = "price";

  /** Stock quantity column name. */
  public static final String COL_STOCK_QUANTITY = "stock_quantity";

  /** Category foreign key column name. */
  public static final String COL_CATEGORY_ID = "category_id";

  /** Category API path used in integration tests. */
  public static final String CATEGORIES_ENDPOINT = "/api/v1/categories";

  /** Product API path used in integration tests. */
  public static final String PRODUCTS_ENDPOINT = "/api/v1/products";

  /** Sample product controller name. */
  public static final String PRODUCT_CONTROLLER = "ProductController";

  /** Product entity name with the Entity suffix. */
  public static final String PRODUCT_ENTITY = "ProductEntity";

  /** Base name of the Product entity. */
  public static final String PRODUCT_BASE = "Product";

  /** Sample category controller name. */
  public static final String CATEGORY_CONTROLLER = "CategoryController";

  /** Sample order item controller name. */
  public static final String ORDER_ITEM_CONTROLLER = "OrderItemController";

  /** Entity name ending with the letter x, used to test pluralization. */
  public static final String TAX_BOX_NAME = "TaxBox";

  /** Expected path for OrderItemController. */
  public static final String EXPECTED_ORDER_ITEMS_PATH = "/api/v1/order-items";

  /** Expected path for TaxBox. */
  public static final String EXPECTED_TAX_BOXES_PATH = "/api/v1/tax-boxes";

  /** Whitespace string used to test blank input. */
  public static final String BLANK_SPACES = "   ";

  /** Invalid UUID string. */
  public static final String INVALID_UUID_TEXT = "not-a-valid-uuid";

  /** Expected UUIDv7 version. */
  public static final int EXPECTED_UUID_VERSION_7 = 7;

  /** Name of the httpStatus property on exceptions. */
  public static final String PROP_HTTP_STATUS = "httpStatus";

  /** Stock field name. */
  public static final String FIELD_STOCK = "stockQuantity";

  /** Valid decimal number string. */
  public static final String VALID_DECIMAL = "1299.99";

  /** Invalid number string. */
  public static final String INVALID_NUMBER = "not-a-number";

  /** Sample CSV list of numbers. */
  public static final String CSV_NUMBERS = "10, 20, 30";

  /** Valid date string. */
  public static final String VALID_DATE = "2026-11-02";

  /** Integer string 42. */
  public static final String STR_42 = "42";

  /** Integer value 42. */
  public static final int INT_42 = 42;

  /** Integer string 100. */
  public static final String STR_100 = "100";

  /** Long value 100L. */
  public static final long LONG_100 = 100L;

  /** Long value 1L. */
  public static final long LONG_ONE = 1L;

  /** Long value 2L. */
  public static final long LONG_TWO = 2L;

  /** Double value 5.0D. */
  public static final double DOUBLE_FIVE = 5.0D;

  /** Boolean string true. */
  public static final String STR_TRUE = "true";

  /** Filter key for category name like. */
  public static final String KEY_CATEGORY_NAME_LIKE = "category.name.like";

  /** Filter value Electronics. */
  public static final String VAL_ELECTRONICS = "Electronics";

  /** Filter key for price greater than or equal. */
  public static final String KEY_PRICE_GTE = "price.gte";

  /** Price filter value 500. */
  public static final String VAL_PRICE = "500";

  /** Price filter value 1000. */
  public static final String VAL_PRICE_1000 = "1000";

  /** Search filter value iPhone. */
  public static final String VAL_PHONE = "iPhone";

  /** Search fields list value. */
  public static final String VAL_SEARCH_FIELDS = "name, sku";

  /** Property path of the category name. */
  public static final String EXPECTED_CATEGORY_FIELD = "category.name";

  /** Property path of the category code. */
  public static final String EXPECTED_CATEGORY_CODE_FIELD = "category.code";

  /** Category relationship attribute name. */
  public static final String REL_CATEGORY = "category";

  /** Derived query method name findByStatus. */
  public static final String METHOD_FIND_BY_STATUS = "findByStatus";

  /** Composite derived query method name. */
  public static final String METHOD_FIND_ALL_COMPLEX =
      "findAllByPriceGreaterThanEqualAndCategoryCodeOrderByPriceDesc";

  /** Composite derived query expression after stripping the prefix. */
  public static final String EXPR_COMPLEX =
      "PriceGreaterThanEqualAndCategoryCodeOrderByPriceDesc";

  /** Count-by-status method name. */
  public static final String METHOD_COUNT_BY_STATUS = "countByStatus";

  /** Exists-by-status method name. */
  public static final String METHOD_EXISTS_BY_STATUS = "existsByStatus";

  /** Unsupported method name. */
  public static final String METHOD_UNSUPPORTED = "unsupportedMethodName";

  /** Vietnamese text with diacritics used to test slug generation. */
  public static final String VIETNAMESE_SAMPLE_TEXT = "Đơn Hàng Điện Tử & Công Nghệ 2026!";

  /** Expected slug result. */
  public static final String EXPECTED_VIETNAMESE_SLUG = "don-hang-dien-tu-cong-nghe-2026";

  /** Sample electronics category code. */
  public static final String SAMPLE_CAT_CODE = "ELEC-01";

  /** Sample electronics category name. */
  public static final String SAMPLE_CAT_NAME = "Consumer Electronics";

  /** Sample electronics category description. */
  public static final String SAMPLE_CAT_DESC = "High-end electronics and devices";

  /** Sample laptop SKU. */
  public static final String SAMPLE_SKU_LAPTOP = "SKU-LAPTOP-01";

  /** Sample laptop name. */
  public static final String SAMPLE_NAME_LAPTOP = "UltraBook Pro 16";

  /** Sample laptop search keyword. */
  public static final String SEARCH_ULTRABOOK = "UltraBook";

  /** Laptop name after update. */
  public static final String SAMPLE_NAME_LAPTOP_UPDATED = "UltraBook Pro 16 Updated";

  /** Sample laptop price. */
  public static final String SAMPLE_PRICE_LAPTOP = "2200.00";

  /** Laptop price after update. */
  public static final String SAMPLE_PRICE_LAPTOP_UPDATED = "2350.00";

  /** Sample phone SKU. */
  public static final String SAMPLE_SKU_PHONE = "SKU-PHONE-02";

  /** Sample phone name. */
  public static final String SAMPLE_NAME_PHONE = "Galaxy Flagship Ultra";

  /** Sample phone price. */
  public static final String SAMPLE_PRICE_PHONE = "1100.00";

  /** Status IN filter value. */
  public static final String STATUS_IN_ACTIVE_PENDING = "ACTIVE,PENDING";

  /** Status IN filter key. */
  public static final String KEY_STATUS_IN = "status.in";

  /** Filter key for a non-existent field. */
  public static final String KEY_NON_EXISTENT_EQ = "nonExistentField.eq";

  /** Page size string 1. */
  public static final String SIZE_ONE_STR = "1";

  /** Sample stock quantity 25. */
  public static final int STOCK_25 = 25;

  /** Sample stock quantity 50. */
  public static final int STOCK_50 = 50;

  /** Sample stock quantity 80. */
  public static final int STOCK_80 = 80;

  /** Sample stock quantity 99. */
  public static final int STOCK_99 = 99;

  /** Negative value used to test pagination normalization. */
  public static final int NEGATIVE_FIVE = -5;

  /** JSON path to the response code. */
  public static final String JSON_CODE = "$.code";

  /** JSON path to data. */
  public static final String JSON_DATA = "$.data";

  /** JSON path to the length of the data array. */
  public static final String JSON_DATA_LENGTH = "$.data.length()";

  /** JSON path to the data id. */
  public static final String JSON_DATA_ID = "$.data.id";

  /** JSON path to the data code. */
  public static final String JSON_DATA_CODE = "$.data.code";

  /** JSON path to the data name. */
  public static final String JSON_DATA_NAME = "$.data.name";

  /** JSON path to the data stockQuantity. */
  public static final String JSON_DATA_STOCK = "$.data.stockQuantity";

  /** JSON path to entityName in metadata. */
  public static final String JSON_DATA_ENTITY_NAME = "$.data.entityName";

  /** JSON path to status in health check. */
  public static final String JSON_DATA_STATUS = "$.data.status";

  /** JSON path to totalSubmitted in batch execution. */
  public static final String JSON_DATA_TOTAL_SUBMITTED = "$.data.totalSubmitted";

  /** JSON path to successCount in batch execution. */
  public static final String JSON_DATA_SUCCESS_COUNT = "$.data.successCount";

  /** JSON path to endpointBasePath in metadata. */
  public static final String JSON_DATA_ENDPOINT_PATH = "$.data.endpointBasePath";

  /** JSON path to the first relationship name in metadata. */
  public static final String JSON_DATA_REL_0_NAME = "$.data.relationships[0].attributeName";

  /** JSON path to the page totalElements. */
  public static final String JSON_DATA_TOTAL_ELEMENTS = "$.data.totalElements";

  /** JSON path to the length of the page content. */
  public static final String JSON_DATA_CONTENT_LENGTH = "$.data.content.length()";

  /** JSON path to the sku of the first element. */
  public static final String JSON_DATA_CONTENT_0_SKU = "$.data.content[0].sku";

  /** JSON path to the category.code of the first element. */
  public static final String JSON_DATA_CONTENT_0_CAT_CODE = "$.data.content[0].category.code";

  /** JSON path to nextCursorId. */
  public static final String JSON_DATA_NEXT_CURSOR = "$.data.nextCursorId";

  /** JsonNode pointer to the data id. */
  public static final String PTR_DATA_ID = "/data/id";

  /** JsonNode pointer to the id of the first element in content. */
  public static final String PTR_CONTENT_0_ID = "/data/content/0/id";

  /** JsonNode pointer to nextCursorId. */
  public static final String PTR_NEXT_CURSOR = "/data/nextCursorId";

  /** Test profile name. */
  public static final String PROFILE_TEST = "test";

  /** Product SKU index name. */
  public static final String IDX_PRODUCT_SKU = "idx_product_sku";

  /** Product category foreign key index name. */
  public static final String IDX_PRODUCT_CATEGORY = "idx_product_category";

  /** Default remote IP address. */
  public static final String DEFAULT_REMOTE_IP = "192.168.1.10";

  /** Simulated attacker IP address. */
  public static final String DEFAULT_ATTACK_IP = "203.0.113.199";

  /** IP list string in the X-Forwarded-For header. */
  public static final String SAMPLE_FORWARDED_IPS = "198.51.100.25, 10.0.0.1";

  /** Sample extracted client IP address. */
  public static final String SAMPLE_CLIENT_IP = "198.51.100.25";

  /** Initial sample epoch timestamp. */
  public static final long SAMPLE_EPOCH_SECOND_1000 = 1000L;

  /** Sample epoch timestamp for the next second. */
  public static final long SAMPLE_EPOCH_SECOND_1001 = 1001L;

  /** Sample count 150. */
  public static final int SAMPLE_COUNT_150 = 150;

  /** Malicious field name simulating SQL injection. */
  public static final String MALICIOUS_FIELD_SQL = "id; DROP TABLE users--";

  /** Field name prefix for filter tests. */
  public static final String TEST_FILTER_PREFIX = "field";

  /** Filter test value. */
  public static final String TEST_FILTER_VALUE = "value";

  /** Auth login endpoint path used in rate limiting filter tests. */
  public static final String ENDPOINT_AUTH_LOGIN = "/api/v1/auth/login";

  private TestConstant() {
    // Prevent instantiation of the Constant class
  }
}
