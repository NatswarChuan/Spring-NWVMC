package io.github.natswarchuan.core.proxy.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.testapp.controller.CategoryController;
import io.github.natswarchuan.testapp.entity.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying configured {@code base-path-prefix} normalization in {@link
 * DynamicControllerProxyRegistrarHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class DynamicControllerProxyRegistrarBasePathTest {

  @Test
  @DisplayName("resolveControllerBasePath honors configured ControllerToApiProperties.basePathPrefix")
  public void resolveControllerBasePath_CustomPrefix_NormalizesPrefixCleanly() {
    final EntityMetadataIntrospectorHelper introspector =
        mock(EntityMetadataIntrospectorHelper.class);
    final RuntimeContext runtimeContext = mock(RuntimeContext.class);
    final ProxyInvocationDependenciesHelper dependencies =
        mock(ProxyInvocationDependenciesHelper.class);

    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.setBasePathPrefix("api/v2/");
    when(runtimeContext.getBean(ControllerToApiProperties.class)).thenReturn(props);

    final DynamicControllerProxyRegistrarHelper registrar =
        new DynamicControllerProxyRegistrarHelper(introspector, runtimeContext, dependencies);

    assertThat(registrar.resolveControllerBasePath(CategoryController.class, Category.class))
        .isEqualTo("/api/v2/categories");
  }
}
