package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.util.SampleValidProviderController;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.core.customsql.util.CustomSqlMapMaskingUtil;
import io.github.natswarchuan.core.customsql.util.CustomSqlParameterParserUtil;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.common.dto.EntitySecurityMetadataDto;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLSchemaGeneratorHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.storage.util.StorageTenantAclUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for all {@code 0.1.4} Round-05 Local Gate remediation items.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-22
 */
class Release014LocalGateRemediationTest {

  @AfterEach
  void tearDown() {
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("StorageTenantAclUtil rejects cross-tenant parent traversal and backslashes")
  void s3TenantAclRejectsParentTraversal() {
    final FileStorageProperties props = new FileStorageProperties();
    props.setTenantNamespacedKeys(true);
    TenantContextHolder.setTenantId("tenant-a");

    assertThatThrownBy(
            () ->
                StorageTenantAclUtil.assertObjectKeyInTenantNamespace(
                    props, "tenant-a/../tenant-b/secret.pdf"))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                StorageTenantAclUtil.assertObjectKeyInTenantNamespace(
                    props, "tenant-a\\secret.pdf"))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                StorageTenantAclUtil.assertObjectKeyInTenantNamespace(
                    props, "/tenant-a/secret.pdf"))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }

  @Test
  @DisplayName("CustomSqlParameterParserUtil ignores :params inside comments and masks Map keys")
  void customSqlIgnoresCommentParamsAndMasksMapKeys() throws NoSuchMethodException {
    assertThat(CustomSqlMapMaskingUtil.resolveOwningEntityClass(null)).isNull();
    assertThat(
            CustomSqlMapMaskingUtil.resolveOwningEntityClass(
                SampleValidProviderController.class.getMethod("runInlineSql")))
        .isNull();
    assertThat(
            CustomSqlParameterParserUtil.containsNamedParameter(
                "SELECT 1 -- :ignored\n/* :alsoIgnored */", "ignored"))
        .isFalse();
    assertThat(
            CustomSqlParameterParserUtil.containsNamedParameter(
                "SELECT 1 /* :alsoIgnored */ WHERE id = :realId", "alsoIgnored"))
        .isFalse();
    assertThat(
            CustomSqlParameterParserUtil.containsNamedParameter(
                "SELECT 1 WHERE id = :realId", "realId"))
        .isTrue();

    final FieldSecurityMaskingHelper maskingHelper = mock(FieldSecurityMaskingHelper.class);
    when(maskingHelper.canCallerViewField(SampleAotEntity.class, "costPrice")).thenReturn(false);
    when(maskingHelper.canCallerViewField(SampleAotEntity.class, "name")).thenReturn(true);
    final Map<String, Object> row = new HashMap<>();
    row.put("costPrice", 999);
    row.put("name", "Laptop");
    CustomSqlMapMaskingUtil.maskRestrictedMapKeys(maskingHelper, row, SampleAotEntity.class);
    assertThat(row.get("costPrice")).isNull();
    assertThat(row.get("name")).isEqualTo("Laptop");
  }

  @Test
  @DisplayName("GraphQL schema SDL omits unimplemented Mutation root type")
  void graphqlSdlOmitsDeadMutationType() {
    final EntityMetadataIntrospectorHelper introspector =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspector.getAllRegisteredEntities())
        .thenReturn(Map.of("SampleAotEntity", SampleAotEntity.class));
    final DynamicGraphQLSchemaGeneratorHelper generator =
        new DynamicGraphQLSchemaGeneratorHelper(introspector);
    final String sdl = generator.generateSchemaSdl();
    assertThat(sdl).contains("type Query");
    assertThat(sdl).doesNotContain("type Mutation");
  }

  @Test
  @DisplayName("EntitySecurityEvaluatorHelper composes @EntitySecurity with HumanPolicy roles")
  void entitySecurityMergesCoDeclaredHumanPolicy() {
    final HumanPolicyRegistryHelper registry = mock(HumanPolicyRegistryHelper.class);
    when(registry.resolvePolicy(SampleAotEntity.class))
        .thenReturn(
            Optional.of(
                HumanPolicyDefinitionDto.builder()
                    .readRoles(Set.of("ROLE_ANALYST"))
                    .writeRoles(Set.of())
                    .deleteRoles(Set.of("ROLE_SUPER_ADMIN"))
                    .build()));
    final EntitySecurityEvaluatorHelper evaluator = new EntitySecurityEvaluatorHelper(registry);
    final EntitySecurityMetadataDto merged =
        evaluator.computeSecurityMetadata(SampleAotEntity.class);
    assertThat(merged.getReadRoles()).containsExactly("ROLE_ANALYST");
    assertThat(merged.getDeleteRoles()).containsExactly("ROLE_SUPER_ADMIN");
  }

  @Test
  @DisplayName("AutoParamMethodArgumentResolver honors aop.failFastMissingParametersFlag")
  void autoParamResolverHonorsFailFastToggle() {
    assertThat(new AutoParamMethodArgumentResolver().isFailFastMissingParametersFlag()).isFalse();
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getAop().setFailFastMissingParametersFlag(true);
    assertThat(new AutoParamMethodArgumentResolver(props).isFailFastMissingParametersFlag())
        .isTrue();
  }
}
