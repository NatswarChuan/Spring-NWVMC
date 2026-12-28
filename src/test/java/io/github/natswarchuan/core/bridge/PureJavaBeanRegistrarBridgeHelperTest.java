package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.JacksonConfig;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.helper.ControllerRateLimitEvaluatorHelper;
import io.github.natswarchuan.core.helper.DeclarativeRateLimiterHelper;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import io.github.natswarchuan.module.webhook.provider.JavaHttpClientWebhookTransportProvider;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;

/**
 * Unit tests for {@link PureJavaBeanRegistrarBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@DisplayName("PureJavaBeanRegistrarBridge Unit Tests")
public class PureJavaBeanRegistrarBridgeHelperTest {

  /**
   * Verifies that entity scan packages registration executes safely on BeanDefinitionRegistry.
   */
  @Test
  @DisplayName("Should register entity scan packages safely")
  public void shouldRegisterEntityScanPackagesSafely() {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    PureJavaBeanRegistrarBridge.registerEntityScanPackages(beanFactory);
    PureJavaBeanRegistrarBridge.registerEntityScanPackages(new Object());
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

    PureJavaBeanRegistrarBridge.bindAndRegisterProperties(context, beanFactory);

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
    final ControllerToApiProperties bound = PureJavaBeanRegistrarBridge.bindPropertiesOrDefault(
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

    PureJavaBeanRegistrarBridge.registerCoreRuntimeSingletons(context, beanFactory);

    assertThat(beanFactory.containsSingleton("frameworkContext")).isTrue();
    assertThat(beanFactory.containsSingleton("messageHelper")).isFalse();
    assertThat(beanFactory.containsSingleton("traceIdFilter")).isTrue();
    assertThat(beanFactory.containsSingleton("traceIdFilterRegistrationBean")).isTrue();
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(beanFactory, MessageHelper.class);
    assertThat(beanFactory.containsBeanDefinition("messageHelper")).isTrue();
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

    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(beanFactory, JacksonConfig.class);

    assertThat(beanFactory.containsBeanDefinition("jacksonConfig")).isTrue();
    assertThat(beanFactory.containsBeanDefinition("objectMapper")).isTrue();

    final Method method = JacksonConfig.class.getMethod("objectMapper");
    final AutoBean autoBean = method.getAnnotation(AutoBean.class);
    final Class<?> resolved = PureJavaBeanRegistrarBridge.resolveAutoBeanTargetClass(method, autoBean);
    assertThat(resolved).isNotNull();
  }

  /**
   * Verifies bean removal, primary flag clearing, and field hierarchy lookup.
   */
  @Test
  @DisplayName("Should remove bean definition and find fields in hierarchy")
  public void shouldRemoveBeanDefinitionAndFindFieldInHierarchy() {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    PureJavaBeanRegistrarBridge.registerClassBeanDefinition(
        beanFactory,
        "sampleBean",
        TraceIdFilter.class
    );
    assertThat(PureJavaBeanRegistrarBridge.isBeanAlreadyPresent(beanFactory, "sampleBean")).isTrue();

    PureJavaBeanRegistrarBridge.clearExistingPrimaryBeansForType(beanFactory, TraceIdFilter.class);
    PureJavaBeanRegistrarBridge.removeBeanDefinitionIfPresent(beanFactory, "sampleBean");
    assertThat(PureJavaBeanRegistrarBridge.isBeanAlreadyPresent(beanFactory, "sampleBean")).isFalse();

    final Field found = PureJavaBeanRegistrarBridge.findFieldInHierarchy(
        DefaultListableBeanFactory.class,
        "allowBeanDefinitionOverriding"
    );
    assertThat(found).isNotNull();
    final Field missing = PureJavaBeanRegistrarBridge.findFieldInHierarchy(
        DefaultListableBeanFactory.class,
        "nonExistentFieldXYZ"
    );
    assertThat(missing).isNull();
  }

  @Test
  @DisplayName(
      "Custom DistributedLock, Idempotency, WebhookTransport, and RateLimiter beans supersede defaults")
  public void customSpiBeansSupersedeDefaultFrameworkImplementations() {
    final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
    beanFactory.registerBeanDefinition(
        "customLockProvider", new RootBeanDefinition(CustomSpiLockProviderStub.class));
    beanFactory.registerBeanDefinition(
        "customIdempotencyProvider", new RootBeanDefinition(CustomSpiIdempotencyProviderStub.class));
    beanFactory.registerBeanDefinition(
        "customWebhookTransportProvider",
        new RootBeanDefinition(CustomSpiWebhookTransportStub.class));
    beanFactory.registerBeanDefinition(
        "customRateLimiterProvider", new RootBeanDefinition(CustomSpiRateLimiterStub.class));

    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(
        beanFactory, DistributedLockManagerHelper.class);
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(
        beanFactory, IdempotencyManagerHelper.class);
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(
        beanFactory, JavaHttpClientWebhookTransportProvider.class);
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(
        beanFactory, DeclarativeRateLimiterHelper.class);
    PureJavaBeanRegistrarBridge.registerSingleFrameworkClass(
        beanFactory, ControllerRateLimitEvaluatorHelper.class);

    assertThat(beanFactory.containsBeanDefinition("distributedLockManagerHelper")).isFalse();
    assertThat(beanFactory.containsBeanDefinition("idempotencyManagerHelper")).isFalse();
    assertThat(beanFactory.containsBeanDefinition("javaHttpClientWebhookTransportProvider"))
        .isFalse();
    assertThat(beanFactory.containsBeanDefinition("declarativeRateLimiterHelper")).isFalse();
    assertThat(beanFactory.getBean(WebhookHttpTransportProvider.class))
        .isInstanceOf(CustomSpiWebhookTransportStub.class);
    assertThat(beanFactory.getBean(RateLimiterProvider.class))
        .isInstanceOf(CustomSpiRateLimiterStub.class);
    assertThat(beanFactory.getBean(ControllerRateLimitEvaluatorHelper.class)).isNotNull();
  }

  @Test
  @DisplayName("Invalid Spring property values fail fast instead of silently swallowing BindException")
  public void invalidEnvironmentPropertyThrowsInvalidConfigurationException() {
    final GenericApplicationContext context = new GenericApplicationContext();
    context.setEnvironment(
        new MockEnvironment().withProperty("app.framework.default-page-size", "not-a-number"));
    context.refresh();

    assertThatThrownBy(
            () ->
                PureJavaBeanRegistrarBridge.bindPropertiesOrDefault(
                    context, "app.framework", ControllerToApiProperties.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("app.framework");
    context.close();
  }
}

