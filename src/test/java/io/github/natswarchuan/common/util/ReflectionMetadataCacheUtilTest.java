package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
class ReflectionMetadataCacheUtilTest {

  @Test
  void resolveClass_HappyPathAndCachedLookup_ReturnsSameClassInstance() {
    final Class<?> firstLookup = ReflectionMetadataCacheUtil.resolveClass("java.lang.String");
    final Class<?> secondLookup = ReflectionMetadataCacheUtil.resolveClass("java.lang.String");

    assertThat(firstLookup).isEqualTo(String.class).isSameAs(secondLookup);
  }

  @Test
  void resolveClass_GuardClausesAndMissingClass_ReturnsNull() {
    assertThat(ReflectionMetadataCacheUtil.resolveClass(null)).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveClass("io.nonexistent.MissingClass")).isNull();
  }

  @Test
  void resolveMethod_HappyPathAndCachedLookup_ReturnsAccessibleMethod() throws Exception {
    final Method first =
        ReflectionMetadataCacheUtil.resolveMethod(String.class, "substring", int.class, int.class);
    final Method second =
        ReflectionMetadataCacheUtil.resolveMethod(String.class, "substring", int.class, int.class);

    assertThat(first).isNotNull().isSameAs(second);
    assertThat(first.invoke("Spring-NWVMC", 0, 6)).isEqualTo("Spring");
  }

  @Test
  void resolveMethod_GuardClausesAndMissingMethod_ReturnsNull() {
    assertThat(ReflectionMetadataCacheUtil.resolveMethod(null, "length")).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveMethod(String.class, null)).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveMethod(String.class, "unknownMethodName"))
        .isNull();
  }

  @Test
  void resolveConstructor_HappyPathAndCachedLookup_ReturnsConstructor() throws Exception {
    final Constructor<?> first =
        ReflectionMetadataCacheUtil.resolveConstructor(StringBuilder.class, String.class);
    final Constructor<?> second =
        ReflectionMetadataCacheUtil.resolveConstructor(StringBuilder.class, String.class);

    assertThat(first).isNotNull().isSameAs(second);
    final Object instance = first.newInstance("PureJava");
    assertThat(instance.toString()).isEqualTo("PureJava");
  }

  @Test
  void resolveConstructor_GuardClauseAndMissingConstructor_ReturnsNull() {
    assertThat(ReflectionMetadataCacheUtil.resolveConstructor(null)).isNull();
    assertThat(
            ReflectionMetadataCacheUtil.resolveConstructor(
                String.class, Integer.class, Double.class, Boolean.class))
        .isNull();
  }

  @Test
  void resolveAllHierarchyFields_HappyPathAndGuardClause_ReturnsCachedFields() {
    assertThat(ReflectionMetadataCacheUtil.resolveAllHierarchyFields(null)).isEmpty();

    final List<Field> first =
        ReflectionMetadataCacheUtil.resolveAllHierarchyFields(Throwable.class);
    final List<Field> second =
        ReflectionMetadataCacheUtil.resolveAllHierarchyFields(Throwable.class);

    assertThat(first).isNotEmpty().isSameAs(second);
  }

  @Test
  void isInspectableHierarchyClass_ValidatesObjectAndNull() {
    assertThat(ReflectionMetadataCacheUtil.isInspectableHierarchyClass(null)).isFalse();
    assertThat(ReflectionMetadataCacheUtil.isInspectableHierarchyClass(Object.class)).isFalse();
    assertThat(ReflectionMetadataCacheUtil.isInspectableHierarchyClass(String.class)).isTrue();
  }

  @Test
  void buildSignatureKey_DeterministicFormatting() {
    final String key =
        ReflectionMetadataCacheUtil.buildSignatureKey(
            String.class, "indexOf", new Class<?>[] {String.class, int.class});
    assertThat(key).isEqualTo("java.lang.String#indexOf#java.lang.String,int,");
  }

  @Test
  void resolveFieldByName_HappyPathAndGuardClauses_ReturnsCachedField() {
    assertThat(ReflectionMetadataCacheUtil.resolveFieldByName(null, "detailMessage")).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveFieldByName(Throwable.class, null)).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveFieldByName(Throwable.class, "nonExistentField"))
        .isNull();

    final Field first =
        ReflectionMetadataCacheUtil.resolveFieldByName(RuntimeException.class, "detailMessage");
    final Field second =
        ReflectionMetadataCacheUtil.resolveFieldByName(RuntimeException.class, "detailMessage");
    assertThat(first).isNotNull().isSameAs(second);
  }

  @Test
  void resolvePropertyDescriptor_HappyPathAndGuardClauses_ReturnsCachedDescriptor() {
    assertThat(ReflectionMetadataCacheUtil.resolvePropertyDescriptor(null, "message")).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolvePropertyDescriptor(Throwable.class, null))
        .isNull();
    assertThat(
            ReflectionMetadataCacheUtil.resolvePropertyDescriptor(
                Throwable.class, "nonExistentProp"))
        .isNull();

    final java.beans.PropertyDescriptor first =
        ReflectionMetadataCacheUtil.resolvePropertyDescriptor(RuntimeException.class, "message");
    final java.beans.PropertyDescriptor second =
        ReflectionMetadataCacheUtil.resolvePropertyDescriptor(RuntimeException.class, "message");
    assertThat(first).isNotNull().isSameAs(second);
  }

  @Test
  void resolveAllPropertyDescriptors_HappyPathAndGuardClause_ReturnsCachedDescriptors() {
    assertThat(ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(null)).isEmpty();

    final java.util.Collection<java.beans.PropertyDescriptor> first =
        ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(RuntimeException.class);
    final java.util.Collection<java.beans.PropertyDescriptor> second =
        ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(RuntimeException.class);

    assertThat(first).isNotEmpty().isSameAs(second);
  }

  @Test
  void resolveAnnotatedFields_HappyPathAndGuardClauses_ReturnsCachedFields() {
    assertThat(ReflectionMetadataCacheUtil.resolveAnnotatedFields(null, Deprecated.class))
        .isEmpty();
    assertThat(ReflectionMetadataCacheUtil.resolveAnnotatedFields(Throwable.class, null))
        .isEmpty();

    final List<Field> first =
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(Throwable.class, Deprecated.class);
    final List<Field> second =
        ReflectionMetadataCacheUtil.resolveAnnotatedFields(Throwable.class, Deprecated.class);

    assertThat(first).isSameAs(second);
  }

  @Test
  void resolveReadMethodHandle_HappyPathAndGuardClauses_InvokesGetterViaMethodHandle()
      throws Throwable {
    assertThat(ReflectionMetadataCacheUtil.resolveReadMethodHandle(null, "message")).isNull();
    assertThat(ReflectionMetadataCacheUtil.resolveReadMethodHandle(RuntimeException.class, null))
        .isNull();
    assertThat(
            ReflectionMetadataCacheUtil.resolveReadMethodHandle(
                RuntimeException.class, "nonExistentProp"))
        .isNull();

    final java.lang.invoke.MethodHandle first =
        ReflectionMetadataCacheUtil.resolveReadMethodHandle(RuntimeException.class, "message");
    final java.lang.invoke.MethodHandle second =
        ReflectionMetadataCacheUtil.resolveReadMethodHandle(RuntimeException.class, "message");

    assertThat(first).isNotNull().isSameAs(second);
    final RuntimeException sample = new RuntimeException("FastHandleMessage");
    assertThat(first.invoke(sample)).isEqualTo("FastHandleMessage");
  }
}

