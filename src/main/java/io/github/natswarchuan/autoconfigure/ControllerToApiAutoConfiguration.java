package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.util.JavaVersionGuardUtil;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.PureJavaSpringBootstrapBridge;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * Pure Java Auto-Configuration adapter class of Controller-To-API Framework.
 *
 * <p>When packaged as a {@code .jar} library and embedded into any host project,
 * automatically registers all pure Java framework components, services, and configurations
 * into the host runtime context seamlessly while enforcing Java 21+ with zero Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@AutoConfigurationBean
@ImportRuntimeHints(NwvmcRuntimeHintsRegistrar.class)
public class ControllerToApiAutoConfiguration {

  @Resource(name = BridgeConstant.BEAN_INTERNAL_EVENT_LISTENER_PROCESSOR)
  private Object hostEventListenerProcessor;

  /**
   * Constructs the auto-configuration and enforces Java 21+ runtime baseline.
   */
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
   * Initializes and registers all pure Java framework components into the host runtime context.
   */
  @PostConstruct
  public void initializeFramework() {
    PureJavaSpringBootstrapBridge.bootstrap(this.hostEventListenerProcessor);
  }
}
