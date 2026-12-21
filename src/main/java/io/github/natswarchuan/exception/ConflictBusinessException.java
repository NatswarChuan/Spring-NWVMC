package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.List;
import lombok.Getter;

/**
 * Custom business exception thrown when data uniqueness constraints or concurrency conflicts occur (HTTP 409 Conflict).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
public class ConflictBusinessException extends BaseBusinessException {

  private final String conflictField;

  /**
   * Initializes a new conflict exception.
   *
   * @param conflictField name of the property or unique constraint that conflicted
   * @param detailMessage human-readable description of the conflict cause
   */
  public ConflictBusinessException(final String conflictField, final String detailMessage) {
    super(
        StandardHttpStatus.CONFLICT,
        ErrorConstant.ERR_CONFLICT,
        List.of(conflictField, detailMessage)
    );
    this.conflictField = conflictField;
  }

  /**
   * Initializes a new conflict exception carrying an explicit error code key.
   *
   * @param errorCode localized i18n error code key
   * @param conflictField name of the conflicting header, field, or constraint
   * @param detailMessage human-readable description of the conflict cause
   */
  public ConflictBusinessException(
      final String errorCode, final String conflictField, final String detailMessage) {
    super(StandardHttpStatus.CONFLICT, errorCode, List.of(conflictField, detailMessage));
    this.conflictField = conflictField;
  }
}
