package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.bridge.PureJavaSpringBootstrapBridge;
import java.util.Objects;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.ResourceLoaderAware;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Spring {@link ImportBeanDefinitionRegistrar} registering all Spring-NWVMC {@code @AutoComponent},
 * {@code @AutoService}, {@code @AutoConfigurationBean}, and {@code @AutoBean} definitions during
 * the BeanFactory definition phase before host {@code @ConditionalOnMissingBean} evaluations.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class NwvmcBeanDefinitionRegistrar
    implements ImportBeanDefinitionRegistrar, EnvironmentAware, ResourceLoaderAware {

  private Environment environment;
  private ResourceLoader resourceLoader;

  /** {@inheritDoc} */
  @Override
  public void setEnvironment(final Environment environment) {
    this.environment = environment;
  }

  /** {@inheritDoc} */
  @Override
  public void setResourceLoader(final ResourceLoader resourceLoader) {
    this.resourceLoader = resourceLoader;
  }

  /** {@inheritDoc} */
  @Override
  public void registerBeanDefinitions(
      final AnnotationMetadata importingClassMetadata, final BeanDefinitionRegistry registry) {
    if (!isFrameworkEnabled()) {
      return;
    }
    Object applicationContext = null;
    if (this.resourceLoader instanceof ConfigurableApplicationContext) {
      applicationContext = this.resourceLoader;
    }
    PureJavaSpringBootstrapBridge.bootstrapBeanDefinitions(
        this.environment, applicationContext, registry);
  }

  /**
   * Resolves {@code app.framework.enabled} from the bound {@link Environment} (defaults to true).
   *
   * @return {@code true} when auto-configuration registration should proceed
   */
  public boolean isFrameworkEnabled() {
    if (Objects.isNull(this.environment)) {
      return true;
    }
    final String rawFlag =
        this.environment.getProperty(
            CommonConstant.CONFIG_PROP_FRAMEWORK_ENABLED, CommonConstant.STR_TRUE);
    return Boolean.parseBoolean(rawFlag);
  }
}
