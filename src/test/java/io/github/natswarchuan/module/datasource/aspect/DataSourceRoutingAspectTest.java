package io.github.natswarchuan.module.datasource.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DataSourceRoutingAspect} routes both method-level and class-level
 * {@link TargetDataSource} annotations and restores prior thread-local context cleanly.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-25
 */
public class DataSourceRoutingAspectTest {

  @Test
  @DisplayName("Routes method-level @TargetDataSource(REPLICA) and restores PRIMARY afterwards")
  public void shouldRouteMethodDataSourceToReplicaAndRestore() throws Throwable {
    DataSourceContextHolder.clear();
    final DataSourceRoutingAspect aspect = new DataSourceRoutingAspect();
    final TargetDataSource replicaAnnotation = mock(TargetDataSource.class);
    when(replicaAnnotation.value()).thenReturn(DataSourceConstant.DATASOURCE_REPLICA);
    final ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
    when(joinPoint.proceed()).thenAnswer(inv -> DataSourceContextHolder.getDataSourceKey());

    final Object observedKey = aspect.routeDataSource(joinPoint, replicaAnnotation);

    assertThat(observedKey).isEqualTo(DataSourceConstant.DATASOURCE_REPLICA);
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isNull();
    assertThat(DataSourceContextHolder.getDataSourceKey())
        .isEqualTo(DataSourceConstant.DATASOURCE_PRIMARY);
  }

  @Test
  @DisplayName("Routes class-level @TargetDataSource(REPLICA) via routeClassDataSource cleanly")
  public void shouldRouteClassDataSourceToReplicaAndRestore() throws Throwable {
    DataSourceContextHolder.clear();
    final DataSourceRoutingAspect aspect = new DataSourceRoutingAspect();
    final TargetDataSource replicaAnnotation = mock(TargetDataSource.class);
    when(replicaAnnotation.value()).thenReturn(DataSourceConstant.DATASOURCE_REPLICA);
    final ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
    when(joinPoint.proceed()).thenAnswer(inv -> DataSourceContextHolder.getDataSourceKey());

    final Object observedKey = aspect.routeClassDataSource(joinPoint, replicaAnnotation);

    assertThat(observedKey).isEqualTo(DataSourceConstant.DATASOURCE_REPLICA);
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isNull();
    assertThat(DataSourceContextHolder.getDataSourceKey())
        .isEqualTo(DataSourceConstant.DATASOURCE_PRIMARY);
  }
}
