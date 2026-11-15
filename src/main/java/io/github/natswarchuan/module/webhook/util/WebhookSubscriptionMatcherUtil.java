package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java utility matching incoming entity names and event actions against webhook subscription
 * filters.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class WebhookSubscriptionMatcherUtil {

  private WebhookSubscriptionMatcherUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether a subscription entity filter pattern matches the target entity name.
   *
   * @param subscribedEntity registered pattern ({@code "*"} or explicit entity name)
   * @param targetEntity actual target entity name
   * @return {@code true} if the subscription matches
   */
  public static boolean matchesEntity(final String subscribedEntity, final String targetEntity) {
    if (Objects.isNull(subscribedEntity)) {
      return true;
    }
    if (subscribedEntity.equals(CommonConstant.STR_SYMBOL_15)) {
      return true;
    }
    return subscribedEntity.equalsIgnoreCase(targetEntity);
  }

  /**
   * Checks whether the event action is included in the subscription's event list.
   *
   * @param subscribedEvents list of subscribed event actions
   * @param eventAction actual event action string
   * @return {@code true} if matched
   */
  public static boolean matchesEvent(
      final List<String> subscribedEvents, final String eventAction) {
    if (Objects.isNull(subscribedEvents)) {
      return true;
    }
    if (subscribedEvents.isEmpty()) {
      return true;
    }
    for (final String event : subscribedEvents) {
      if (event.equalsIgnoreCase(eventAction)) {
        return true;
      }
    }
    return false;
  }
}

