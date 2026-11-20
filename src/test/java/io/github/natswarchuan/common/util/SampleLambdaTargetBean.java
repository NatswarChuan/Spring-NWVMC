package io.github.natswarchuan.common.util;

import java.util.List;
import java.util.UUID;

/**
 * Standalone top-level test bean fixture verifying {@link MethodHandleCacheUtil} and {@link
 * LambdaAccessorUtil} across String, UUID, primitive, and direct-field accessors.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SampleLambdaTargetBean {

  private UUID id;
  private String name;
  private int quantity;
  private boolean active;
  private String internalFieldOnly;

  /** Initializes empty target fixture. */
  public SampleLambdaTargetBean() {}

  /**
   * Initializes target fixture with full identifier and name.
   *
   * @param id entity identifier
   * @param name display label
   */
  public SampleLambdaTargetBean(final UUID id, final String name) {
    this.id = id;
    this.name = name;
  }

  /**
   * Returns entity identifier.
   *
   * @return identifier UUID
   */
  public UUID getId() {
    return this.id;
  }

  /**
   * Assigns entity identifier.
   *
   * @param id identifier UUID
   */
  public void setId(final UUID id) {
    this.id = id;
  }

  /**
   * Returns bean display name.
   *
   * @return display name
   */
  public String getName() {
    return this.name;
  }

  /**
   * Assigns bean display name.
   *
   * @param name display name
   */
  public void setName(final String name) {
    this.name = name;
  }

  /**
   * Returns primitive integer quantity.
   *
   * @return quantity count
   */
  public int getQuantity() {
    return this.quantity;
  }

  /**
   * Assigns primitive integer quantity.
   *
   * @param quantity quantity count
   */
  public void setQuantity(final int quantity) {
    this.quantity = quantity;
  }

  /**
   * Returns boolean activation status via JavaBean {@code isActive} convention.
   *
   * @return {@code true} when active
   */
  public boolean isActive() {
    return this.active;
  }

  /**
   * Assigns boolean activation status.
   *
   * @param active activation flag
   */
  public void setActive(final boolean active) {
    this.active = active;
  }

  /**
   * Reads private field value without getter for test assertions.
   *
   * @return internal field value
   */
  public String readInternalFieldOnlyForAssertion() {
    return this.internalFieldOnly;
  }

  /**
   * Concatenates prefix with bean name for MethodHandle dispatch tests.
   *
   * @param prefix label prefix
   * @return formatted label
   */
  public String formatLabel(final String prefix) {
    return prefix + this.name;
  }

  /**
   * Collects varargs string values into an immutable list for fixed-arity {@link
   * java.lang.invoke.MethodHandle} spreader regression testing.
   *
   * @param tags varargs string values
   * @return immutable list containing all supplied tag arguments
   */
  public List<String> collectVarargsTags(final String... tags) {
    return List.of(tags);
  }
}
