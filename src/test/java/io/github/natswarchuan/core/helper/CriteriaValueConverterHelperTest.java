package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.custom.InvalidParameterException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying criteria value type conversions, temporal parsing, and error guards.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CriteriaValueConverterHelperTest {

  private final CriteriaValueConverterHelper converter = new CriteriaValueConverterHelper();

  @Test
  @DisplayName("Should convert valid string to UUID successfully")
  void testConvertToComparable_UUID() {
    final String uuidStr = "019302cb-8153-705a-8b1b-789a12345678";
    final UUID result = converter.convertToComparable("id", uuidStr, UUID.class);

    assertThat(result).isEqualTo(UUID.fromString(uuidStr));
  }

  @Test
  @DisplayName("Should convert valid numeric strings to BigDecimal, Long, and Integer")
  void testConvertToComparable_NumericTypes() {
    final BigDecimal dec = converter.convertToComparable("price", "99.95", BigDecimal.class);
    final Long lVal = converter.convertToComparable("count", "123456789", Long.class);
    final Integer iVal = converter.convertToComparable("qty", "50", Integer.class);

    assertThat(dec).isEqualByComparingTo(new BigDecimal("99.95"));
    assertThat(lVal).isEqualTo(123456789L);
    assertThat(iVal).isEqualTo(50);
  }

  @Test
  @DisplayName("Should convert boolean string to Boolean")
  void testConvertToComparable_Boolean() {
    final Boolean bTrue = converter.convertToComparable("active", "true", Boolean.class);
    final Boolean bFalse = converter.convertToComparable("active", "false", Boolean.class);

    assertThat(bTrue).isTrue();
    assertThat(bFalse).isFalse();
  }

  @Test
  @DisplayName("Should convert ISO date and datetime strings to LocalDate and LocalDateTime")
  void testConvertToComparable_TemporalTypes() {
    final LocalDate date = converter.convertToComparable("birthDate", "2026-11-07", LocalDate.class);
    final LocalDateTime dateTime = converter.convertToComparable("createdAt", "2026-11-07T10:30:00", LocalDateTime.class);

    assertThat(date).isEqualTo(LocalDate.of(2026, 11, 7));
    assertThat(dateTime).isEqualTo(LocalDateTime.of(2026, 11, 7, 10, 30, 0));
  }

  @Test
  @DisplayName("Should throw InvalidParameterException when parsing malformed value")
  void testConvertToComparable_MalformedValue_ThrowsException() {
    assertThatThrownBy(() -> converter.convertToComparable("price", "not-a-number", BigDecimal.class))
        .isInstanceOf(InvalidParameterException.class);
  }

  @Test
  @DisplayName("Should parse comma-separated string list for IN operator")
  void testParseInValues_SplitsCsvSafely() {
    final List<String> values = converter.convertCsvToComparableList("code", "A, B, C ", String.class);

    assertThat(values).containsExactly("A", "B", "C");
  }
}
