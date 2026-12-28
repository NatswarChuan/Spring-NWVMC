package io.github.natswarchuan.common.dto;

import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying OpenAPI 3.0 operation synthesis metadata.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class OpenApiOperationRequestDto {

  /** Controller group tag name. */
  private final String tag;

  /** Full normalized endpoint URI path. */
  private final String fullPath;

  /** Target controller method descriptor. */
  private final Method method;

  /** Resolved HTTP method verb. */
  private final String httpVerb;
}
