package io.github.natswarchuan.module.cache.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Top-level stub mimicking a reflective {@code RedisConnectionFactory}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisConnectionFactoryStub {

  private final List<String> publishedMessages = new ArrayList<>();
  private FakeRedisConnectionStub lastConnection;

  /** Returns a recording connection stub capturing Pub/Sub broadcasts. */
  public FakeRedisConnectionStub getConnection() {
    this.lastConnection = new FakeRedisConnectionStub(publishedMessages);
    return lastConnection;
  }

  /** Returns captured Pub/Sub publications in {@code channel->message} format. */
  public List<String> getPublishedMessages() {
    return publishedMessages;
  }

  /** Returns the most recently opened connection stub. */
  public FakeRedisConnectionStub getLastConnection() {
    return lastConnection;
  }
}
