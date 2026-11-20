package io.github.natswarchuan.common.constant;

/**
 * Collection of constants identifying Table (Table), B-Tree Index (Index), Column (Column), Foreign Key (JoinColumn)
 * and Normalized formula properties for the Persistence layer.
 * @author NatswarChuan
 */
public final class DatabaseSchemaConstant {

  private DatabaseSchemaConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** UUIDv7 primary key column name. */
  public static final String COL_ID = "id";

  /** Column name when the record was created. */
  public static final String COL_CREATED_AT = "created_at";

  /** Column name when the record was updated. */
  public static final String COL_UPDATED_AT = "updated_at";

  /** Record creator column name. */
  public static final String COL_CREATED_BY = "created_by";

  /** Column name of who updated the record. */
  public static final String COL_UPDATED_BY = "updated_by";

  /** Soft delete flag column name. */
  public static final String COL_DELETED = "deleted";

  /** Optimistic locking version column name. */
  public static final String COL_VERSION = "version";

  /** Classification label name. */
  public static final String TABLE_TAGS = "tags";

  /** Index name classification label code. */
  public static final String IDX_TAGS_CODE = "idx_tags_code";

  /** Identifier column name. */
  public static final String COL_CODE = "code";

  /** The label column name displays. */
  public static final String COL_LABEL = "label";

  /** Author table name. */
  public static final String TABLE_AUTHORS = "authors";

  /** Author pseudonym index name. */
  public static final String IDX_AUTHORS_PEN_NAME = "idx_authors_pen_name";

  /** Author country index name. */
  public static final String IDX_AUTHORS_COUNTRY = "idx_authors_country";

  /** Column name author's pseudonym. */
  public static final String COL_PEN_NAME = "pen_name";

  /** Email address column name. */
  public static final String COL_EMAIL = "email";

  /** Country column name. */
  public static final String COL_COUNTRY = "country";

  /** Prestigious score column name. */
  public static final String COL_REPUTATION_SCORE = "reputation_score";

  /** Verification flagpole name. */
  public static final String COL_VERIFIED = "verified";

  /** Article table name. */
  public static final String TABLE_POSTS = "posts";

  /** Post permalink index name. */
  public static final String IDX_POSTS_SLUG = "idx_posts_slug";

  /** Author foreign key index name of the article. */
  public static final String IDX_POSTS_AUTHOR_ID = "idx_posts_author_id";

  /** Index name number of article views. */
  public static final String IDX_POSTS_VIEW_COUNT = "idx_posts_view_count";

  /** Slug static path column name. */
  public static final String COL_SLUG = "slug";

  /** Header column name. */
  public static final String COL_TITLE = "title";

  /** Content column name. */
  public static final String COL_CONTENT = "content";

  /** View count column name. */
  public static final String COL_VIEW_COUNT = "view_count";

  /** Publishing status column name. */
  public static final String COL_PUBLISHED = "published";

  /** Author foreign key column name. */
  public static final String COL_AUTHOR_ID = "author_id";

  /** Company/corporation table name. */
  public static final String TABLE_COMPANIES = "companies";

  /** Company tax code index name. */
  public static final String IDX_COMPANIES_TAX_CODE = "idx_companies_tax_code";

  /** Company country code index name. */
  public static final String IDX_COMPANIES_COUNTRY_CODE = "idx_companies_country_code";

  /** Tax code column name. */
  public static final String COL_TAX_CODE = "tax_code";

  /** Entity name column name. */
  public static final String COL_NAME = "name";

  /** Country code column name. */
  public static final String COL_COUNTRY_CODE = "country_code";

  /** Enable status column name. */
  public static final String COL_ACTIVE = "active";

  /** Department table name. */
  public static final String TABLE_DEPARTMENTS = "departments";

  /** Department code index name. */
  public static final String IDX_DEPARTMENTS_CODE = "idx_departments_code";

  /** The department's corporate foreign key index name. */
  public static final String IDX_DEPARTMENTS_COMPANY_ID = "idx_departments_company_id";

  /** Annual budget column name. */
  public static final String COL_ANNUAL_BUDGET = "annual_budget";

  /** Company foreign key column name. */
  public static final String COL_COMPANY_ID = "company_id";

  /** Personnel table name. */
  public static final String TABLE_EMPLOYEES = "employees";

  /** Personnel code index name. */
  public static final String IDX_EMPLOYEES_CODE = "idx_employees_code";

  /** The index name of the department foreign key of personnel. */
  public static final String IDX_EMPLOYEES_DEPT_ID = "idx_employees_dept_id";

  /** Index name of the personnel's working status. */
  public static final String IDX_EMPLOYEES_STATUS = "idx_employees_status";

  /** Personnel code column name. */
  public static final String COL_EMPLOYEE_CODE = "employee_code";

  /** Full name and last name columns. */
  public static final String COL_FULL_NAME = "full_name";

  /** Work email column name. */
  public static final String COL_WORK_EMAIL = "work_email";

  /** Personnel status column name. */
  public static final String COL_EMPLOYMENT_STATUS = "employment_status";

  /** Salary column name. */
  public static final String COL_SALARY = "salary";

  /** Department foreign key column name. */
  public static final String COL_DEPARTMENT_ID = "department_id";

  /** Customer table name. */
  public static final String TABLE_CUSTOMERS = "customers";

  /** Customer code index name. */
  public static final String IDX_CUSTOMERS_CODE = "idx_customers_code";

  /** Customer department foreign key index name. */
  public static final String IDX_CUSTOMERS_DEPT_ID = "idx_customers_department_id";

  /** Customer code column name. */
  public static final String COL_CUSTOMER_CODE = "customer_code";

  /** Customer classification column name. */
  public static final String COL_TIER = "tier";

  /** Customer intermediate table name - taxonomy label. */
  public static final String TABLE_CUSTOMER_TAGS = "customer_tags";

  /** Customer foreign key column name. */
  public static final String COL_CUSTOMER_ID = "customer_id";

  /** Foreign key column name taxonomy label. */
  public static final String COL_TAG_ID = "tag_id";

  /** Order table name. */
  public static final String TABLE_CUSTOMER_ORDERS = "customer_orders";

  /** Order code index name. */
  public static final String IDX_ORDERS_NUMBER = "idx_orders_number";

  /** Index name of the order's customer foreign key. */
  public static final String IDX_ORDERS_CUSTOMER_ID = "idx_orders_customer_id";

  /** Order status index name. */
  public static final String IDX_ORDERS_STATUS = "idx_orders_status";

  /** Order code column name. */
  public static final String COL_ORDER_NUMBER = "order_number";

  /** Order status column name. */
  public static final String COL_ORDER_STATUS = "order_status";

  /** Discount amount column name. */
  public static final String COL_DISCOUNT_AMOUNT = "discount_amount";

  /** Shipping fee column name. */
  public static final String COL_SHIPPING_FEE = "shipping_fee";

  /** Column name of total payment amount. */
  public static final String COL_TOTAL_AMOUNT = "total_amount";

  /** Order foreign key column name. */
  public static final String COL_ORDER_ID = "order_id";

  /** Name of row detail table. */
  public static final String TABLE_ORDER_ITEMS = "order_items";

  /** Name indexes the product name in the row. */
  public static final String IDX_ORDER_ITEMS_PRODUCT_NAME = "idx_order_items_product_name";

  /** column name name product. */
  public static final String COL_PRODUCT_NAME = "product_name";

  /** column name count. */
  public static final String COL_QUANTITY = "quantity";

  /** Database column name for unit price. */
  public static final String COL_UNIT_PRICE = "unit_price";

  /** Database column name for subtotal amount. */
  public static final String COL_SUB_TOTAL = "sub_total";

  /** Database column name for general description text. */
  public static final String COL_DESCRIPTION = "description";

  /** Database column name for status code. */
  public static final String COL_STATUS = "status";

  /** Entity property name for unit price used in {@code @ComputedField} formulas. */
  public static final String PROP_UNIT_PRICE = "unitPrice";

  /** Entity property name for quantity used in {@code @ComputedField} formulas. */
  public static final String PROP_QUANTITY = "quantity";

  /** Entity property name for subtotal used in {@code @ComputedField} formulas. */
  public static final String PROP_SUB_TOTAL = "subTotal";

  /** Entity property name for items collection used in {@code @ComputedField} formulas. */
  public static final String PROP_ITEMS = "items";

  /** Entity property name for discount amount used in {@code @ComputedField} formulas. */
  public static final String PROP_DISCOUNT_AMOUNT = "discountAmount";

  /** Entity property name for shipping fee used in {@code @ComputedField} formulas. */
  public static final String PROP_SHIPPING_FEE = "shippingFee";
}
