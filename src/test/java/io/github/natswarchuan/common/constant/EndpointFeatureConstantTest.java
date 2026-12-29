package io.github.natswarchuan.common.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.core.helper.EndpointFeatureFilterHelper;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link EndpointFeatureConstant} verifying alignment with {@link AutoApiController}
 * method contracts and legacy aliases.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
class EndpointFeatureConstantTest {

  @Test
  @DisplayName("Should verify EndpointFeatureConstant canonical method and group names")
  void shouldVerifyConstants() {
    assertThat(EndpointFeatureConstant.METHOD_GET_PAGE).isEqualTo("getPage");
    assertThat(EndpointFeatureConstant.METHOD_DELETE).isEqualTo("deleteById");
    assertThat(EndpointFeatureConstant.ALIAS_DELETE).isEqualTo("delete");
    assertThat(EndpointFeatureConstant.METHOD_BATCH_DELETE).isEqualTo("batchDelete");
    assertThat(EndpointFeatureConstant.METHOD_STREAM_EVENTS).isEqualTo("streamEvents");
    assertThat(EndpointFeatureConstant.METHOD_AI_QUERY).isEqualTo("queryAi");
    assertThat(EndpointFeatureConstant.GROUP_READ).isEqualTo("READ");
    assertThat(EndpointFeatureConstant.GROUP_WRITE).isEqualTo("WRITE");
    assertThat(EndpointFeatureConstant.GROUP_DELETE).isEqualTo("DELETE");
    assertThat(EndpointFeatureConstant.GROUP_BATCH).isEqualTo("BATCH");
    assertThat(EndpointFeatureConstant.GROUP_ANALYTICS).isEqualTo("ANALYTICS");
    assertThat(EndpointFeatureConstant.GROUP_AI).isEqualTo("AI");
    assertThat(EndpointFeatureConstant.GROUP_STREAM).isEqualTo("STREAM");
  }

  @Test
  @DisplayName("Should classify every public AutoApiController method into at least one group")
  void shouldClassifyAllAutoApiControllerMethods() {
    final EndpointFeatureFilterHelper helper = new EndpointFeatureFilterHelper();
    for (final Method method : AutoApiController.class.getMethods()) {
      if (Object.class.equals(method.getDeclaringClass())) {
        continue;
      }
      if (method.isDefault()) {
        continue;
      }
      assertThat(helper.resolveMethodGroups(method.getName()))
          .as("Method %s on AutoApiController should have a functional group", method.getName())
          .isNotEmpty();
    }
  }

  @Test
  @DisplayName("TanStack codegen token is allowed in typo validator and SecurityConstant.READ_OPERATIONS")
  void shouldAllowTanStackQueryHooksInValidatorAndReadOps() {
    final java.util.Set<String> validTokens =
        io.github.natswarchuan.core.util.ControllerEndpointTypoValidatorUtil.collectKnownTokens();
    assertThat(validTokens).contains(EndpointFeatureConstant.METHOD_GET_SCHEMA_TANSTACK);
    assertThat(SecurityConstant.READ_OPERATIONS).contains(CommonConstant.METHOD_GET_SCHEMA_TANSTACK);
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<EndpointFeatureConstant> constructor =
        EndpointFeatureConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}
