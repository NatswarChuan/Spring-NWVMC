package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.JavaVersionGuardUtil;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.PureJavaSpringBootstrapBridge;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * Spring Boot auto-configuration adapter of the Spring-NWVMC Enterprise Framework.
 *
 * <p>Ordered before Spring Boot's Jackson, TaskExecution, ErrorMvc, and Security auto-configurations
 * via {@link AutoConfiguration#beforeName()} and imports {@link NwvmcBeanDefinitionRegistrar} so
 * host {@code @ConditionalOnMissingBean} evaluations observe all framework beans cleanly while
 * respecting host overrides.
 *
 * @version 0.1.2
 * @since 2026-11-06
 */
@AutoConfiguration(
    beforeName = {
      BridgeConstant.CLASS_JACKSON_AUTO_CONFIGURATION,
      BridgeConstant.CLASS_AOP_AUTO_CONFIGURATION,
      BridgeConstant.CLASS_TASK_EXECUTION_AUTO_CONFIGURATION,
      BridgeConstant.CLASS_ERROR_MVC_AUTO_CONFIGURATION,
      BridgeConstant.CLASS_SECURITY_AUTO_CONFIGURATION
    })
@ConditionalOnProperty(
    prefix = CommonConstant.CONFIG_PREFIX_FRAMEWORK,
    name = CommonConstant.STR_ENABLED,
    havingValue = CommonConstant.STR_TRUE,
    matchIfMissing = true)
@AutoConfigurationBean
@Import(NwvmcBeanDefinitionRegistrar.class)
@ImportRuntimeHints(NwvmcRuntimeHintsRegistrar.class)
public class ControllerToApiAutoConfiguration {

  @Resource(name = BridgeConstant.BEAN_INTERNAL_EVENT_LISTENER_PROCESSOR)
  private Object hostEventListenerProcessor;

  /** Constructs the auto-configuration and enforces Java 21+ runtime baseline. */
  public ControllerToApiAutoConfiguration() {
    JavaVersionGuardUtil.enforceJava21OrHigher();
  }

  /**
   * Injects the host event listener processor resource for runtime context discovery.
   *
   * @param hostEventListenerProcessor host event listener processor bean
   */
  public void setHostEventListenerProcessor(final Object hostEventListenerProcessor) {
    this.hostEventListenerProcessor = hostEventListenerProcessor;
  }

  /**
   * Ensures idempotent runtime initialization for non-Boot manual contexts where {@link
   * NwvmcBeanDefinitionRegistrar} was not triggered during definition loading.
   */
  @PostConstruct
  public void initializeFramework() {
    PureJavaSpringBootstrapBridge.bootstrap(this.hostEventListenerProcessor);
  }
}
