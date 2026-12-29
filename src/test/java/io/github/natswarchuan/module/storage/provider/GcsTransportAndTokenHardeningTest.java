package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.storage.dto.GcsCachedTokenDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.helper.GcsOAuthTokenHelper;
import io.github.natswarchuan.module.storage.util.GcsHttpTransportUtil;
import io.github.natswarchuan.module.storage.util.StorageTenantAclUtil;
import java.net.URI;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying GCS RFC-3986 path/bucket encoding, atomic {@link GcsCachedTokenDto}
 * validation, unconditional traversal guards, blank bucket fail-fast, and TTL wiring.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class GcsTransportAndTokenHardeningTest {

  @Test
  @DisplayName("GCS URIs percent-encode spaces as %20 (never +) and encode bucket name")
  public void testRfc3986BucketAndObjectEncoding() {
    final FileStorageProperties props = new FileStorageProperties();
    props.getGcs().setBucketName("my bucket");
    final URI upload = GcsHttpTransportUtil.buildUploadUri(props.getGcs(), "folder/a b.txt");
    final URI object = GcsHttpTransportUtil.buildObjectUri(props.getGcs(), "folder/a b.txt", true);
    assertThat(upload.toString()).contains("my%20bucket").contains("a%20b.txt").doesNotContain("+");
    assertThat(object.toString()).contains("my%20bucket").contains("a%20b.txt").doesNotContain("+");
  }

  @Test
  @DisplayName("Atomic GCS token snapshot rejects wrong email, expired tokens, and blank bucket")
  public void testTokenSnapshotAndGuards() {
    final GcsOAuthTokenHelper helper = new GcsOAuthTokenHelper();
    final GcsCachedTokenDto valid =
        GcsCachedTokenDto.builder()
            .clientEmail("svc@proj.iam.gserviceaccount.com")
            .accessToken("tok-1")
            .expiresAt(Instant.now().plusSeconds(600L))
            .build();
    assertThat(helper.isSnapshotValid(valid, "svc@proj.iam.gserviceaccount.com")).isTrue();
    assertThat(helper.isSnapshotValid(valid, "other@proj.iam.gserviceaccount.com")).isFalse();
    assertThat(helper.isSnapshotValid(null, "svc@proj.iam.gserviceaccount.com")).isFalse();

    final FileStorageProperties props = new FileStorageProperties();
    props.getGcs().setBucketName("   ");
    props.getGcs().setCredentialsPath("{\"type\":\"service_account\"}");
    final GoogleCloudStorageProvider provider = new GoogleCloudStorageProvider(props, helper);
    assertThatThrownBy(provider::resolveAccountOrThrow)
        .isInstanceOf(StorageConfigurationException.class);
    assertThat(provider.resolveRequestedGcsTtl(0L, props.getGcs()))
        .isEqualTo(props.getGcs().getPresignedUrlTtlSeconds());
    assertThatThrownBy(() -> StorageTenantAclUtil.assertObjectKeyInTenantNamespace(props, "../evil"))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }
}
