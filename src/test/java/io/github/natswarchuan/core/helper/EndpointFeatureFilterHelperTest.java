package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.EnableNestedSubResource;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link EndpointFeatureFilterHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class EndpointFeatureFilterHelperTest {

  private EndpointFeatureFilterHelper filterHelper;
  private ControllerToApiProperties frameworkProperties;

  @AutoRestController
  interface DefaultAllEnabledController {
    void getPage();
    void delete();
    void navigateSubResources();
  }

  @AutoRestController(disabledEndpoints = {"delete", "batchDelete"})
  interface SpecificDisabledController {
    void getPage();
    void delete();
    void batchDelete();
  }

  @AutoRestController(disabledEndpoints = {"DELETE"})
  interface GroupDisabledController {
    void getPage();
    void delete();
    void batchDelete();
  }

  @AutoRestController(enabledEndpoints = {"READ", "create"})
  interface WhitelistOnlyController {
    void getPage();
    void create();
    void delete();
  }

  @EnableNestedSubResource
  @AutoRestController
  interface SubResourceAnnotatedController {
    void navigateSubResources();
  }

  @AutoRestController(enableNestedSubResources = true)
  interface SubResourceFlagController {
    void navigateSubResources();
  }

  @EnableNestedSubResource
  @AutoRestController(disabledEndpoints = {"navigateSubResources"})
  interface SubResourceExplicitlyDisabledController {
    void navigateSubResources();
  }

  @AutoRestController
  interface WhitelistedEntityController {
    void navigateSubResources();
  }

  @BeforeEach
  void setUp() {
    this.frameworkProperties = new ControllerToApiProperties();
    this.filterHelper = new EndpointFeatureFilterHelper(this.frameworkProperties);
  }

  @Test
  @DisplayName("Default controller should have all endpoints enabled")
  void shouldEnableAllByDefault() throws NoSuchMethodException {
    final Method getPage = DefaultAllEnabledController.class.getMethod("getPage");
    final Method delete = DefaultAllEnabledController.class.getMethod("delete");

    assertThat(filterHelper.isEndpointEnabled(DefaultAllEnabledController.class, getPage)).isTrue();
    assertThat(filterHelper.isEndpointEnabled(DefaultAllEnabledController.class, delete)).isTrue();
  }

  @Test
  @DisplayName("Sub-resource navigation should be disabled by default for 100+ table optimization")
  void shouldDisableSubResourceByDefault() throws NoSuchMethodException {
    final Method navigateSubResources = DefaultAllEnabledController.class.getMethod("navigateSubResources");
    assertThat(filterHelper.isEndpointEnabled(DefaultAllEnabledController.class, navigateSubResources)).isFalse();
  }

  @Test
  @DisplayName("Sub-resource navigation should be enabled when @EnableNestedSubResource is present")
  void shouldEnableSubResourceWhenAnnotated() throws NoSuchMethodException {
    final Method navigateSubResources = SubResourceAnnotatedController.class.getMethod("navigateSubResources");
    assertThat(filterHelper.isEndpointEnabled(SubResourceAnnotatedController.class, navigateSubResources)).isTrue();
  }

  @Test
  @DisplayName("Sub-resource navigation should be enabled when enableNestedSubResources=true")
  void shouldEnableSubResourceWhenFlagged() throws NoSuchMethodException {
    final Method navigateSubResources = SubResourceFlagController.class.getMethod("navigateSubResources");
    assertThat(filterHelper.isEndpointEnabled(SubResourceFlagController.class, navigateSubResources)).isTrue();
  }

  @Test
  @DisplayName("Sub-resource navigation should be enabled when entity is in whitelist property")
  void shouldEnableSubResourceWhenInPropertiesWhitelist() throws NoSuchMethodException {
    frameworkProperties.getSubResource().setEnabledEntities(List.of("WhitelistedEntity"));
    final Method navigateSubResources = WhitelistedEntityController.class.getMethod("navigateSubResources");
    assertThat(filterHelper.isEndpointEnabled(WhitelistedEntityController.class, navigateSubResources)).isTrue();
  }

  @Test
  @DisplayName("Sub-resource navigation should be disabled when explicitly in disabledEndpoints")
  void shouldDisableSubResourceWhenExplicitlyDisabled() throws NoSuchMethodException {
    final Method navigateSubResources = SubResourceExplicitlyDisabledController.class.getMethod("navigateSubResources");
    assertThat(filterHelper.isEndpointEnabled(SubResourceExplicitlyDisabledController.class, navigateSubResources)).isFalse();
  }

  @Test
  @DisplayName("Specific disabled endpoints should be rejected")
  void shouldDisableSpecificEndpoints() throws NoSuchMethodException {
    final Method getPage = SpecificDisabledController.class.getMethod("getPage");
    final Method delete = SpecificDisabledController.class.getMethod("delete");
    final Method batchDelete = SpecificDisabledController.class.getMethod("batchDelete");

    assertThat(filterHelper.isEndpointEnabled(SpecificDisabledController.class, getPage)).isTrue();
    assertThat(filterHelper.isEndpointEnabled(SpecificDisabledController.class, delete)).isFalse();
    assertThat(filterHelper.isEndpointEnabled(SpecificDisabledController.class, batchDelete)).isFalse();
  }

  @Test
  @DisplayName("Category group disabled endpoints should reject all matching methods")
  void shouldDisableCategoryGroup() throws NoSuchMethodException {
    final Method getPage = GroupDisabledController.class.getMethod("getPage");
    final Method delete = GroupDisabledController.class.getMethod("delete");
    final Method batchDelete = GroupDisabledController.class.getMethod("batchDelete");

    assertThat(filterHelper.isEndpointEnabled(GroupDisabledController.class, getPage)).isTrue();
    assertThat(filterHelper.isEndpointEnabled(GroupDisabledController.class, delete)).isFalse();
    assertThat(filterHelper.isEndpointEnabled(GroupDisabledController.class, batchDelete)).isFalse();
  }

  @Test
  @DisplayName("Whitelist controller should only permit explicitly specified methods or groups")
  void shouldPermitOnlyWhitelistedEndpoints() throws NoSuchMethodException {
    final Method getPage = WhitelistOnlyController.class.getMethod("getPage");
    final Method create = WhitelistOnlyController.class.getMethod("create");
    final Method delete = WhitelistOnlyController.class.getMethod("delete");

    assertThat(filterHelper.isEndpointEnabled(WhitelistOnlyController.class, getPage)).isTrue();
    assertThat(filterHelper.isEndpointEnabled(WhitelistOnlyController.class, create)).isTrue();
    assertThat(filterHelper.isEndpointEnabled(WhitelistOnlyController.class, delete)).isFalse();
  }
}
