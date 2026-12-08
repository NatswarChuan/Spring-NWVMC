package io.github.natswarchuan.fixture;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Top-level recording STOMP messaging template stub avoiding inner or anonymous test classes.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public class SampleStep3RecordingStompTemplate {

  public final List<String> destinations = new CopyOnWriteArrayList<>();
  public final List<Object> payloads = new CopyOnWriteArrayList<>();

  /**
   * Reflective target matching Spring {@code SimpMessagingTemplate.convertAndSend(String, Object)}.
   *
   * @param destination target STOMP topic
   * @param payload broadcast payload
   */
  public void convertAndSend(final String destination, final Object payload) {
    destinations.add(destination);
    payloads.add(payload);
  }
}
