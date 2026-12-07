package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java utility enforcing stack-trace preservation on server diagnostics and clean wrapper
 * unwrapping / proxy frame sanitization for client-facing error routing.
 *
 * <p>Unwraps reflective {@link InvocationTargetException} and {@link UndeclaredThrowableException}
 * wrappers without losing original root causes, and filters out JDK dynamic proxy and Spring CGLIB
 * frames from diagnostic summaries.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class ExceptionCauseUnwrapperUtil {

  private ExceptionCauseUnwrapperUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Unwraps nested reflective invocation wrapper throwables up to a safe depth bound.
   *
   * @param throwable raw caught throwable (may be wrapped in reflection or proxy containers)
   * @return innermost unwrapped domain or runtime throwable, or original input when unboxed
   */
  public static Throwable unwrapReflectiveWrapper(final Throwable throwable) {
    if (Objects.isNull(throwable)) {
      return null;
    }
    Throwable current = throwable;
    int depth = CommonConstant.ZERO;
    while (depth < ErrorConstant.MAX_CAUSE_UNWRAP_DEPTH) {
      final Throwable nextCause = extractSingleWrapperCause(current);
      if (Objects.isNull(nextCause)) {
        return current;
      }
      current = nextCause;
      depth++;
    }
    return current;
  }

  /**
   * Extracts the wrapped target exception when the given throwable is a reflective wrapper.
   *
   * @param candidate candidate throwable wrapper
   * @return wrapped target throwable, or {@code null} when not a reflective wrapper
   */
  public static Throwable extractSingleWrapperCause(final Throwable candidate) {
    if (candidate instanceof InvocationTargetException invocationEx) {
      return invocationEx.getTargetException();
    }
    if (candidate instanceof UndeclaredThrowableException undeclaredEx) {
      return undeclaredEx.getUndeclaredThrowable();
    }
    if (Objects.isNull(candidate.getCause())) {
      return null;
    }
    final String simpleName = candidate.getClass().getSimpleName();
    if (Objects.equals(simpleName, CommonConstant.STR_SERVLET_EXCEPTION)) {
      return candidate.getCause();
    }
    if (Objects.equals(simpleName, CommonConstant.STR_MULTIPART_EXCEPTION)) {
      return candidate.getCause();
    }
    return null;
  }

  /**
   * Determines whether a stack trace frame originates from JDK proxy, CGLIB, or framework proxy
   * plumbing rather than domain application code.
   *
   * @param frame candidate {@link StackTraceElement}
   * @return {@code true} when the frame belongs to internal proxy or reflection infrastructure
   */
  public static boolean isInternalProxyFrame(final StackTraceElement frame) {
    if (Objects.isNull(frame)) {
      return true;
    }
    final String className = frame.getClassName();
    if (className.startsWith(ErrorConstant.FRAME_PREFIX_JDK_PROXY)) {
      return true;
    }
    if (className.startsWith(ErrorConstant.FRAME_PREFIX_COM_SUN_PROXY)) {
      return true;
    }
    if (className.startsWith(ErrorConstant.FRAME_PREFIX_CONTROLLER_PROXY)) {
      return true;
    }
    if (className.contains(ErrorConstant.FRAME_TOKEN_CGLIB)) {
      return true;
    }
    return className.startsWith(ErrorConstant.FRAME_PREFIX_REFLECT);
  }

  /**
   * Returns a filtered copy of application stack frames excluding synthetic proxy infrastructure.
   *
   * @param throwable exception whose stack trace should be filtered
   * @return ordered list of non-proxy {@link StackTraceElement} frames
   */
  public static List<StackTraceElement> filterApplicationFrames(final Throwable throwable) {
    if (Objects.isNull(throwable)) {
      return Collections.emptyList();
    }
    final List<StackTraceElement> filtered = new ArrayList<>();
    for (final StackTraceElement element : throwable.getStackTrace()) {
      if (!isInternalProxyFrame(element)) {
        filtered.add(element);
      }
    }
    return filtered;
  }

  /**
   * Formats a compact diagnostic string retaining only non-proxy stack frames without mutating
   * the original {@link Throwable} logged by SLF4J on the server.
   *
   * @param throwable source throwable
   * @return readable diagnostic summary excluding internal proxy noise
   */
  public static String formatSanitizedSummary(final Throwable throwable) {
    if (Objects.isNull(throwable)) {
      return CommonConstant.EMPTY_STRING;
    }
    final StringBuilder builder = new StringBuilder(throwable.getClass().getSimpleName());
    final List<StackTraceElement> frames = filterApplicationFrames(throwable);
    for (final StackTraceElement frame : frames) {
      builder.append(ErrorConstant.STACK_FRAME_SEPARATOR).append(frame);
    }
    return builder.toString();
  }
}
