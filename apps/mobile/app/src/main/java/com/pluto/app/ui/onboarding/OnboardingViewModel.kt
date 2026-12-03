package com.pluto.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pluto.app.domain.model.BudgetCycleType
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.domain.model.HomeLayoutPresets
import com.pluto.app.domain.repository.UserSettingsRepository
import java.math.BigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
  val currentStep: Int = 1,
  val totalSteps: Int = 4,
  val selectedPreset: DashboardPreset = DashboardPreset.MONTHLY,
  val homeCurrency: Currency = Currency.USD,
  val destinationCurrency: Currency = Currency.EUR,
  val dailySpendingCap: BigDecimal? = BigDecimal("50.00"),
  val monthlySpendingCap: BigDecimal? = BigDecimal("2000.00"),
  val searchQuery: String = "",
  val availableCurrencies: List<Currency> = Currency.DEFAULT_CURRENCIES,
  val isSubmitting: Boolean = false,
  val errorMessage: String? = null,
  val isCompleted: Boolean = false
) {
  // Backwards-compatible alias for existing tests and callers
  val selectedCurrency: Currency
    get() = if (currentStep == 3) destinationCurrency else homeCurrency

  val filteredCurrencies: List<Currency>
    get() = if (searchQuery.isBlank()) {
      availableCurrencies
    } else {
      val trimmed = searchQuery.trim()
      availableCurrencies.filter {
        it.code.contains(trimmed, ignoreCase = true) ||
          it.name.contains(trimmed, ignoreCase = true) ||
          it.symbol.contains(trimmed, ignoreCase = true)
      }
    }
}

class OnboardingViewModel(
  private val userSettingsRepository: UserSettingsRepository
) : ViewModel() {

  private val _uiState = MutableStateFlow(OnboardingUiState())
  val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

  fun onPresetSelected(preset: DashboardPreset) {
    _uiState.update { it.copy(selectedPreset = preset) }
  }

  fun onDailyCapChanged(cap: BigDecimal?) {
    _uiState.update { it.copy(dailySpendingCap = cap, errorMessage = null) }
  }

  fun onMonthlyCapChanged(cap: BigDecimal?) {
    _uiState.update { it.copy(monthlySpendingCap = cap, errorMessage = null) }
  }

  fun onSearchQueryChanged(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun onCurrencySelected(currency: Currency) {
    _uiState.update { state ->
      if (state.currentStep == 3) {
        state.copy(destinationCurrency = currency)
      } else {
        state.copy(homeCurrency = currency)
      }
    }
  }

  fun onHomeCurrencySelected(currency: Currency) {
    _uiState.update { it.copy(homeCurrency = currency) }
  }

  fun onDestinationCurrencySelected(currency: Currency) {
    _uiState.update { it.copy(destinationCurrency = currency) }
  }

  fun onSwapCurrencies() {
    _uiState.update { state ->
      state.copy(
        homeCurrency = state.destinationCurrency,
        destinationCurrency = state.homeCurrency
      )
    }
  }

  fun nextStep() {
    _uiState.update { state ->
      val next = (state.currentStep + 1).coerceAtMost(state.totalSteps)
      state.copy(
        currentStep = next,
        searchQuery = "",
        errorMessage = null
      )
    }
  }

  fun previousStep() {
    _uiState.update { state ->
      val prev = (state.currentStep - 1).coerceAtLeast(1)
      state.copy(
        currentStep = prev,
        searchQuery = "",
        errorMessage = null
      )
    }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun completeOnboarding(onSuccess: () -> Unit) {
    if (_uiState.value.isSubmitting) return

    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
      try {
        val state = _uiState.value
        val preset = state.selectedPreset
        val home = state.homeCurrency
        val destination = state.destinationCurrency
        val currentSettings = userSettingsRepository.getSettings()

        val cycle = if (preset == DashboardPreset.CUSTOM_HORIZON) {
          BudgetCycleType.CUSTOM
        } else {
          BudgetCycleType.MONTHLY
        }

        userSettingsRepository.updateSettings(
          currentSettings.copy(
            homeCurrency = home,
            destinationCurrency = destination,
            dashboardPreset = preset,
            budgetCycleType = cycle,
            monthlySpendingCap = state.monthlySpendingCap ?: currentSettings.monthlySpendingCap,
            dailySpendingCap = state.dailySpendingCap ?: currentSettings.dailySpendingCap,
            homeModules = HomeLayoutPresets.forPreset(preset),
            isOnboardingCompleted = true
          )
        )
        _uiState.update { it.copy(isSubmitting = false, isCompleted = true) }
        onSuccess()
      } catch (e: CancellationException) {
        _uiState.update { it.copy(isSubmitting = false) }
        throw e
      } catch (_: Exception) {
        _uiState.update {
          it.copy(
            isSubmitting = false,
            errorMessage = "Could not save your preferences. Please try again."
          )
        }
      }
    }
  }

  companion object {
    fun provideFactory(repository: UserSettingsRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return OnboardingViewModel(repository) as T
        }
      }
  }
}
