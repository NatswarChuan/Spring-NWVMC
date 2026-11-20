package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflective HTTP cookie extraction utility for reading locale preference cookies from
 * servlet requests or raw {@code Cookie} headers without compile-time servlet dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class LocaleCookieUtil {

  private LocaleCookieUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts a cookie value by checking native servlet cookies first and then the HTTP {@code
   * Cookie} header.
   *
   * @param request active HTTP request abstraction
   * @param cookieName target cookie name
   * @return trimmed cookie value or null
   */
  public static String extractCookieValue(
      final DynamicHttpRequest request, final String cookieName) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String nativeValue = extractNativeCookieValue(request.getNativeRequest(), cookieName);
    if (Objects.nonNull(nativeValue)) {
      return nativeValue;
    }
    return parseCookieHeader(request.getHeader(I18nContextConstant.HEADER_COOKIE), cookieName);
  }

  /**
   * Extracts a cookie value reflectively from a servlet request's {@code getCookies()} array.
   *
   * @param nativeRequest raw servlet request
   * @param cookieName target cookie name
   * @return cookie value or null
   */
  public static String extractNativeCookieValue(
      final Object nativeRequest, final String cookieName) {
    if (Objects.isNull(nativeRequest)) {
      return null;
    }
    if (Objects.isNull(cookieName)) {
      return null;
    }
    try {
      final Method cookiesMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              nativeRequest.getClass(), I18nContextConstant.METHOD_GET_COOKIES);
      if (Objects.isNull(cookiesMethod)) {
        return null;
      }
      final Object result = cookiesMethod.invoke(nativeRequest);
      if (!(result instanceof Object[] cookies)) {
        return null;
      }
      return findNamedCookieValue(cookies, cookieName);
    } catch (final Exception ex) {
      log.debug(I18nContextConstant.LOG_COOKIE_EXTRACT_FAILED, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Scans an array of servlet Cookie objects using cached reflective accessors.
   *
   * @param cookies servlet cookie objects
   * @param targetName desired cookie name
   * @return matching cookie value or null
   */
  public static String findNamedCookieValue(final Object[] cookies, final String targetName) {
    for (final Object cookie : cookies) {
      if (Objects.isNull(cookie)) {
        continue;
      }
      final String value = readCookieIfMatched(cookie, targetName);
      if (Objects.nonNull(value)) {
        return value;
      }
    }
    return null;
  }

  /**
   * Reads a single cookie's value reflectively when its name matches the expected cookie key.
   *
   * @param cookie servlet Cookie instance
   * @param targetName expected cookie name
   * @return cookie value or null
   */
  public static String readCookieIfMatched(final Object cookie, final String targetName) {
    try {
      final Method nameMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              cookie.getClass(), I18nContextConstant.METHOD_GET_NAME);
      if (Objects.isNull(nameMethod)) {
        return null;
      }
      final Object nameObj = nameMethod.invoke(cookie);
      if (Objects.isNull(nameObj)) {
        return null;
      }
      if (!targetName.equals(nameObj.toString())) {
        return null;
      }
      final Method valueMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              cookie.getClass(), I18nContextConstant.METHOD_GET_VALUE);
      if (Objects.isNull(valueMethod)) {
        return null;
      }
      final Object valObj = valueMethod.invoke(cookie);
      if (Objects.nonNull(valObj)) {
        return valObj.toString();
      }
    } catch (final Exception ex) {
      log.debug(I18nContextConstant.LOG_COOKIE_EXTRACT_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Parses raw HTTP {@code Cookie} header text to locate a named cookie value.
   *
   * @param cookieHeader raw {@code Cookie} header value
   * @param cookieName expected cookie name
   * @return matching trimmed value or null
   */
  public static String parseCookieHeader(final String cookieHeader, final String cookieName) {
    if (Objects.isNull(cookieHeader)) {
      return null;
    }
    if (cookieHeader.isBlank()) {
      return null;
    }
    final String[] pairs = cookieHeader.split(I18nContextConstant.COOKIE_DELIMITER);
    for (final String pair : pairs) {
      final String matched = extractPairValue(pair, cookieName);
      if (Objects.nonNull(matched)) {
        return matched;
      }
    }
    return null;
  }

  /**
   * Splits a single {@code key=value} cookie segment and returns the value when key matches.
   *
   * @param rawPair raw cookie pair segment
   * @param cookieName expected cookie name
   * @return trimmed cookie value or null
   */
  public static String extractPairValue(final String rawPair, final String cookieName) {
    if (Objects.isNull(rawPair)) {
      return null;
    }
    final int eqIdx = rawPair.indexOf(I18nContextConstant.EQUALS_DELIMITER);
    if (eqIdx <= CommonConstant.ZERO) {
      return null;
    }
    final String key = rawPair.substring(CommonConstant.ZERO, eqIdx).trim();
    if (!cookieName.equals(key)) {
      return null;
    }
    return rawPair.substring(eqIdx + CommonConstant.ONE).trim();
  }
}

