package io.github.natswarchuan.module.studio.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.studio.dto.EjectedCodeBundleDto;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Stage 2 zero-lock-in Code Ejection bundle synthesis in {@link
 * ControllerEjectionHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ControllerEjectionHelperTest {

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void testEjectControllerByNameProducesAllFiveSpringBootArtifacts() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspectorHelper.resolveEntityClassByName("SampleAotEntity"))
        .thenReturn((Class) SampleAotEntity.class);
    when(registryHelper.getRegisteredControllers())
        .thenReturn(Map.of("/api/v1/sample-aots", "SampleAotEntity"));

    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    final EjectedCodeBundleDto bundle = helper.ejectControllerByName("SampleAotEntity");

    assertThat(bundle.getEntityName()).isEqualTo("SampleAotEntity");
    assertThat(bundle.getBasePath()).isEqualTo("/api/v1/sample-aots");
    assertThat(bundle.getPackageName()).isEqualTo(SampleAotEntity.class.getPackage().getName());
    assertThat(bundle.getGeneratedFiles())
        .containsKeys(
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_CONTROLLER_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_SERVICE_IMPL_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_REPOSITORY_FILE,
            "SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE);
    final String dtoSource =
        bundle.getGeneratedFiles().get("SampleAotEntity" + EscapeHatchConstant.SUFFIX_EJECTED_DTO_FILE);
    assertThat(dtoSource).contains(".builder()").contains("fromEntity").contains("toEntity");
  }

  @Test
  public void testEjectControllerRejectsNullBlankAndMissingEntityTarget() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    assertThatThrownBy(() -> helper.ejectControllerByName(null))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.BAD_REQUEST));

    assertThatThrownBy(() -> helper.ejectControllerByName("   "))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.BAD_REQUEST));

    when(introspectorHelper.resolveEntityClassByName("Unknown")).thenReturn(null);
    assertThatThrownBy(() -> helper.ejectControllerByName("Unknown"))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.NOT_FOUND));
  }

  @Test
  public void testResolveRegisteredBasePathFallsBackToPluralKebabCase() {
    final DevStudioRegistryHelper registryHelper = mock(DevStudioRegistryHelper.class);
    final EntityMetadataIntrospectorHelper introspectorHelper =
        mock(EntityMetadataIntrospectorHelper.class);
    when(registryHelper.getRegisteredControllers()).thenReturn(Map.of());
    final ControllerEjectionHelper helper =
        new ControllerEjectionHelper(registryHelper, introspectorHelper);

    assertThat(helper.resolveRegisteredBasePath("Product")).isEqualTo("/api/v1/products");
  }
}
