package io.github.natswarchuan.core.proxy.util;

import java.io.IOException;

/**
 * Functional callback interface permitting {@link IOException} for top-level streaming actions
 * (avoids nested/inner interfaces inside utility classes).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@FunctionalInterface
public interface ThrowingRunnable {

  /** Executes the streaming I/O action. */
  void run() throws IOException;
}
