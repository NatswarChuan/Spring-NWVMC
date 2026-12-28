package io.github.natswarchuan.core.bridge.dto;

import io.github.natswarchuan.core.annotation.AutoBean;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying {@code @AutoBean} factory {@code RootBeanDefinition} registration inputs.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class AutoBeanFactoryRegistrationDto {

  /** Host BeanDefinitionRegistry instance. */
  private final Object beanFactory;

  /** Configuration bean name owning the factory method. */
  private final String configBeanName;

  /** Declared {@code @AutoBean} factory method. */
  private final Method method;

  /** Annotation metadata from the factory method. */
  private final AutoBean autoBean;

  /** Primary registered bean name. */
  private final String primaryName;

  /** Resolved runtime bean class or interface. */
  private final Class<?> targetBeanClass;
}
