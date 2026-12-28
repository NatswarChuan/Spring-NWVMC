package io.github.natswarchuan.common.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.helper.MessageHelper;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying propagated virtual-thread context, HTTP rate-limit response inputs,
 * locale proxy calls, and reflective message-source lookup descriptors.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class RuntimeDispatchContextDto {

  /** Runnable task executed inside propagated context. */
  private final Runnable runnable;

  /** Captured SLF4J MDC map. */
  private final Map<String, String> mdcContext;

  /** Captured Spring Security context. */
  private final Object securityContext;

  /** Captured multi-tenant identifier. */
  private final String tenantId;

  /** Captured datasource routing key. */
  private final String dataSourceKey;

  /** Jackson ObjectMapper for response serialization. */
  private final ObjectMapper objectMapper;

  /** Active i18n message helper. */
  private final MessageHelper messageHelper;

  /** Current HTTP request wrapper. */
  private final DynamicHttpRequest request;

  /** Current HTTP response wrapper. */
  private final DynamicHttpResponse response;

  /** Active request rate-limit ceiling. */
  private final int limit;

  /** Target delegate object (message source or locale resolver). */
  private final Object target;

  /** Dynamic proxy instance. */
  private final Object proxy;

  /** Invoked Java method descriptor. */
  private final Method method;

  /** Raw invocation argument array. */
  private final Object[] args;

  /** Message bundle key code. */
  private final String messageCode;

  /** Message format arguments. */
  private final String[] messageArgs;

  /** Target locale descriptor. */
  private final Locale locale;
}
