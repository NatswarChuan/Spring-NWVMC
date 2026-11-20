package io.github.natswarchuan.module.schema.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining log messages for schema and TypeScript generation operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class SchemaLogConstant {

  private SchemaLogConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Log for starting TypeScript definition generation. */
  public static final String LOG_START_GENERATE_TS = "Starting TypeScript definition generation for entity: {}";

  /** Log for finished TypeScript definition generation. */
  public static final String LOG_FINISH_GENERATE_TS = "Finished TypeScript definition generation for entity: {} (length: {} chars)";

  /** Log for starting JSON Schema generation. */
  public static final String LOG_START_GENERATE_JSON = "Starting JSON Schema generation for entity: {}";

  /** Log for finished JSON Schema generation. */
  public static final String LOG_FINISH_GENERATE_JSON = "Finished JSON Schema generation for entity: {} (properties: {})";

  /** Log for starting Zod validation schema generation. */
  public static final String LOG_START_GENERATE_ZOD = "Starting Zod schema generation for entity: {}";

  /** Log for finished Zod validation schema generation. */
  public static final String LOG_FINISH_GENERATE_ZOD = "Finished Zod schema generation for entity: {} (length: {} chars)";

  /** Log for starting typed TypeScript Fetch client generation. */
  public static final String LOG_START_GENERATE_CLIENT = "Starting typed API client generation for entity: {}";

  /** Log for finished typed TypeScript Fetch client generation. */
  public static final String LOG_FINISH_GENERATE_CLIENT = "Finished typed API client generation for entity: {} (length: {} chars)";
}

