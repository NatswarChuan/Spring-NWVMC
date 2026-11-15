package io.github.natswarchuan.module.datasource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.datasource.controller.MultiDatabaseHealthCheckController;
import io.github.natswarchuan.module.datasource.dto.DatabaseClusterMetadataDto;
import io.github.natswarchuan.module.datasource.helper.MultiPlatformDataSourceRegistryHelper;
import io.github.natswarchuan.module.datasource.helper.TenantDatabaseRoutingResolverHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@TargetDatabasePlatform(platform = DatabasePlatformConstant.PLATFORM_POSTGRESQL, cluster = DatabasePlatformConstant.CLUSTER_FINANCE)
public class AnnotatedSampleService {
  @TargetDatabasePlatform(platform = DatabasePlatformConstant.PLATFORM_POSTGRESQL, cluster = DatabasePlatformConstant.CLUSTER_FINANCE)
  public void financeQuery() {
  }
}
