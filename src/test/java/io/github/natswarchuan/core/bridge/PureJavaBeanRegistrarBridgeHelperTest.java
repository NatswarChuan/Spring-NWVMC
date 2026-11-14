package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.config.JacksonConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.filter.TraceIdFilter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.support.GenericApplicationContext;

/**
 * Unit tests for {@link PureJavaBeanRegistrarBridgeHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@DisplayName("PureJavaBeanRegistrarBridgeHelper Unit Tests")
public class PureJavaBeanRegistrarBridgeHelperTest {

  /**
   * Verifies that entity scan packages registration executes safely on BeanDefinitionRegistry.
   */
  @Test
  @DisplayName("Should register entity scan packages safely")
  public void shouldRegisterEntityScanPackagesSafely() {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    PureJavaBeanRegistrarBridgeHelper.registerEntityScanPackages(beanFactory);
    PureJavaBeanRegistrarBridgeHelper.registerEntityScanPackages(new Object());
    assertThat(beanFactory).isNotNull();
  }

  /**
   * Verifies that properties binding and registration populates singletons in BeanFactory.
   */
  @Test
  @DisplayName("Should bind and register framework and storage properties")
  public void shouldBindAndRegisterProperties() {
    final GenericApplicationContext context = new GenericApplicationContext();
    context.refresh();
    final DefaultListableBeanFactory beanFactory = context.getDefaultListableBeanFactory();

    PureJavaBeanRegistrarBridgeHelper.bindAndRegisterProperties(context, beanFactory);

    assertThat(beanFactory.containsSingleton("controllerToApiProperties")).isTrue();
    assertThat(beanFactory.containsSingleton("fileStorageProperties")).isTrue();
    context.close();
  }

  /**
   * Verifies fallback instantiation when Binder fails on a plain object context.
   */
  @Test
  @DisplayName("Should fallback to default constructor when Binder context is invalid")
  public void shouldFallbackToDefaultConstructorWhenBinderFails() {
    final ControllerToApiProperties bound = PureJavaBeanRegistrarBridgeHelper.bindPropertiesOrDefault(
        new Object(),
        "app.framework",
        ControllerToApiProperties.class
    );
    assertThat(bound).isNotNull();
  }

  /**
   * Verifies core runtime singletons registration into BeanFactory.
   */
  @Test
  @DisplayName("Should register core runtime singletons into BeanFactory")
  public void shouldRegisterCoreRuntimeSingletons() {
    final GenericApplicationContext context = new GenericApplicationContext();
    context.refresh();
    final DefaultListableBeanFactory beanFactory = context.getDefaultListableBeanFactory();

    PureJavaBeanRegistrarBridgeHelper.registerCoreRuntimeSingletons(context, beanFactory);

    assertThat(beanFactory.containsSingleton("frameworkContext")).isTrue();
    assertThat(beanFactory.containsSingleton("messageHelper")).isTrue();
    assertThat(beanFactory.containsSingleton("traceIdFilter")).isTrue();
    assertThat(beanFactory.containsSingleton("traceIdFilterRegistrationBean")).isTrue();
    context.close();
  }

  /**
   * Verifies registering a single framework configuration class and its @AutoBean methods.
   *
   * @throws Exception if reflection lookup fails
   */
  @Test
  @DisplayName("Should register configuration class and @AutoBean factory methods")
  public void shouldRegisterConfigurationClassAndAutoBeans() throws Exception {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();

    PureJavaBeanRegistrarBridgeHelper.registerSingleFrameworkClass(beanFactory, JacksonConfig.class);

    assertThat(beanFactory.containsBeanDefinition("jacksonConfig")).isTrue();
    assertThat(beanFactory.containsBeanDefinition("objectMapper")).isTrue();

    final Method method = JacksonConfig.class.getMethod("objectMapper");
    final AutoBean autoBean = method.getAnnotation(AutoBean.class);
    final Class<?> resolved = PureJavaBeanRegistrarBridgeHelper.resolveAutoBeanTargetClass(method, autoBean);
    assertThat(resolved).isNotNull();
  }

  /**
   * Verifies bean removal, primary flag clearing, and field hierarchy lookup.
   */
  @Test
  @DisplayName("Should remove bean definition and find fields in hierarchy")
  public void shouldRemoveBeanDefinitionAndFindFieldInHierarchy() {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    PureJavaBeanRegistrarBridgeHelper.registerClassBeanDefinition(
        beanFactory,
        "sampleBean",
        TraceIdFilter.class
    );
    assertThat(PureJavaBeanRegistrarBridgeHelper.isBeanAlreadyPresent(beanFactory, "sampleBean")).isTrue();

    PureJavaBeanRegistrarBridgeHelper.clearExistingPrimaryBeansForType(beanFactory, TraceIdFilter.class);
    PureJavaBeanRegistrarBridgeHelper.removeBeanDefinitionIfPresent(beanFactory, "sampleBean");
    assertThat(PureJavaBeanRegistrarBridgeHelper.isBeanAlreadyPresent(beanFactory, "sampleBean")).isFalse();

    final Field found = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
        DefaultListableBeanFactory.class,
        "allowBeanDefinitionOverriding"
    );
    assertThat(found).isNotNull();
    final Field missing = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
        DefaultListableBeanFactory.class,
        "nonExistentFieldXYZ"
    );
    assertThat(missing).isNull();
  }
}

