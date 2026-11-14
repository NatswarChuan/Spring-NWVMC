package io.github.natswarchuan.common.constant;

/**
 * Constants defining Multi-Factor Authentication (MFA / 2FA / NFA) mechanisms.
 *
 * <p>Supports RFC 6238 Time-based One-Time Password (TOTP) and emergency recovery scratch codes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class MfaConstant {

  private MfaConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  // TOTP Configuration defaults
  public static final int TOTP_DIGITS = 6;
  public static final int TOTP_TIME_STEP_SECONDS = 30;
  public static final int TOTP_DEFAULT_WINDOW = 1;
  public static final int DEFAULT_SCRATCH_CODES_COUNT = 8;
  public static final int SCRATCH_CODE_LENGTH = 10;
  public static final int SECRET_KEY_BYTE_LENGTH = 20;

  public static final String DEFAULT_ISSUER = "Spring-NWVMC";
  public static final String HMAC_SHA1_ALGORITHM = "HmacSHA1";
  public static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

  // Framework MFA API endpoints
  public static final String PATH_MFA_BASE = "/api/v1/auth/mfa";
  public static final String PATH_MFA_SETUP = "/api/v1/auth/mfa/setup";
  public static final String PATH_MFA_VERIFY = "/api/v1/auth/mfa/verify";
  public static final String PATH_MFA_VALIDATE = "/api/v1/auth/mfa/validate";
  public static final String PATH_MFA_RECOVERY = "/api/v1/auth/mfa/recovery";

  // MFA Status & Claim keys
  public static final String STATUS_MFA_REQUIRED = "MFA_REQUIRED";
  public static final String STATUS_MFA_VERIFIED = "MFA_VERIFIED";
  public static final String STATUS_MFA_PENDING = "MFA_PENDING";

  public static final String CLAIM_MFA_CHALLENGE = "mfa_challenge";
  public static final String CLAIM_MFA_USER_ID = "mfa_user_id";
  public static final String CLAIM_MFA_TEMP = "mfa_temp";

  // URI schemes
  public static final String OTPAUTH_URI_FORMAT = "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d";
}

