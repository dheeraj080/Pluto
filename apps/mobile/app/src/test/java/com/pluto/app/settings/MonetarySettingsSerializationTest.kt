package com.pluto.app.settings

import com.pluto.app.data.remote.cloud.CloudUserSettings
import com.pluto.app.domain.model.BudgetCycleType
import com.pluto.app.domain.model.Category
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CustomCycleSettings
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.UserSettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MonetarySettingsSerializationTest {

  @Test
  fun `cloud user settings create map serializes all monetary values as decimal strings and round-trips losslessly`() {
    val domain = UserSettings(
      homeCurrency = Currency.USD,
      destinationCurrency = Currency.EUR,
      dashboardPreset = DashboardPreset.CUSTOM_HORIZON,
      budgetCycleType = BudgetCycleType.CUSTOM,
      customCycleSettings = CustomCycleSettings(
        cycleName = "90-Day Budget Cycle",
        startDate = 1_700_000_000_000L,
        endDate = 1_708_000_000_000L,
        totalBudgetHome = BigDecimal("6123.45"),
        fixedCommittedHome = BigDecimal("1543.21")
      ),
      dailySpendingCap = BigDecimal("49.99"),
      monthlySpendingCap = BigDecimal("1499.95"),
      safeToSpendWarningThreshold = BigDecimal("19.95"),
      categoryMonthlyBudgets = mapOf(
        Category.FOOD.id to BigDecimal("320.50"),
        Category.TRANSPORT.id to BigDecimal("89.25")
      ),
      isOnboardingCompleted = true
    )

    val createMap = CloudUserSettings.toCreateMap("user-123", domain)
    assertEquals("CUSTOM_HORIZON", createMap["dashboardPreset"])
    assertEquals("CUSTOM", createMap["budgetCycleType"])
    assertEquals("49.99", createMap["dailySpendingCap"])
    assertEquals("1499.95", createMap["monthlySpendingCap"])
    assertEquals("19.95", createMap["safeToSpendWarningThreshold"])
    assertEquals("6123.45", createMap["totalCycleBudgetHome"])
    assertEquals("1543.21", createMap["fixedCommittedHome"])

    @Suppress("UNCHECKED_CAST")
    val budgetsMap = createMap["categoryMonthlyBudgets"] as Map<String, Any>
    assertEquals("320.50", budgetsMap[Category.FOOD.id])
    assertEquals("89.25", budgetsMap[Category.TRANSPORT.id])

    val roundTripped = CloudUserSettings.fromRawMap(
      id = "settings",
      data = createMap,
      createdAt = Timestamp(1_700_000_000L, 0),
      updatedAt = Timestamp(1_700_000_100L, 0)
    ).toDomain()

    assertEquals(DashboardPreset.CUSTOM_HORIZON, roundTripped.dashboardPreset)
    assertEquals(BudgetCycleType.CUSTOM, roundTripped.budgetCycleType)
    assertEquals(BigDecimal("49.99"), roundTripped.dailySpendingCap)
    assertEquals(BigDecimal("1499.95"), roundTripped.monthlySpendingCap)
    assertEquals(BigDecimal("19.95"), roundTripped.safeToSpendWarningThreshold)
    assertEquals("90-Day Budget Cycle", roundTripped.customCycleSettings.cycleName)
    assertEquals(BigDecimal("6123.45"), roundTripped.customCycleSettings.totalBudgetHome)
    assertEquals(BigDecimal("1543.21"), roundTripped.customCycleSettings.fixedCommittedHome)
    assertEquals(BigDecimal("320.50"), roundTripped.categoryMonthlyBudgets[Category.FOOD.id])
    assertEquals(BigDecimal("89.25"), roundTripped.categoryMonthlyBudgets[Category.TRANSPORT.id])
  }

  @Test
  fun `cloud user settings backward-compatibly parses legacy Firestore numeric and persona payloads`() {
    val legacyFirestoreData: Map<String, Any?> = mapOf(
      "userId" to "legacy-user",
      "homeCurrencyCode" to "USD",
      "destinationCurrencyCode" to "JPY",
      "persona" to "INTERNATIONAL_STUDENT",
      "budgetCycleType" to "ACADEMIC_TERM",
      "termName" to "Legacy Horizon",
      "dailySpendingCap" to 75.5,
      "monthlySpendingCap" to 2500L,
      "safeToSpendWarningThreshold" to 15.25,
      "totalAllowanceHome" to 6000.0,
      "tuitionAndFixedCommittedHome" to 1500L,
      "categoryMonthlyBudgets" to mapOf(
        Category.FOOD.id to 250.5,
        Category.TRANSPORT.id to 100L
      )
    )

    val domain = CloudUserSettings.fromRawMap(
      id = "settings",
      data = legacyFirestoreData
    ).toDomain()

    assertEquals(DashboardPreset.CUSTOM_HORIZON, domain.dashboardPreset)
    assertEquals(BudgetCycleType.CUSTOM, domain.budgetCycleType)
    assertEquals("Legacy Horizon", domain.customCycleSettings.cycleName)
    assertEquals(0, BigDecimal("75.5").compareTo(domain.dailySpendingCap))
    assertEquals(0, BigDecimal("2500").compareTo(domain.monthlySpendingCap))
    assertEquals(0, BigDecimal("15.25").compareTo(domain.safeToSpendWarningThreshold))
    assertEquals(0, BigDecimal("6000").compareTo(domain.customCycleSettings.totalBudgetHome))
    assertEquals(0, BigDecimal("1500").compareTo(domain.customCycleSettings.fixedCommittedHome))
    assertEquals(0, BigDecimal("250.5").compareTo(domain.categoryMonthlyBudgets[Category.FOOD.id]))
    assertEquals(0, BigDecimal("100").compareTo(domain.categoryMonthlyBudgets[Category.TRANSPORT.id]))
  }

  @Test
  fun `cloud user settings update map deletes cleared caps and warning threshold`() {
    val cleared = UserSettings(
      dailySpendingCap = null,
      monthlySpendingCap = BigDecimal.ZERO,
      safeToSpendWarningThreshold = null
    )

    val updateMap = CloudUserSettings.toUpdateMap(cleared)
    assertEquals(FieldValue.delete(), updateMap["dailySpendingCap"])
    assertEquals(FieldValue.delete(), updateMap["monthlySpendingCap"])
    assertEquals(FieldValue.delete(), updateMap["safeToSpendWarningThreshold"])

    // Parsing a payload with explicit null threshold yields null (not default 20.00)
    val explicitNullPayload: Map<String, Any?> = mapOf(
      "safeToSpendWarningThreshold" to null
    )
    val parsed = CloudUserSettings.fromRawMap(id = "settings", data = explicitNullPayload).toDomain()
    assertNull(parsed.safeToSpendWarningThreshold)
    assertTrue(parsed.categoryMonthlyBudgets.isEmpty())
  }
}
