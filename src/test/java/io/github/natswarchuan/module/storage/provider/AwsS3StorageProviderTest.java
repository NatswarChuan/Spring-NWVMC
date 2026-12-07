package io.github.natswarchuan.module.storage.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.bridge.PureJavaWebMvcBootstrapBridge;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import io.github.natswarchuan.module.storage.dto.FileDeleteResultDto;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import io.github.natswarchuan.module.storage.dto.FileMetadataDto;
import io.github.natswarchuan.module.storage.dto.FileUploadRequestDto;
import io.github.natswarchuan.module.storage.dto.FileUploadResultDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlRequestDto;
import io.github.natswarchuan.module.storage.dto.PresignedUrlResponseDto;
import io.github.natswarchuan.module.storage.exception.StorageConfigurationException;
import io.github.natswarchuan.module.storage.exception.StorageException;
import io.github.natswarchuan.module.storage.exception.StorageFileNotFoundException;
import io.github.natswarchuan.module.storage.helper.StorageAwsSigV4Helper;
import io.github.natswarchuan.module.storage.helper.StorageChecksumHelper;
import io.github.natswarchuan.module.storage.helper.StorageMimeTypeHelper;
import io.github.natswarchuan.module.storage.helper.StoragePathSanitizerHelper;
import io.github.natswarchuan.module.storage.helper.StorageProviderResolverHelper;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

/**
 * Integration tests verifying {@link AwsS3StorageProvider} executes real SigV4 signed {@code PUT},
 * {@code GET}, {@code HEAD}, and {@code DELETE} operations and fails fast on HTTP or config errors.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
class AwsS3StorageProviderTest {

  private HttpServer mockS3Server;
  private InMemoryS3MockHandler mockHandler;
  private FileStorageProperties properties;
  private AwsS3StorageProvider provider;

  @BeforeEach
  void setUp() throws Exception {
    mockHandler = new InMemoryS3MockHandler();
    mockS3Server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    mockS3Server.createContext("/", mockHandler);
    mockS3Server.start();

    properties = new FileStorageProperties();
    properties.getS3().setBucketName("test-bucket");
    properties.getS3().setRegion("us-east-1");
    properties.getS3().setAccessKey("AKIAIOSFODNN7EXAMPLE");
    properties.getS3().setSecretKey("wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY");
    properties.getS3().setEndpoint("http://127.0.0.1:" + mockS3Server.getAddress().getPort());
    properties.getS3().setPathStyleAccess(true);

    final StorageChecksumHelper checksumHelper = new StorageChecksumHelper();
    final StoragePathSanitizerHelper pathSanitizerHelper = new StoragePathSanitizerHelper();
    final StorageMimeTypeHelper mimeTypeHelper = new StorageMimeTypeHelper();
    final StorageAwsSigV4Helper sigV4Helper = new StorageAwsSigV4Helper(checksumHelper);

    provider =
        new AwsS3StorageProvider(
            properties, sigV4Helper, checksumHelper, pathSanitizerHelper, mimeTypeHelper);
  }

  @AfterEach
  void tearDown() {
    if (Objects.nonNull(mockS3Server)) {
      mockS3Server.stop(0);
    }
  }

  @Test
  @DisplayName("Full lifecycle (PUT upload, HEAD exists/metadata, GET download, DELETE) works against real HTTP server")
  void testSignedHttpRoundTripLifecycle() {
    final byte[] content = "S3 Object Data".getBytes(StandardCharsets.UTF_8);
    final FileUploadRequestDto requestDto =
        FileUploadRequestDto.builder()
            .originalFileName("report.pdf")
            .contentType("application/pdf")
            .contentBytes(content)
            .sizeBytes(content.length)
            .folderPath("reports/2026")
            .build();

    final FileUploadResultDto result = provider.upload(requestDto);
    assertThat(result.getFileId()).isNotNull();
    assertThat(result.getProvider()).isEqualTo("S3");
    assertThat(result.getStoragePath()).contains("test-bucket/reports/2026");
    assertThat(result.getDownloadUrl()).startsWith("http://127.0.0.1:");
    assertThat(result.getDownloadUrl()).contains("X-Amz-Signature");
    assertThat(mockHandler.getLastMethod()).isEqualTo("PUT");
    assertThat(mockHandler.getLastQuery()).contains("X-Amz-Signature=");

    final String objectKey = result.getFileId();
    assertThat(provider.exists(objectKey)).isTrue();
    assertThat(provider.exists("missing-key")).isFalse();

    final FileMetadataDto metadata = provider.getMetadata(objectKey);
    assertThat(metadata.getSizeBytes()).isEqualTo(content.length);

    final FileDownloadDto downloaded = provider.download(objectKey);
    assertThat(downloaded.getContentBytes()).isEqualTo(content);

    final FileDeleteResultDto deleted = provider.delete(objectKey);
    assertThat(deleted.isDeleted()).isTrue();
    assertThat(provider.exists(objectKey)).isFalse();
    assertThatThrownBy(() -> provider.download(objectKey))
        .isInstanceOf(StorageFileNotFoundException.class);
  }

  @Test
  @DisplayName("upload and download fail fast on HTTP 500 or missing S3 credentials")
  void testFailFastOnHttpErrorAndMissingCredentials() {
    mockHandler.setForcedErrorStatus(500);
    final FileUploadRequestDto requestDto =
        FileUploadRequestDto.builder()
            .originalFileName("report.pdf")
            .contentType("application/pdf")
            .contentBytes("fail".getBytes(StandardCharsets.UTF_8))
            .sizeBytes(4)
            .build();

    assertThatThrownBy(() -> provider.upload(requestDto)).isInstanceOf(StorageException.class);

    properties.getS3().setAccessKey(null);
    assertThatThrownBy(() -> provider.upload(requestDto))
        .isInstanceOf(StorageConfigurationException.class);
    assertThatThrownBy(() -> provider.delete("any"))
        .isInstanceOf(StorageConfigurationException.class);
  }

  @Test
  @DisplayName("generatePresignedUrl should generate authentic S3 SigV4 URL")
  void testGeneratePresignedUrl() {
    final PresignedUrlResponseDto presigned =
        provider.generatePresignedUrl(
            PresignedUrlRequestDto.builder()
                .fileIdentifier("my-object-key.pdf")
                .httpMethod("GET")
                .expirationSeconds(600L)
                .build());

    assertThat(presigned.getPresignedUrl()).contains("test-bucket");
    assertThat(presigned.getPresignedUrl()).contains("X-Amz-Credential");
    assertThat(presigned.getPresignedUrl()).startsWith("http://127.0.0.1:");
  }

  @Test
  @DisplayName("upload with null should throw StorageException")
  void testUploadNullGuard() {
    assertThatThrownBy(() -> provider.upload(null)).isInstanceOf(StorageException.class);
  }

  @Test
  @DisplayName("Default AWS URLs avoid duplicate bucket across path-style and virtual-hosted modes")
  void testDefaultAwsUrlGenerationWithoutDuplicateBucket() {
    properties.getS3().setEndpoint(null);
    properties.getS3().setPathStyleAccess(true);
    final PresignedUrlRequestDto request =
        PresignedUrlRequestDto.builder()
            .fileIdentifier("my-object-key.pdf")
            .httpMethod("GET")
            .expirationSeconds(600L)
            .build();

    final PresignedUrlResponseDto pathStyle = provider.generatePresignedUrl(request);
    assertThat(pathStyle.getPresignedUrl())
        .startsWith("https://s3.us-east-1.amazonaws.com/test-bucket/my-object-key.pdf?");

    properties.getS3().setPathStyleAccess(false);
    final PresignedUrlResponseDto virtualHosted = provider.generatePresignedUrl(request);
    assertThat(virtualHosted.getPresignedUrl())
        .startsWith("https://test-bucket.s3.us-east-1.amazonaws.com/my-object-key.pdf?");

    properties.getS3().setBucketName("   ");
    assertThatThrownBy(() -> provider.generatePresignedUrl(request))
        .isInstanceOf(StorageConfigurationException.class);
  }

  @Test
  @DisplayName("Disabling app.framework.storage.enabled blocks storage controller and resolver")
  void testStorageDisabledKillSwitchEnforced() {
    final FileStorageProperties disabledProps = new FileStorageProperties();
    disabledProps.setEnabled(false);

    final StorageProviderResolverHelper resolver =
        new StorageProviderResolverHelper(disabledProps, null, List.of(provider));
    assertThatThrownBy(resolver::resolveActiveProvider)
        .isInstanceOf(StorageConfigurationException.class);

    final GenericApplicationContext context = new GenericApplicationContext();
    context.registerBean(FileStorageProperties.class, () -> disabledProps);
    context.refresh();
    assertThat(
            PureJavaWebMvcBootstrapBridge.shouldRegisterControllerClass(
                context, FileStorageController.class))
        .isFalse();
    context.close();
  }
}
