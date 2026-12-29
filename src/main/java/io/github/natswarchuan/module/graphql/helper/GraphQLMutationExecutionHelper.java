package io.github.natswarchuan.module.graphql.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.util.GraphQLOperationArgsUtil;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper;
import java.util.Objects;
import java.util.UUID;

/**
 * Helper executing fail-closed opt-in GraphQL mutations ({@code create*}, {@code update*},
 * {@code delete*}) gated behind {@code app.framework.security.graphql-mutations-enabled=true}
 * with full RBAC/tenant/field-security enforcement.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@AutoComponent
public final class GraphQLMutationExecutionHelper {

  private final GraphQLOperationContextHelper operationContextHelper;
  private final GraphQLSecurityEnforcementHelper securityEnforcementHelper;
  private final ControllerToApiProperties frameworkProperties;
  private final ClusterAndFeatureMetricsHelper metricsHelper;

  /** Backward-compatible 3-arg constructor without optional feature metrics helper. */
  public GraphQLMutationExecutionHelper(
      final GraphQLOperationContextHelper operationContextHelper,
      final GraphQLSecurityEnforcementHelper securityEnforcementHelper,
      final ControllerToApiProperties frameworkProperties) {
    this(operationContextHelper, securityEnforcementHelper, frameworkProperties, null);
  }

  /** Primary DI constructor wiring context, security enforcement, properties, and metrics. */
  public GraphQLMutationExecutionHelper(
      final GraphQLOperationContextHelper operationContextHelper,
      final GraphQLSecurityEnforcementHelper securityEnforcementHelper,
      final ControllerToApiProperties frameworkProperties,
      final ClusterAndFeatureMetricsHelper metricsHelper) {
    this.operationContextHelper = operationContextHelper;
    this.securityEnforcementHelper = securityEnforcementHelper;
    this.frameworkProperties = frameworkProperties;
    this.metricsHelper = metricsHelper;
  }

  /** Returns {@code true} when {@code opName} matches a supported GraphQL mutation prefix. */
  public boolean isMutationOperation(final String opName) {
    if (Objects.isNull(opName)) {
      return false;
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_CREATE)) {
      return true;
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_UPDATE)) {
      return true;
    }
    return opName.startsWith(GraphQLConstant.PREFIX_MUTATION_DELETE);
  }

  /** Dispatches a single GraphQL mutation after verifying opt-in toggle and write permissions. */
  public Object executeMutation(
      final String opName, final String argsString, final String fieldsString) {
    try {
      GraphQLQueryGuardUtil.assertMutationsAllowed(this.frameworkProperties);
      if (Objects.isNull(opName)) {
        throw new AccessDeniedBusinessException(
            GraphQLConstant.KEYWORD_MUTATION,
            CommonConstant.EMPTY_STRING,
            GraphQLConstant.ERR_MUTATIONS_DISABLED);
      }
      if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_CREATE)) {
        final Object out =
            executeCreate(
                opName.substring(GraphQLConstant.PREFIX_MUTATION_CREATE.length()),
                argsString,
                fieldsString);
        recordMetric(GraphQLConstant.PREFIX_MUTATION_CREATE, MetricConstant.OUTCOME_ALLOWED);
        return out;
      }
      if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_UPDATE)) {
        final Object out =
            executeUpdate(
                opName.substring(GraphQLConstant.PREFIX_MUTATION_UPDATE.length()),
                argsString,
                fieldsString);
        recordMetric(GraphQLConstant.PREFIX_MUTATION_UPDATE, MetricConstant.OUTCOME_ALLOWED);
        return out;
      }
      if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_DELETE)) {
        final Object out =
            executeDelete(
                opName.substring(GraphQLConstant.PREFIX_MUTATION_DELETE.length()), argsString);
        recordMetric(GraphQLConstant.PREFIX_MUTATION_DELETE, MetricConstant.OUTCOME_ALLOWED);
        return out;
      }
      throw new AccessDeniedBusinessException(
          GraphQLConstant.KEYWORD_MUTATION, opName, GraphQLConstant.ERR_MUTATIONS_DISABLED);
    } catch (final AccessDeniedBusinessException denied) {
      recordMetric(resolveBoundedMutationLabel(opName), MetricConstant.OUTCOME_DENIED);
      throw denied;
    }
  }

  /** Maps raw caller mutation names onto bounded metric tag labels preventing cardinality spikes. */
  public String resolveBoundedMutationLabel(final String opName) {
    if (Objects.isNull(opName)) {
      return MetricConstant.VALUE_UNKNOWN;
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_CREATE)) {
      return GraphQLConstant.PREFIX_MUTATION_CREATE;
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_UPDATE)) {
      return GraphQLConstant.PREFIX_MUTATION_UPDATE;
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_MUTATION_DELETE)) {
      return GraphQLConstant.PREFIX_MUTATION_DELETE;
    }
    return MetricConstant.VALUE_UNKNOWN;
  }

  /** Records GraphQL mutation metrics when optional {@link #metricsHelper} is wired. */
  public void recordMetric(final String operation, final String outcome) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordGraphQLMutation(operation, outcome);
    }
  }

  /** Executes {@code create<Entity>(input: ...)} enforcing entity write security and masking. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeCreate(
      final String entityName, final String argsString, final String fieldsString) {
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return null;
    }
    securityEnforcementHelper.evaluateWriteAccess(entityClass, CommonConstant.METHOD_CREATE);
    final Object payload = parseInputPayload(argsString, entityClass);
    final Object saved = operationContextHelper.getCrudService().create(entityClass, payload);
    return securityEnforcementHelper.assertAndSanitizeSingleEntity(
        saved, entityClass, operationContextHelper.getProjectionHelper().getCloneSnapshotHelper());
  }

  /** Executes {@code update<Entity>(id: ..., input: ...)} enforcing entity write security. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeUpdate(
      final String entityName, final String argsString, final String fieldsString) {
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return null;
    }
    securityEnforcementHelper.evaluateWriteAccess(entityClass, CommonConstant.METHOD_UPDATE);
    final UUID targetId = GraphQLOperationArgsUtil.extractIdArgument(argsString);
    if (Objects.isNull(targetId)) {
      return null;
    }
    final Object payload = parseInputPayload(argsString, entityClass);
    final Object updated =
        operationContextHelper.getCrudService().update(entityClass, targetId, payload);
    return securityEnforcementHelper.assertAndSanitizeSingleEntity(
        updated, entityClass, operationContextHelper.getProjectionHelper().getCloneSnapshotHelper());
  }

  /** Executes {@code delete<Entity>(id: ...)} enforcing entity delete security. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Boolean executeDelete(final String entityName, final String argsString) {
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return Boolean.FALSE;
    }
    securityEnforcementHelper.evaluateWriteAccess(entityClass, CommonConstant.METHOD_DELETE_BY_ID);
    final UUID targetId = GraphQLOperationArgsUtil.extractIdArgument(argsString);
    if (Objects.isNull(targetId)) {
      return Boolean.FALSE;
    }
    operationContextHelper.getCrudService().deleteById(entityClass, targetId);
    return Boolean.TRUE;
  }

  /** Deserializes inline {@code input: { ... }} JSON payload onto {@code entityClass}. */
  public <T> T parseInputPayload(final String argsString, final Class<T> entityClass) {
    if (Objects.isNull(argsString)) {
      throw new InvalidParameterException(GraphQLConstant.ARG_INPUT, CommonConstant.EMPTY_STRING);
    }
    final int idx = argsString.indexOf(GraphQLConstant.CHAR_OPEN_BRACE);
    if (idx < CommonConstant.ZERO) {
      throw new InvalidParameterException(GraphQLConstant.ARG_INPUT, argsString);
    }
    final int endIdx = argsString.lastIndexOf(GraphQLConstant.CHAR_CLOSE_BRACE);
    if (endIdx <= idx) {
      throw new InvalidParameterException(GraphQLConstant.ARG_INPUT, argsString);
    }
    final String json = argsString.substring(idx, endIdx + CommonConstant.ONE);
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      return mapper.readValue(json, entityClass);
    } catch (final Exception ex) {
      throw new InvalidParameterException(
          GraphQLConstant.ARG_INPUT,
          io.github.natswarchuan.common.constant.ErrorConstant.MSG_INVALID_PARAMETER);
    }
  }
}
