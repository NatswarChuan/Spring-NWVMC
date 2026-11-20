package io.github.natswarchuan.module.schema.constant;

/**
 * Constants supporting Stage 4 Zod validation schema and typed Fetch client unit tests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class ZodAndClientTestConstant {

  private ZodAndClientTestConstant() {
    throw new UnsupportedOperationException("Utility constant class");
  }

  /** Sample minimum string length validation boundary. */
  public static final int CODE_MIN_LENGTH = 3;

  /** Sample maximum string length validation boundary. */
  public static final int CODE_MAX_LENGTH = 50;

  /** Sample minimum numeric priority validation boundary. */
  public static final long PRIORITY_MIN = 1L;

  /** Sample maximum numeric priority validation boundary. */
  public static final long PRIORITY_MAX = 100L;

  /** Expected field schema snippet for email validation. */
  public static final String EXPECTED_ZOD_EMAIL =
      "email: z.string().min(1).email().size".replace(".size", "");

  /** Expected Zod schema export declaration. */
  public static final String EXPECTED_ZOD_EXPORT = "export const SampleZodEntitySchema = z.object({";

  /** Expected inferred TypeScript type declaration. */
  public static final String EXPECTED_ZOD_TYPE =
      "export type SampleZodEntityInput = z.infer<typeof SampleZodEntitySchema>;";

  /** Expected Zod field line for bounded string code. */
  public static final String EXPECTED_ZOD_CODE = "code: z.string().min(1).min(3).max(50),";

  /** Expected Zod field line for email string. */
  public static final String EXPECTED_ZOD_EMAIL_LINE = "email: z.string().min(1).email(),";

  /** Expected Zod field line for UUID optional primary key. */
  public static final String EXPECTED_ZOD_ID_LINE = "id: z.string().uuid().optional(),";

  /** Expected Zod field line for positive integer with bounds. */
  public static final String EXPECTED_ZOD_PRIORITY_LINE =
      "priority: z.number().int().positive().min(1).max(100),";

  /** Expected Zod field line for non-negative decimal. */
  public static final String EXPECTED_ZOD_AMOUNT_LINE =
      "amount: z.number().nonnegative().optional(),";

  /** Expected Zod field line for LocalDate field. */
  public static final String EXPECTED_ZOD_DUE_DATE_LINE = "dueDate: z.string().date().optional(),";

  /** Expected Zod field line for Instant datetime field. */
  public static final String EXPECTED_ZOD_CREATED_AT_LINE =
      "createdAt: z.string().datetime().optional(),";

  /** Expected Zod field line for boolean field. */
  public static final String EXPECTED_ZOD_ACTIVE_LINE = "active: z.boolean().optional(),";

  /** Expected Zod field line for collection field. */
  public static final String EXPECTED_ZOD_TAGS_LINE = "tags: z.array(z.unknown()).optional(),";

  /** Expected typed client export symbol. */
  public static final String EXPECTED_CLIENT_EXPORT = "export const SampleZodEntityClient = {";

  /** Expected typed client basePath matching {@code SampleZodEntity}. */
  public static final String EXPECTED_CLIENT_BASE_PATH =
      "basePath: '/api/v1/sample-zods',";

  /** Expected Category REST basePath inside generated client for integration test. */
  public static final String EXPECTED_CATEGORY_CLIENT_EXPORT = "export const CategoryClient = {";

  /** Expected Zod schema export symbol for {@code Category} entity in integration test. */
  public static final String EXPECTED_CATEGORY_ZOD_EXPORT =
      "export const CategorySchema = z.object({";

  /** Expected Zod schema export symbol for {@code SampleStudentEntity}. */
  public static final String EXPECTED_STUDENT_ZOD_EXPORT =
      "export const SampleStudentEntitySchema = z.object({";

  /** Expected typed client export symbol for {@code SampleStudentEntity}. */
  public static final String EXPECTED_STUDENT_CLIENT_EXPORT =
      "export const SampleStudentEntityClient = {";
}
