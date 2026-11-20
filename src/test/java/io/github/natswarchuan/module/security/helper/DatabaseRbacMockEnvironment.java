package io.github.natswarchuan.module.security.helper;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.util.SampleRbacPermissionEntity;
import io.github.natswarchuan.module.security.util.SampleRbacPolicyEntity;
import io.github.natswarchuan.module.security.util.SampleRbacRoleEntity;
import io.github.natswarchuan.module.security.util.SampleRbacUserRoleEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.Getter;

/**
 * Reusable mock JPA environment assembling metamodel descriptors, JPQL queries, and live
 * DB RBAC provider components for isolated unit tests.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
public class DatabaseRbacMockEnvironment {

  private final EntityManager entityManager;
  private final Query roleQuery;
  private final Query permissionQuery;
  private final Query userRoleQuery;
  private final Query policyQuery;
  private final ControllerToApiProperties properties;
  private final DatabaseRbacSnapshotLoaderHelper snapshotLoaderHelper;
  private final DynamicDatabaseRbacProviderHelper providerHelper;

  /** Initializes mocked EntityManager metamodel, default rows, and wired DB RBAC helpers. */
  public DatabaseRbacMockEnvironment() {
    this.entityManager = mock(EntityManager.class);
    this.roleQuery = mock(Query.class);
    this.permissionQuery = mock(Query.class);
    this.userRoleQuery = mock(Query.class);
    this.policyQuery = mock(Query.class);
    this.properties = buildEnabledProperties();
    wireMetamodelAndQueries();
    seedDefaultDatabaseRows();
    final DatabaseRbacRowMapperHelper rowMapper = new DatabaseRbacRowMapperHelper();
    this.snapshotLoaderHelper =
        new DatabaseRbacSnapshotLoaderHelper(entityManager, properties, rowMapper);
    this.providerHelper =
        new DynamicDatabaseRbacProviderHelper(
            snapshotLoaderHelper, new DatabaseRbacRuleMatcherHelper());
  }

  /**
   * Builds framework properties with dynamic database RBAC and data masking enabled.
   *
   * @return configured framework properties
   */
  public ControllerToApiProperties buildEnabledProperties() {
    final ControllerToApiProperties config = new ControllerToApiProperties();
    config.getSecurity().setDynamicDatabaseRbacEnabled(true);
    config.getSecurity().setDataMaskingEnabled(true);
    config.getSecurity().setDatabaseRbacCacheTtlSeconds(TestSecurityRbacConstant.RBAC_TEST_CACHE_TTL_SECONDS);
    return config;
  }

  /** Wires mocked JPA metamodel entity types and JPQL query stubs cleanly. */
  public void wireMetamodelAndQueries() {
    final Metamodel metamodel = mock(Metamodel.class);
    when(entityManager.getMetamodel()).thenReturn(metamodel);
    final Set<EntityType<?>> entities = new LinkedHashSet<>();
    entities.add(stubEntityType(SampleRbacRoleEntity.class));
    entities.add(stubEntityType(SampleRbacPermissionEntity.class));
    entities.add(stubEntityType(SampleRbacUserRoleEntity.class));
    entities.add(stubEntityType(SampleRbacPolicyEntity.class));
    when(metamodel.getEntities()).thenReturn(entities);

    stubSelectQuery(SampleRbacRoleEntity.class, roleQuery);
    stubSelectQuery(SampleRbacPermissionEntity.class, permissionQuery);
    stubSelectQuery(SampleRbacUserRoleEntity.class, userRoleQuery);
    stubSelectQuery(SampleRbacPolicyEntity.class, policyQuery);
  }

  /**
   * Creates a Mockito {@link EntityType} stub returning the target entity class.
   *
   * @param entityClass JPA entity class
   * @return stubbed EntityType
   */
  public EntityType<?> stubEntityType(final Class<?> entityClass) {
    final EntityType<?> entityType = mock(EntityType.class);
    doReturn(entityClass).when(entityType).getJavaType();
    return entityType;
  }

  /**
   * Binds expected JPQL select string for a target entity class to its query mock.
   *
   * @param entityClass JPA entity class
   * @param query query mock instance
   */
  public void stubSelectQuery(final Class<?> entityClass, final Query query) {
    final String jpql =
        TestSecurityRbacConstant.JPQL_SELECT_PREFIX
            + entityClass.getSimpleName()
            + DatabaseRbacConstant.JPQL_SELECT_SUFFIX;
    when(entityManager.createQuery(jpql)).thenReturn(query);
  }

  /** Seeds baseline roles, permissions, tenant assignments, and policy rules into query stubs. */
  public void seedDefaultDatabaseRows() {
    final SampleRbacPermissionEntity permDocExport =
        SampleRbacPermissionEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.PERM_DOC_EXPORT)
            .resource(TestSecurityRbacConstant.RESOURCE_DB_PROTECTED)
            .action(DatabaseRbacConstant.ACTION_READ)
            .build();
    final SampleRbacPermissionEntity permSsnUnmask =
        SampleRbacPermissionEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.PERM_PII_SSN_UNMASK)
            .resource(TestSecurityRbacConstant.RESOURCE_DB_PROTECTED)
            .action(DatabaseRbacConstant.ACTION_READ)
            .fieldMasks(TestSecurityRbacConstant.FIELD_SSN)
            .build();
    when(permissionQuery.getResultList()).thenReturn(List.of(permDocExport, permSsnUnmask));

    final SampleRbacRoleEntity financeRole =
        SampleRbacRoleEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .code(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER)
            .name(TestSecurityRbacConstant.ROLE_NAME_FINANCE_MANAGER)
            .permissions(Set.of(permDocExport, permSsnUnmask))
            .build();
    when(roleQuery.getResultList()).thenReturn(List.of(financeRole));
    seedAssignmentsAndPolicies();
  }

  /** Seeds tenant-scoped subject assignments and explicit ALLOW/DENY policy rules. */
  public void seedAssignmentsAndPolicies() {
    final SampleRbacUserRoleEntity aliceAlpha =
        SampleRbacUserRoleEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .username(TestSecurityRbacConstant.SUBJECT_ALICE)
            .roleCodes(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER)
            .tenantId(TestSecurityRbacConstant.TENANT_ALPHA)
            .build();
    final SampleRbacUserRoleEntity aliceBeta =
        SampleRbacUserRoleEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .username(TestSecurityRbacConstant.SUBJECT_ALICE)
            .roleCodes(TestSecurityRbacConstant.ROLE_AUDITOR)
            .tenantId(TestSecurityRbacConstant.TENANT_BETA)
            .build();
    when(userRoleQuery.getResultList()).thenReturn(List.of(aliceAlpha, aliceBeta));

    final SampleRbacPolicyEntity denyPermitAllDelete =
        SampleRbacPolicyEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .resource(SampleDbPermitAllEntity.class.getSimpleName())
            .action(DatabaseRbacConstant.ACTION_DELETE)
            .allowedRoles(TestSecurityRbacConstant.ROLE_USER)
            .effect(DatabaseRbacConstant.EFFECT_DENY)
            .build();
    final SampleRbacPolicyEntity allowFinanceRead =
        SampleRbacPolicyEntity.builder()
            .id(UuidUtil.generateUuidV7())
            .resource(SampleDbProtectedEntity.class.getSimpleName())
            .action(DatabaseRbacConstant.ACTION_READ)
            .allowedRoles(TestSecurityRbacConstant.ROLE_FINANCE_MANAGER)
            .effect(DatabaseRbacConstant.EFFECT_ALLOW)
            .build();
    when(policyQuery.getResultList()).thenReturn(List.of(denyPermitAllDelete, allowFinanceRead));
  }
}
