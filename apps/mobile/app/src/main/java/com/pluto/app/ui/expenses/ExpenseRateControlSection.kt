package com.pluto.app.ui.expenses

import com.pluto.app.domain.model.Currency
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.TimeZone

/**
 * Combines a UTC-midnight date returned by Material 3 [androidx.compose.material3.DatePicker] with
 * the time-of-day from [existingLocalMillis] in the device's local time zone, clamped to
 * [nowMillis] so today's date cannot accidentally drift into the future.
 */
internal fun mergeSelectedUtcDateWithLocalTime(
  selectedUtcDateMillis: Long,
  existingLocalMillis: Long,
  nowMillis: Long = System.currentTimeMillis()
): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = selectedUtcDateMillis
  }
  val existingLocalCal = Calendar.getInstance().apply {
    timeInMillis = existingLocalMillis
  }
  val merged = Calendar.getInstance().apply {
    set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
    set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, existingLocalCal.get(Calendar.HOUR_OF_DAY))
    set(Calendar.MINUTE, existingLocalCal.get(Calendar.MINUTE))
    set(Calendar.SECOND, existingLocalCal.get(Calendar.SECOND))
    set(Calendar.MILLISECOND, existingLocalCal.get(Calendar.MILLISECOND))
  }
  return minOf(merged.timeInMillis, nowMillis)
}

internal fun localMillisToUtcPickerDate(localMillis: Long): Long {
  val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
  return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(
      localCal.get(Calendar.YEAR),
      localCal.get(Calendar.MONTH),
      localCal.get(Calendar.DAY_OF_MONTH),
      0,
      0,
      0
    )
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

internal fun formatRateNumber(rate: BigDecimal, targetCurrency: Currency): String {
  val minScale = targetCurrency.decimalPlaces.coerceAtLeast(2)
  val maxScale = if (rate < BigDecimal("0.01")) 8 else 6
  val normalizedScale = rate.stripTrailingZeros().scale().coerceIn(minScale, maxScale)
  return rate.setScale(normalizedScale, RoundingMode.HALF_EVEN).toPlainString()
}

internal fun rateSourceLabel(
  source: String,
  isPreservedOriginal: Boolean = false,
  isPriorDay: Boolean = false,
  isExplicitLiveForPastDate: Boolean = false
): String {
  if (isPreservedOriginal) return "Original Snapshot"
  return when {
    source == "expense_custom_rate" -> "Custom Rate"
    source.startsWith("manual") -> "Manual Override"
    isPriorDay && isExplicitLiveForPastDate && source == "open_er_api" -> "Live API (Past Date)"
    isPriorDay && !isExplicitLiveForPastDate && source == "open_er_api" -> "Historical Rate"
    isPriorDay && !isExplicitLiveForPastDate && source == "open_er_api_inverse" -> "Historical Inverse"
    source == "open_er_api" -> "Live API"
    source.endsWith("_stale") -> "Stale Cache"
    source.startsWith("derived_inverse") -> "Inverse Cached"
    source == "identity" -> "Same Currency"
    else -> "Cached Rate"
  }
}
