package io.github.natswarchuan.module.studio.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import io.github.natswarchuan.module.studio.helper.ControllerEjectionHelper;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying coordinator behavior and Secure-by-Default Studio gating in {@link
 * DevEjectionController}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class DevEjectionControllerTest {

  @Test
  public void testEjectControllerCodeBlocksWhenStudioDisabled() {
    final ControllerEjectionHelper ejectionHelper = mock(ControllerEjectionHelper.class);
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final DevEjectionController controller = new DevEjectionController(ejectionHelper, properties);

    assertThatThrownBy(() -> controller.ejectControllerCode("Product"))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.NOT_FOUND));
    verifyNoInteractions(ejectionHelper);
  }

  @Test
  public void testEjectControllerCodeDelegatesAndPackagesBundleWhenEnabled() {
    final ControllerEjectionHelper ejectionHelper = mock(ControllerEjectionHelper.class);
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    properties.getStudio().setEnabled(true);

    final EjectedCodeBundleDto expected =
        EjectedCodeBundleDto.builder()
            .entityName(EscapeHatchConstant.EXAMPLE_ENTITY_NAME)
            .basePath(EscapeHatchConstant.EXAMPLE_BASE_PATH)
            .packageName(EscapeHatchConstant.EXAMPLE_PACKAGE_NAME)
            .generatedFiles(Map.of("ProductEjectedController.java", "public class ProductEjectedController {}"))
            .build();
    when(ejectionHelper.ejectControllerByName("Product")).thenReturn(expected);

    final DevEjectionController controller = new DevEjectionController(ejectionHelper, properties);
    final ApiResponse<EjectedCodeBundleDto> response = controller.ejectControllerCode("Product");

    assertThat(response.isSuccess()).isTrue();
    assertThat(response.getData()).isEqualTo(expected);
    verify(ejectionHelper).ejectControllerByName("Product");
  }
}
