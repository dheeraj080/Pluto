package com.pluto.app.ui

import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.Money
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.components.pairedAmount
import com.pluto.app.ui.components.signedDualAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualAmountTextTest {

  @Test
  fun `dual amount renders destination primary and home secondary`() {
    val result = dualAmount(
      dest = Money.of("12.50", Currency.EUR),
      home = Money.of("13.75", Currency.USD)
    )

    assertEquals("€12.50", result.primary)
    assertEquals("≈ $13.75", result.secondary)
    assertTrue(result.isPaired)
  }

  @Test
  fun `matching currencies suppress the duplicate secondary line`() {
    val result = dualAmount(
      dest = Money.of("12.50", Currency.USD),
      home = Money.of("12.50", Currency.USD)
    )

    assertEquals("$12.50", result.primary)
    assertNull(result.secondary)
  }

  @Test
  fun `missing destination keeps the home amount alone`() {
    val result = dualAmount(dest = null, home = Money.of("20.00", Currency.USD))

    assertEquals("$20.00", result.primary)
    assertNull(result.secondary)
  }

  @Test
  fun `original currency pairing is preserved for third-currency expenses`() {
    val result = pairedAmount(
      primary = Money.of("350.00", Currency.THB),
      secondary = Money.of("10.00", Currency.USD)
    )

    assertEquals("฿350.00", result.primary)
    assertEquals("≈ $10.00", result.secondary)
  }

  @Test
  fun `colliding symbols append the ISO code to the secondary line`() {
    val result = dualAmount(
      dest = Money.of("1000", Currency.JPY),
      home = Money.of("50.00", Currency.CNY)
    )

    assertEquals("¥1,000", result.primary)
    assertEquals("≈ ¥50.00 CNY", result.secondary)
  }

  @Test
  fun `signed dual amount prefixes both lines`() {
    val income = signedDualAmount(
      dest = Money.of("100.00", Currency.EUR),
      home = Money.of("110.00", Currency.USD),
      isPositive = true
    )
    assertEquals("+€100.00", income.primary)
    assertEquals("≈ +$110.00", income.secondary)

    val expense = signedDualAmount(
      dest = Money.of("40.00", Currency.EUR),
      home = Money.of("44.00", Currency.USD),
      isPositive = false
    )
    assertEquals("-€40.00", expense.primary)
    assertEquals("≈ -$44.00", expense.secondary)
  }

  @Test
  fun `spoken text includes both amounts`() {
    val result = dualAmount(
      dest = Money.of("12.50", Currency.EUR),
      home = Money.of("13.75", Currency.USD)
    )

    assertEquals("€12.50, approximately $13.75", result.spokenText())
  }
}
