package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a numeric property on a JPA entity computed automatically by the framework
 * during create ({@code POST}), update ({@code PUT/PATCH}), or Upsert operations.
 *
 * <p>Supports common enterprise computation modes:
 * <ul>
 *   <li>{@link EnterpriseOperationConstant#COMPUTE_MULTIPLY}: Multiplies source properties on the same entity
 *       (e.g., {@code subTotal = unitPrice * quantity}).</li>
 *   <li>{@link EnterpriseOperationConstant#COMPUTE_SUM_COLLECTION}: Aggregates a numeric field across a child
 *       collection ({@code @OneToMany}), subtracting deductions ({@code subtractField}) and adding surcharges
 *       ({@code addField}) (e.g., {@code totalAmount = sum(items.subTotal) - discountAmount + shippingFee}).</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ComputedField {

  /**
   * Computation operation mode ({@code MULTIPLY} or {@code SUM_COLLECTION}).
   *
   * @return computation operation mode string
   */
  String operation() default EnterpriseOperationConstant.COMPUTE_MULTIPLY;

  /**
   * Names of numeric properties on the same entity multiplied together in {@code MULTIPLY} mode.
   *
   * @return array of source property names
   */
  String[] sourceFields() default {};

  /**
   * Name of the child collection property ({@code @OneToMany}) aggregated in {@code SUM_COLLECTION} mode.
   *
   * @return child collection property name
   */
  String collectionField() default CommonConstant.EMPTY_STRING;

  /**
   * Name of the numeric property on child elements to sum in {@code SUM_COLLECTION} mode.
   *
   * @return child item property name
   */
  String itemField() default CommonConstant.EMPTY_STRING;

  /**
   * Optional deduction property name subtracted from the aggregated sum.
   *
   * @return deduction property name
   */
  String subtractField() default CommonConstant.EMPTY_STRING;

  /**
   * Optional surcharge or fee property name added to the aggregated sum.
   *
   * @return surcharge property name
   */
  String addField() default CommonConstant.EMPTY_STRING;
}
