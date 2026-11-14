package io.github.natswarchuan.module.timetravel.controller;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.helper.EntityTimeTravelReconstructionHelper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for TimeTravelDynamicApiController.
 *
 * @author NatswarChuan
 */
class TimeTravelDynamicApiControllerTest {

  private EntityTimeTravelReconstructionHelper reconstructionHelper;
  private TimeTravelDynamicApiController controller;

  @BeforeEach
  void setUp() {
    reconstructionHelper = new EntityTimeTravelReconstructionHelper();
    controller = new TimeTravelDynamicApiController(reconstructionHelper);
  }

  @Test
  @DisplayName("Should return 200 OK with HistoricalEntitySnapshotDto")
  void testGetHistoricalSnapshot() {
    UUID entityId = UuidUtil.generateUuidV7();
    String asOf = Instant.now().minusSeconds(3600).toString();

    ApiResponse<HistoricalEntitySnapshotDto> response = controller.getHistoricalSnapshot(
        "Order",
        entityId,
        asOf
    );

    Assertions.assertNotNull(response);
    Assertions.assertEquals(CommonConstant.CODE_SUCCESS, response.getCode());
    Assertions.assertNotNull(response.getData());
    Assertions.assertEquals(entityId, response.getData().getEntityId());
    Assertions.assertEquals("Order", response.getData().getEntityName());
  }
}

