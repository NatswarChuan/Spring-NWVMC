package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.AiConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing Spring AI integration and natural language query processing.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
public class AiEngineProperties {

  /**
   * Master toggle for AI assistant capabilities.
   */
  private boolean enabled = true;

  /**
   * Toggle enabling natural language querying endpoint (POST /api/v1/{entity}/ai-query).
   */
  private boolean naturalLanguageQueryEnabled = true;

  /**
   * Customizable system prompt prefix instructing the AI on database query generation.
   */
  private String systemPromptPrefix = AiConstant.DEFAULT_SYSTEM_PROMPT_PREFIX;
}

