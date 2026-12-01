package com.muslimplanner.feature.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muslimplanner.domain.model.ThemePreference
import com.muslimplanner.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns only application-wide preferences. Personal records remain in their
 * feature repositories and are never coupled to an account or network session.
 */
data class AppRootUiState(
    val isLoading: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
)

@HiltViewModel
class AppRootViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {
    val uiState: StateFlow<AppRootUiState> = preferencesRepository.preferences
        .map { preferences ->
            AppRootUiState(
                isLoading = false,
                onboardingCompleted = preferences.onboardingCompleted,
                themePreference = preferences.themePreference,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppRootUiState(),
        )

    fun finishOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setThemePreference(preference)
        }
    }
}
