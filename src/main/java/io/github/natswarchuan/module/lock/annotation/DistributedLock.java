package io.github.natswarchuan.module.lock.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation coordinating distributed lock acquisition across cluster nodes.
 *
 * <p>Protects critical business transactions (e.g. inventory decrements, account balance transfers,
 * loan underwriting disbursements) against concurrent race conditions across multiple server instances.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DistributedLock {

  /**
   * The lock key expression or literal name. Supports SpEL expressions (e.g. {@code "'ORDER_' + #orderId"}).
   *
   * @return unique lock identifier expression
   */
  String key() default CommonConstant.EMPTY_STRING;

  /**
   * Maximum time in milliseconds to wait trying to acquire the lock.
   *
   * @return wait timeout in milliseconds
   */
  long waitTimeMs() default DistributedLockConstant.DEFAULT_WAIT_TIME_MS;

  /**
   * Maximum lease duration in milliseconds before the lock automatically expires.
   *
   * @return lease timeout in milliseconds
   */
  long leaseTimeMs() default DistributedLockConstant.DEFAULT_LEASE_TIME_MS;
}

