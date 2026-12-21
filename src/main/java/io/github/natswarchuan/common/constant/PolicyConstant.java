package io.github.natswarchuan.common.constant;

/**
 * Constants defining keywords, configuration properties, and defaults for the
 * Human-Language Declarative Business Policy engine.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public final class PolicyConstant {

  private PolicyConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configuration properties prefix for human-language policies. */
  public static final String PREFIX_HUMAN_POLICIES = "spring-nwvmc.human-policies";

  /** API sub-path for inspecting the human-readable policy summary of an entity. */
  public static final String PATH_POLICY_SUMMARY = "/policy-summary";

  /** Method name for policy summary query. */
  public static final String METHOD_GET_POLICY_SUMMARY = "getPolicySummary";

  /** Keyword pattern for identifying the initial state in human language. */
  public static final String KEYWORD_STARTS_AT = "starts at";

  /** Keyword pattern variant for identifying the initial state. */
  public static final String KEYWORD_STARTS_WITH = "starts with";

  /** Keyword pattern for state transitions beginning. */
  public static final String KEYWORD_FROM = "from";

  /** Keyword pattern for state transition destination. */
  public static final String KEYWORD_CAN_TRANSITION_TO = "can transition to";

  /** Keyword pattern variant for transition destination. */
  public static final String KEYWORD_CAN_MOVE_TO = "can move to";

  /** Keyword pattern variant for transition destination. */
  public static final String KEYWORD_MOVE_TO = "move to";

  /** Keyword pattern for deletable state restrictions. */
  public static final String KEYWORD_ALLOW_DELETION_ONLY = "allow deletion only when";

  /** Keyword pattern variant for deletion restriction. */
  public static final String KEYWORD_CAN_ONLY_BE_DELETED = "can only be deleted when";

  /** Keyword pattern variant for deletion restriction. */
  public static final String KEYWORD_CAN_DELETE_ONLY = "can delete only when";

  /** Keyword pattern for granting read access. */
  public static final String KEYWORD_ALLOW_READ_FOR = "allow read for";

  /** Keyword pattern variant for read access. */
  public static final String KEYWORD_CAN_READ = "can read";

  /** Keyword pattern for granting write access. */
  public static final String KEYWORD_ALLOW_WRITE_FOR = "allow write for";

  /** Keyword pattern variant for write access. */
  public static final String KEYWORD_CAN_WRITE = "can write";

  /** Keyword pattern for granting delete access. */
  public static final String KEYWORD_ALLOW_DELETE_FOR = "allow delete for";

  /** Keyword pattern variant for delete access. */
  public static final String KEYWORD_CAN_DELETE = "can delete";

  /** Keyword pattern for masking field data. */
  public static final String KEYWORD_MASK = "mask";

  /** Keyword pattern for nullifying field data. */
  public static final String KEYWORD_NULLIFY = "nullify";

  /** Keyword pattern for hiding field data. */
  public static final String KEYWORD_HIDE = "hide";

  /** Default mask replacement pattern. */
  public static final String DEFAULT_MASK_PATTERN = "******";

  /** Role prefix identifier for standardizing parsed roles. */
  public static final String ROLE_PREFIX = "ROLE_";

  /** Sentence delimiter regex for splitting natural language statements. */
  public static final String REGEX_SENTENCE_DELIMITER = "[.;]+";

  /** Token delimiter regex for splitting comma, or, and whitespace separated items. */
  public static final String REGEX_TOKEN_DELIMITER = "[,\\s]+|\\s+or\\s+|\\s+and\\s+";

  /** English filler stopword ignored during human-policy role extraction. */
  public static final String STOPWORD_ONLY = "only";

  /** English article stopword ignored during human-policy role extraction. */
  public static final String STOPWORD_THE = "the";

  /** English preposition stopword ignored during human-policy role extraction. */
  public static final String STOPWORD_BY = "by";

  /** English plural noun stopword ignored during human-policy role extraction. */
  public static final String STOPWORD_USERS = "users";
}

