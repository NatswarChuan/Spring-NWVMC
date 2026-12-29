package io.github.natswarchuan.module.storage.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.SignedDownloadCheckDto;
import io.github.natswarchuan.module.storage.service.FileStorageService;
import io.github.natswarchuan.module.storage.util.LocalStorageSignatureUtil;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;

/**
 * Helper verifying HMAC-SHA256 signed local download requests, checking tenant query-vs-header
 * consistency, recording metrics, and binding verified tenant context for unauthenticated ACL
 * resolution.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@AutoComponent
public final class FileStorageSignedDownloadHelper {

  /** Verifies signature and tenant binding before delegating local download execution. */
  public FileDownloadDto verifyAndDownload(
      final String fileId,
      final SignedDownloadCheckDto rawCheck,
      final io.github.natswarchuan.module.storage.dto.SignedDownloadExecutionContextDto context) {
    final FileStorageProperties storageProps = extractStorageProps(context.getFrameworkProperties());
    final String activeTenant = readBoundTenant();
    final String queryTenant = normalizeTenant(rawCheck.getTenantId());
    assertTenantConsistency(fileId, activeTenant, queryTenant);
    final String effectiveTenant = resolveEffectiveTenant(activeTenant, queryTenant);
    final SignedDownloadCheckDto check = rawCheck.toBuilder().tenantId(effectiveTenant).build();
    verifyWithMetrics(storageProps, fileId, check, context.getMetricsHelper());
    return executeDownloadWithTenantScope(
        fileId, effectiveTenant, activeTenant, context.getStorageService());
  }

  /** Extracts query parameters and HTTP method from a servlet request into a check descriptor. */
  public SignedDownloadCheckDto extractCheckFromRequest(final HttpServletRequest request) {
    if (Objects.isNull(request)) {
      return SignedDownloadCheckDto.builder().build();
    }
    final long expires = parseExpiresEpoch(request.getParameter(StorageConstant.PARAM_EXPIRES));
    final String sig = request.getParameter(StorageConstant.PARAM_SIG);
    final String queryTenant = request.getParameter(StorageConstant.PARAM_TENANT);
    return SignedDownloadCheckDto.builder()
        .tenantId(normalizeTenant(queryTenant))
        .expiresEpochSeconds(expires)
        .signature(sig)
        .httpMethod(request.getMethod())
        .build();
  }

  /** Parses epoch seconds query string safely, returning {@code -1} on invalid syntax. */
  public long parseExpiresEpoch(final String rawExpires) {
    if (Objects.isNull(rawExpires)) {
      return CommonConstant.NEGATIVE_ONE;
    }
    if (rawExpires.isBlank()) {
      return CommonConstant.NEGATIVE_ONE;
    }
    try {
      return Long.parseLong(rawExpires.trim());
    } catch (final NumberFormatException ex) {
      return CommonConstant.NEGATIVE_ONE;
    }
  }

  /** Extracts nested storage properties safely or returns {@code null}. */
  public FileStorageProperties extractStorageProps(final ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return null;
    }
    return props.getStorage();
  }

  /** Reads active bound tenant from {@link TenantContextHolder}, returning empty when unbound. */
  public String readBoundTenant() {
    if (!TenantContextHolder.isTenantBound()) {
      return CommonConstant.EMPTY_STRING;
    }
    return normalizeTenant(TenantContextHolder.getTenantId());
  }

  /** Normalizes nullable tenant values to trimmed strings. */
  public String normalizeTenant(final String rawTenant) {
    if (Objects.isNull(rawTenant)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawTenant.trim();
  }

  /** Rejects requests where authenticated header/JWT tenant conflicts with signed query tenant. */
  public void assertTenantConsistency(
      final String fileId, final String activeTenant, final String queryTenant) {
    if (activeTenant.isEmpty()) {
      return;
    }
    if (queryTenant.isEmpty()) {
      return;
    }
    if (!Objects.equals(activeTenant, queryTenant)) {
      throw new AccessDeniedBusinessException(
          StorageConstant.PROVIDER_LOCAL, fileId, StorageConstant.ERR_SIGNED_URL_INVALID);
    }
  }

  /** Prefers active bound tenant, falling back to signed URL query tenant when unbound. */
  public String resolveEffectiveTenant(final String activeTenant, final String queryTenant) {
    if (!activeTenant.isEmpty()) {
      return activeTenant;
    }
    return queryTenant;
  }

  /** Runs constant-time HMAC verification and emits outcome metrics. */
  public void verifyWithMetrics(
      final FileStorageProperties storageProps,
      final String fileId,
      final SignedDownloadCheckDto check) {
    verifyWithMetrics(storageProps, fileId, check, null);
  }

  /** Runs constant-time HMAC verification and emits outcome metrics. */
  public void verifyWithMetrics(
      final FileStorageProperties storageProps,
      final String fileId,
      final SignedDownloadCheckDto check,
      final ClusterAndFeatureMetricsHelper metricsHelper) {
    try {
      LocalStorageSignatureUtil.verifyOrThrow(storageProps, fileId, check);
      recordMetric(metricsHelper, MetricConstant.OUTCOME_ALLOWED);
    } catch (final BaseBusinessException denied) {
      recordMetric(metricsHelper, MetricConstant.OUTCOME_DENIED);
      throw denied;
    }
  }

  /** Records signed storage verification outcome when metrics helper is present. */
  public void recordMetric(
      final ClusterAndFeatureMetricsHelper metricsHelper, final String outcome) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordSignedStorageVerify(outcome);
    }
  }

  /** Binds verified signed-URL tenant temporarily when caller context is unbound. */
  public FileDownloadDto executeDownloadWithTenantScope(
      final String fileId,
      final String effectiveTenant,
      final String activeTenant,
      final FileStorageService storageService) {
    if (effectiveTenant.isEmpty()) {
      return storageService.downloadFile(fileId);
    }
    if (!activeTenant.isEmpty()) {
      return storageService.downloadFile(fileId);
    }
    TenantContextHolder.setTenantId(effectiveTenant);
    try {
      return storageService.downloadFile(fileId);
    } finally {
      TenantContextHolder.clear();
    }
  }
}
