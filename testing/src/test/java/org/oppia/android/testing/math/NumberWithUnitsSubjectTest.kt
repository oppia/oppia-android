package org.oppia.android.testing.math

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4
import org.oppia.android.app.model.Fraction
import org.oppia.android.app.model.NumberUnitExpression
import org.oppia.android.app.model.NumberUnitExpression.SiPrefix
import org.oppia.android.app.model.NumberUnitExpression.Unit
import org.oppia.android.app.model.NumberWithUnitsExpression
import org.oppia.android.app.model.PrefixValueExpression
import org.oppia.android.app.model.PrefixValueSuffixExpression
import org.oppia.android.app.model.ValueSuffixExpression
import org.oppia.android.testing.math.NumberWithUnitsSubject.NumberUnitSubject

/** Tests for [NumberWithUnitsSubject]. */
@RunWith(JUnit4::class)
class NumberWithUnitsSubjectTest {

  @Test
  fun testHasRealValueThat_withRealExpression_returnsMatchingDouble() {
    val expression = createExpressionWithUnits(realValue = 42.5)

    NumberWithUnitsSubject.assertThat(expression)
      .hasRealValueThat()
      .isEqualTo(42.5)
  }

  @Test
  fun testHasRealValueThat_withZeroRealValue_returnsZero() {
    val expression = createExpressionWithUnits(realValue = 0.0)

    NumberWithUnitsSubject.assertThat(expression)
      .hasRealValueThat()
      .isEqualTo(0.0)
  }

  @Test
  fun testHasRealValueThat_withWrongExpectedValue_fails() {
    val expression = createExpressionWithUnits(realValue = 42.5)

    assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression)
        .hasRealValueThat()
        .isEqualTo(10.0)
    }
  }

  @Test
  fun testHasRealValueThat_withFractionExpression_fails() {
    val fraction = Fraction.newBuilder().setNumerator(1).setDenominator(2).build()
    val expression = createExpressionWithUnits(fractionValue = fraction)

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasRealValueThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected number type to be REAL, not: FRACTION"
    )
  }

  @Test
  fun testHasRealValueThat_withUnsetNumberType_fails() {
    val expression = NumberWithUnitsExpression.getDefaultInstance()

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasRealValueThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected number type to be REAL, not: NUMBERTYPE_NOT_SET"
    )
  }

  @Test
  fun testHasFractionValueThat_withFractionExpression_returnsMatchingFraction() {
    val fraction = Fraction.newBuilder()
      .setIsNegative(true)
      .setWholeNumber(1)
      .setNumerator(2)
      .setDenominator(3)
      .build()
    val expression = createExpressionWithUnits(fractionValue = fraction)

    NumberWithUnitsSubject.assertThat(expression).hasFractionValueThat().apply {
      hasNegativePropertyThat().isTrue()
      hasWholeNumberThat().isEqualTo(1)
      hasNumeratorThat().isEqualTo(2)
      hasDenominatorThat().isEqualTo(3)
    }
  }

  @Test
  fun testHasFractionValueThat_withWrongExpectedFraction_fails() {
    val fraction = Fraction.newBuilder().setNumerator(1).setDenominator(2).build()
    val expression = createExpressionWithUnits(fractionValue = fraction)

    assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression)
        .hasFractionValueThat()
        .hasNumeratorThat()
        .isEqualTo(3)
    }
  }

  @Test
  fun testHasFractionValueThat_withRealExpression_fails() {
    val expression = createExpressionWithUnits(realValue = 3.14)

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasFractionValueThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected number type to be FRACTION, not: REAL"
    )
  }

  @Test
  fun testHasFractionValueThat_withUnsetNumberType_fails() {
    val expression = NumberWithUnitsExpression.getDefaultInstance()

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasFractionValueThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected number type to be FRACTION, not: NUMBERTYPE_NOT_SET"
    )
  }

  @Test
  fun testHasUnitCountThat_withPrefixOnlyExpression_returnsPrefixUnitCount() {
    val expression = createExpressionWithUnits(
      realValue = 100.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR))
    )

    NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(1)
  }

  @Test
  fun testHasUnitCountThat_withSuffixOnlyExpression_returnsSuffixUnitCount() {
    val expression = createExpressionWithUnits(
      realValue = 50.0,
      suffixUnits = listOf(createUnit(Unit.NEWTON), createUnit(Unit.METER))
    )

    NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(2)
  }

  @Test
  fun testHasUnitCountThat_withPrefixAndSuffixExpression_returnsCombinedCount() {
    val expression = createExpressionWithUnits(
      realValue = 25.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR)),
      suffixUnits = listOf(createUnit(Unit.GRAM), createUnit(Unit.METER))
    )

    NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(3)
  }

  @Test
  fun testHasUnitCountThat_withEmptyPrefixAndSuffixExpression_returnsZero() {
    val expression = createExpressionWithUnits(
      realValue = 5.0,
      prefixUnits = emptyList(),
      suffixUnits = emptyList()
    )

    NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(0)
  }

  @Test
  fun testHasUnitCountThat_withUnsetExpressionFormat_returnsZero() {
    val expression = createExpressionWithUnits(realValue = 5.0)

    NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(0)
  }

  @Test
  fun testHasUnitCountThat_withWrongExpectedCount_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR))
    )

    assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasUnitCountThat().isEqualTo(2)
    }
  }

  @Test
  fun testHasPrefixThat_withPrefixOnlyExpression_returnsFirstPrefixUnit() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR), createUnit(Unit.CENT))
    )

    NumberWithUnitsSubject.assertThat(expression)
      .hasPrefixThat()
      .hasUnitThat()
      .isEqualTo(Unit.DOLLAR)
  }

  @Test
  fun testHasPrefixThat_withPrefixAndSuffixExpression_returnsPrefixUnit() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.RUPEE)),
      suffixUnits = listOf(createUnit(Unit.GRAM))
    )

    NumberWithUnitsSubject.assertThat(expression)
      .hasPrefixThat()
      .hasUnitThat()
      .isEqualTo(Unit.RUPEE)
  }

  @Test
  fun testHasPrefixThat_withSuffixOnlyExpression_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      suffixUnits = listOf(createUnit(Unit.METER))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasPrefixThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one prefix unit, but found none"
    )
  }

  @Test
  fun testHasPrefixThat_withEmptyPrefixUnits_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = emptyList()
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasPrefixThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one prefix unit, but found none"
    )
  }

  @Test
  fun testHasPrefixThat_withEmptyPrefixAndNonEmptySuffixExpression_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = emptyList(),
      suffixUnits = listOf(createUnit(Unit.METER))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasPrefixThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one prefix unit, but found none"
    )
  }

  @Test
  fun testHasPrefixThat_withEmptyPrefixAndSuffixExpression_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = emptyList(),
      suffixUnits = emptyList()
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasPrefixThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one prefix unit, but found none"
    )
  }

  @Test
  fun testHasPrefixThat_withUnsetExpressionFormat_fails() {
    val expression = createExpressionWithUnits(realValue = 10.0)

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasPrefixThat()
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one prefix unit, but found none"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withValidIndices_returnsMatchingSuffixUnits() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      suffixUnits = listOf(createUnit(Unit.NEWTON), createUnit(Unit.METER))
    )

    NumberWithUnitsSubject.assertThat(expression)
      .hasSuffixWithIndexThat(0)
      .hasUnitThat()
      .isEqualTo(Unit.NEWTON)
    NumberWithUnitsSubject.assertThat(expression)
      .hasSuffixWithIndexThat(1)
      .hasUnitThat()
      .isEqualTo(Unit.METER)
  }

  @Test
  fun testHasSuffixWithIndexThat_withPrefixAndSuffix_returnsMatchingSuffixUnit() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR)),
      suffixUnits = listOf(createUnit(Unit.GRAM))
    )

    NumberWithUnitsSubject.assertThat(expression)
      .hasSuffixWithIndexThat(0)
      .hasUnitThat()
      .isEqualTo(Unit.GRAM)
  }

  @Test
  fun testHasSuffixWithIndexThat_withPrefixOnlyExpression_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(0)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one suffix unit, but found none"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withEmptySuffixUnits_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      suffixUnits = emptyList()
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(0)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one suffix unit, but found none"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withEmptyPrefixAndSuffixExpression_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = emptyList(),
      suffixUnits = emptyList()
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(0)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one suffix unit, but found none"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withUnsetExpressionFormat_fails() {
    val expression = createExpressionWithUnits(realValue = 10.0)

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(0)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected to find at least one suffix unit, but found none"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withNegativeIndex_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      suffixUnits = listOf(createUnit(Unit.METER))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(-1)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected suffix unit index to be non-negative, but was: -1"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withOutOfBoundsIndex_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      suffixUnits = listOf(createUnit(Unit.METER))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(1)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected suffix unit index 1 to be valid for suffix unit count 1"
    )
  }

  @Test
  fun testHasSuffixWithIndexThat_withPrefixAndSuffixOutOfBoundsIndex_fails() {
    val expression = createExpressionWithUnits(
      realValue = 10.0,
      prefixUnits = listOf(createUnit(Unit.DOLLAR)),
      suffixUnits = listOf(createUnit(Unit.METER))
    )

    val exception = assertThrows(AssertionError::class.java) {
      NumberWithUnitsSubject.assertThat(expression).hasSuffixWithIndexThat(1)
    }
    assertThat(exception).hasMessageThat().contains(
      "Expected suffix unit index 1 to be valid for suffix unit count 1"
    )
  }

  @Test
  fun testNumberUnitHasUnitThat_withValidUnit_matchesUnit() {
    val unit = createUnit(unit = Unit.METER)

    NumberUnitSubject.assertThat(unit).hasUnitThat().isEqualTo(Unit.METER)
  }

  @Test
  fun testNumberUnitHasUnitThat_withDefaultInstance_matchesUnspecified() {
    val unit = NumberUnitExpression.getDefaultInstance()

    NumberUnitSubject.assertThat(unit).hasUnitThat().isEqualTo(Unit.UNIT_UNSPECIFIED)
  }

  @Test
  fun testNumberUnitHasUnitThat_withWrongExpectedUnit_fails() {
    val unit = createUnit(unit = Unit.METER)

    assertThrows(AssertionError::class.java) {
      NumberUnitSubject.assertThat(unit).hasUnitThat().isEqualTo(Unit.GRAM)
    }
  }

  @Test
  fun testNumberUnitHasSiPrefixThat_withValidPrefix_matchesPrefix() {
    val unit = createUnit(unit = Unit.GRAM, siPrefix = SiPrefix.KILO)

    NumberUnitSubject.assertThat(unit).hasSiPrefixThat().isEqualTo(SiPrefix.KILO)
  }

  @Test
  fun testNumberUnitHasSiPrefixThat_withDefaultInstance_matchesUnspecified() {
    val unit = NumberUnitExpression.getDefaultInstance()

    NumberUnitSubject.assertThat(unit)
      .hasSiPrefixThat()
      .isEqualTo(SiPrefix.SI_PREFIX_UNSPECIFIED)
  }

  @Test
  fun testNumberUnitHasSiPrefixThat_withWrongExpectedPrefix_fails() {
    val unit = createUnit(unit = Unit.GRAM, siPrefix = SiPrefix.KILO)

    assertThrows(AssertionError::class.java) {
      NumberUnitSubject.assertThat(unit).hasSiPrefixThat().isEqualTo(SiPrefix.MILLI)
    }
  }

  @Test
  fun testNumberUnitHasExponentThat_withPositiveExponent_matchesValue() {
    val unit = createUnit(unit = Unit.METER, exponent = 2)

    NumberUnitSubject.assertThat(unit).hasExponentThat().isEqualTo(2)
  }

  @Test
  fun testNumberUnitHasExponentThat_withNegativeExponent_matchesValue() {
    val unit = createUnit(unit = Unit.SECOND, exponent = -1)

    NumberUnitSubject.assertThat(unit).hasExponentThat().isEqualTo(-1)
  }

  @Test
  fun testNumberUnitHasExponentThat_withDefaultInstance_matchesZero() {
    val unit = NumberUnitExpression.getDefaultInstance()

    NumberUnitSubject.assertThat(unit).hasExponentThat().isEqualTo(0)
  }

  @Test
  fun testNumberUnitHasExponentThat_withWrongExpectedExponent_fails() {
    val unit = createUnit(unit = Unit.METER, exponent = 2)

    assertThrows(AssertionError::class.java) {
      NumberUnitSubject.assertThat(unit).hasExponentThat().isEqualTo(3)
    }
  }

  @Test
  fun testInheritedProtoMethods_withMatchingExpression_passes() {
    val expression = createExpressionWithUnits(realValue = 10.0)
    val expectedExpression = createExpressionWithUnits(realValue = 10.0)

    NumberWithUnitsSubject.assertThat(expression).isEqualTo(expectedExpression)
  }

  /** Creates a [NumberUnitExpression] with the given unit, exponent, and optional SI prefix. */
  private fun createUnit(
    unit: Unit,
    exponent: Int = 1,
    siPrefix: SiPrefix = SiPrefix.SI_PREFIX_UNSPECIFIED
  ): NumberUnitExpression {
    return NumberUnitExpression.newBuilder()
      .setUnit(unit)
      .setExponent(exponent)
      .setSiPrefix(siPrefix)
      .build()
  }

  /** Creates a [NumberWithUnitsExpression] from optional numeric values and prefix/suffix units. */
  private fun createExpressionWithUnits(
    realValue: Double? = null,
    fractionValue: Fraction? = null,
    prefixUnits: List<NumberUnitExpression>? = null,
    suffixUnits: List<NumberUnitExpression>? = null
  ): NumberWithUnitsExpression {
    require(realValue == null || fractionValue == null) {
      "Cannot specify both realValue and fractionValue."
    }
    return NumberWithUnitsExpression.newBuilder().apply {
      if (realValue != null) {
        setReal(realValue)
      } else if (fractionValue != null) {
        setFraction(fractionValue)
      }

      when {
        prefixUnits != null && suffixUnits != null -> {
          setPrefixValueSuffixExpression(
            PrefixValueSuffixExpression.newBuilder()
              .addAllPrefixUnits(prefixUnits)
              .addAllSuffixUnits(suffixUnits)
          )
        }

        prefixUnits != null -> {
          setPrefixValueExpression(
            PrefixValueExpression.newBuilder().addAllPrefixUnits(prefixUnits)
          )
        }

        suffixUnits != null -> {
          setValueSuffixExpression(
            ValueSuffixExpression.newBuilder().addAllSuffixUnits(suffixUnits)
          )
        }
      }
    }.build()
  }
}
