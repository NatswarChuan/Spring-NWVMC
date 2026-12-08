package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.core.annotation.MultiTenant;
import java.util.Objects;

/**
 * Pure stateless helper utilities supporting entity cloning, unique-suffix derivation, and tenant
 * attribute preservation across clones.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class EntityCloneFieldUtil {

  private EntityCloneFieldUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Preserves the active {@link MultiTenant} tenancy attribute across entity cloning so cross-tenant
   * isolation remains intact before {@code prepareAndValidateBeforeCreate} runs.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param source original entity instance
   * @param clone newly cloned entity instance
   */
  public static <E> void preserveMultiTenantValue(
      final Class<E> entityClass, final E source, final E clone) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }
    final String tenantField = multiTenant.tenantField();
    if (!PureJavaBeanAccessorUtil.isReadableProperty(source, tenantField)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isWritableProperty(clone, tenantField)) {
      return;
    }
    final Object tenantValue = PureJavaBeanAccessorUtil.getPropertyValue(source, tenantField);
    if (Objects.nonNull(tenantValue)) {
      PureJavaBeanAccessorUtil.setPropertyValue(clone, tenantField, tenantValue);
    }
  }

  /**
   * Generates a collision-resistant lowercase clone suffix from the random tail segment of a newly
   * minted UUIDv7 identifier.
   *
   * @return 12-character hex suffix string
   */
  public static String generateRandomCloneSuffix() {
    final String rawUuid = UuidUtil.generateUuidV7().toString();
    return rawUuid
        .substring(
            EnterpriseOperationConstant.CLONE_UUID_TAIL_START,
            EnterpriseOperationConstant.CLONE_UUID_TAIL_END)
        .toLowerCase(java.util.Locale.ROOT);
  }
}
