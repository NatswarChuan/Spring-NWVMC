package io.github.natswarchuan.common.constant;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.regex.Pattern;

/**
 * Constants governing Spring AI integration, Natural Language Query capabilities,
 * and real-time Server-Sent Events (SSE) streaming within the enterprise framework.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public final class AiConstant {

  private AiConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Label describing the target entity name for System Context Prompts. */
  public static final String LABEL_ENTITY = "Entity: ";

  /** Label describing the base endpoint path for System Context Prompts. */
  public static final String LABEL_ENDPOINT = "Base Endpoint: ";

  /** Label describing the identifier primary key field. */
  public static final String LABEL_ID_FIELD = "ID Field: ";

  /** Label describing basic scalar fields of the entity. */
  public static final String LABEL_BASIC_FIELDS = "Basic Fields: ";

  /** Label describing eager loaded singular relationships. */
  public static final String LABEL_EAGER_RELATIONS = "Eager Relations: ";

  /** Label describing the supported query filter operators. */
  public static final String LABEL_SUPPORTED_OPERATORS = "Supported Filter Operators: ";

  /** Standard newline delimiter for prompt formatting. */
  public static final String NEWLINE = "\n";

  /** Endpoint path for retrieving the structured AI system context prompt. */
  public static final String PATH_AI_CONTEXT = "/ai-context";

  /** Endpoint path for submitting natural language queries to be translated and executed. */
  public static final String PATH_AI_QUERY = "/ai-query";

  /** Method name in {@code AutoApiController} serving AI context prompt. */
  public static final String METHOD_GET_AI_CONTEXT = "getAiContextPrompt";

  /** Method name in {@code AutoApiController} serving real-time SSE stream. */
  public static final String METHOD_STREAM_EVENTS = "streamEvents";

  /** Method name in {@code AutoApiController} executing natural language AI queries. */
  public static final String METHOD_AI_QUERY = "queryWithNaturalLanguage";

  /** Log operation name for generating AI system context prompt. */
  public static final String OP_AI_CONTEXT = "generateSystemContextPrompt";

  /** Log operation name for generating AI function-calling tool schema. */
  public static final String OP_AI_TOOL_SCHEMA = "generateAiToolSchema";

  /** Log operation name for natural language query translation and execution. */
  public static final String OP_AI_NL_QUERY = "translateNaturalLanguageToQuery";

  /** Default system prompt prefix instructing LLMs on query translation. */
  public static final String DEFAULT_SYSTEM_PROMPT_PREFIX =
      "You are an enterprise AI database query assistant. Map user natural language queries into dynamic filters.";

  /** Maximum allowed character length for natural language AI query prompts preventing ReDoS/DoS. */
  public static final int MAX_PROMPT_LENGTH = 1000;

  /** Bounded Caffeine cache entry limit for compiled AI field regex patterns. */
  public static final long PATTERN_CACHE_MAX_SIZE = 512L;

  /** Error code emitted when natural language AI prompt exceeds {@link #MAX_PROMPT_LENGTH}. */
  public static final String ERR_PROMPT_TOO_LONG = "error.ai.prompt.too.long";

  /** Validation message returned when AI query prompt length exceeds allowed maximum. */
  public static final String MSG_PROMPT_TOO_LONG =
      "Natural language prompt exceeds maximum allowed length of 1000 characters";

  /** Bounded compiled regex cache keyed by expression pattern avoiding per-request compilation. */
  public static final Cache<String, Pattern> AI_PATTERN_CACHE =
      Caffeine.newBuilder().maximumSize(PATTERN_CACHE_MAX_SIZE).build();

  /** Regex word-boundary token preventing substring field-name collisions in AI prompts. */
  public static final String REGEX_WORD_BOUNDARY = "\\b";

  /** Error message emitted when the AI subsystem is disabled via properties. */
  public static final String MSG_AI_DISABLED =
      "AI engine is disabled via app.framework.ai.enabled=false";

  /** Error message emitted when natural language querying is disabled via properties. */
  public static final String MSG_NL_QUERY_DISABLED =
      "Natural language querying is disabled via app.framework.ai.natural-language-query-enabled=false";
}
