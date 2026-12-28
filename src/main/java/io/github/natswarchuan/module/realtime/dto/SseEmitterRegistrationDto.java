package io.github.natswarchuan.module.realtime.dto;

import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying atomic SSE emitter registration inputs and capacity bounds.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class SseEmitterRegistrationDto {

  /** Channel-keyed emitter registry map. */
  private final ConcurrentMap<String, CopyOnWriteArrayList<Object>> emitterMap;

  /** Pre-resolved tenant-scoped channel key. */
  private final String channelKey;

  /** SSE emitter instance to register. */
  private final Object emitter;

  /** Maximum emitters retained per channel key. */
  private final int maxPerEntity;
}
