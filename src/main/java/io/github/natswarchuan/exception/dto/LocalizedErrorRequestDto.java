package io.github.natswarchuan.exception.dto;

import io.github.natswarchuan.common.helper.MessageHelper;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating HTTP status, error code, and fallback text for localized errors.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class LocalizedErrorRequestDto {

  /** Active i18n message helper. */
  private final MessageHelper messageHelper;

  /** Resolved HTTP status code. */
  private final int statusCode;

  /** Standardized business error code and i18n key. */
  private final String errorCode;

  /** Fallback message used when translation is absent. */
  private final String fallbackMessage;
}
