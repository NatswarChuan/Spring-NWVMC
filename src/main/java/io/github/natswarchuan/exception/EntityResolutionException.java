package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when an entity class cannot be dynamically resolved from a
 * controller proxy (HTTP 500), surfacing discovered entity names and remediation steps.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-02
 */
@Getter
public class EntityResolutionException extends BaseBusinessException {

  private final String controllerName;

  /**
   * Initializes a new entity resolution exception.
   *
   * @param controllerName name of the controller interface for which entity resolution failed
   */
  public EntityResolutionException(final String controllerName) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        ErrorConstant.ERR_ENTITY_RESOLUTION,
        List.of(controllerName));
    this.controllerName = controllerName;
  }

  /**
   * Initializes a diagnostic entity resolution exception listing discovered JPA entity types and
   * actionable remediation steps.
   *
   * @param controllerName controller interface simple name
   * @param discoveredEntities sorted simple names of registered JPA entities
   */
  public EntityResolutionException(
      final String controllerName, final List<String> discoveredEntities) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        ErrorConstant.ERR_ENTITY_RESOLUTION,
        formatResolutionDetail(controllerName, discoveredEntities));
    this.controllerName = controllerName;
  }

  /**
   * Formats resolution diagnostics appending an {@code @EntityScan} hint when metamodel is empty.
   *
   * @param controllerName controller interface simple name
   * @param discoveredEntities discovered JPA entity names
   * @return actionable error message string
   */
  public static String formatResolutionDetail(
      final String controllerName, final List<String> discoveredEntities) {
    final String base =
        String.format(
            CommonConstant.MSG_ENTITY_RESOLUTION_DETAIL,
            controllerName,
            String.join(CommonConstant.COMMA_SPACE_SEPARATOR, discoveredEntities));
    if (discoveredEntities.isEmpty()) {
      return base + ErrorConstant.MSG_EMPTY_ENTITY_METAMODEL_HINT;
    }
    return base;
  }
}
