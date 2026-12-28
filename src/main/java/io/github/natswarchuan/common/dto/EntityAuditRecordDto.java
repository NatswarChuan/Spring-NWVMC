package io.github.natswarchuan.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object recording a structured enterprise audit event.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Structured audit trail record tracking entity lifecycle mutations")
public class EntityAuditRecordDto {

  @Schema(description = "Simple name of the entity class", example = "CustomerOrder")
  private String entityType;

  @Schema(description = "UUIDv7 or business identifier of the entity", example = "019302cb-8153-705a-8b1b-789a12345678")
  private String entityId;

  @Schema(description = "Action performed (CREATE, UPDATE, DELETE, TRANSITION)", example = "UPDATE")
  private String action;

  @Schema(description = "Username or client identity who initiated the mutation", example = "admin@enterprise.com")
  private String performedBy;

  @Schema(description = "UTC timestamp in ISO-8601 format", example = "2026-11-07T11:00:00Z")
  private String timestamp;

  @Schema(description = "List of individual field mutations captured")
  private List<EntityFieldDiffDto> fieldDiffs;

  @Schema(description = "Owning tenant identifier retained for hard-delete ACL checks", example = "tenant-acme")
  private String tenantId;

  @Schema(description = "Owning principal identifier retained for hard-delete ACL checks", example = "alice@enterprise.com")
  private String ownerId;
}

