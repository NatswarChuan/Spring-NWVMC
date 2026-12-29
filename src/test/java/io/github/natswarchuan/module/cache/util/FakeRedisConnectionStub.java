package io.github.natswarchuan.module.cache.util;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Top-level stub mimicking a reflective Redis connection with {@code publish} and {@code close}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisConnectionStub {

  private final List<String> publishedMessages;
  private boolean closed;

  /** Initializes an empty recording Redis connection stub. */
  public FakeRedisConnectionStub(final List<String> publishedMessages) {
    this.publishedMessages = publishedMessages;
  }

  /** Records UTF-8 channel and payload into the shared published messages log. */
  public Long publish(final byte[] channel, final byte[] message) {
    publishedMessages.add(
        new String(channel, StandardCharsets.UTF_8)
            + "->"
            + new String(message, StandardCharsets.UTF_8));
    return 1L;
  }

  /** Marks connection closed. */
  public void close() {
    this.closed = true;
  }

  /** Returns whether {@link #close()} was invoked. */
  public boolean isClosed() {
    return closed;
  }
}
