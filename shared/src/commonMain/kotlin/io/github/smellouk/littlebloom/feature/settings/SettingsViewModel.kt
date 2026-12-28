package io.github.smellouk.littlebloom.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.repository.DataWiper
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SettingsDialog { NONE, THEME, START_PAGE, UNITS, CRASH_REPORTS_EXPLAINER, DELETE_ALL }

data class SettingsUiState(
    /** The active baby. */
    val baby: Baby? = null,
    /** Non-archived babies; with two or more Settings shows a "Babies" row instead. */
    val babies: List<Baby> = listOfNotNull(baby),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Where a fresh launch opens; applied on the next fresh launch, never navigates from here. */
    val startPage: StartPage = StartPage.HOME,
    /** Null while unknown; the row then shows no status. */
    val reminderSummary: ReminderSummary? = null,
    val hasCrashReporting: Boolean = false,
    val crashReportingEnabled: Boolean = false,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val keepScreenOnWhileFeeding: Boolean = false,
    val animationsEnabled: Boolean = true,
    val secureScreenEnabled: Boolean = false,
    val showBabyNameOnLockScreen: Boolean = true,
    /** Android (FLAG_SECURE) also blocks screenshots; iOS can only cover the app-switcher preview. */
    val secureScreenBlocksScreenshots: Boolean = true,
    val versionName: String = "",
    val versionCode: Int = 0,
    val flavor: String = "",
    val language: AppLanguage = AppLanguage.EN,
    val dialog: SettingsDialog = SettingsDialog.NONE,
    val isDeleting: Boolean = false,
    val deleteFailed: Boolean = false,
)

sealed interface SettingsAction {
    data class SetDesign(val design: VisualDesign) : SettingsAction

    /** "Theme: System" row → the four choices. */
    data object OpenTheme : SettingsAction

    /** "Start page: Home" row → Home / Feeding. */
    data object OpenUnits : SettingsAction

    data object OpenStartPage : SettingsAction

    data class SetStartPage(
        val page: StartPage,
    ) : SettingsAction

    data class SetThemeMode(
        val mode: ThemeMode,
    ) : SettingsAction

    data class SetUnits(val system: MeasurementSystem) : SettingsAction

    data class SetKeepScreenOnWhileFeeding(val enabled: Boolean) : SettingsAction

    data class SetAnimations(val enabled: Boolean) : SettingsAction

    data class SetShowBabyNameOnLockScreen(val enabled: Boolean) : SettingsAction

    data class SetSecureScreen(
        val enabled: Boolean,
    ) : SettingsAction

    /** Turning on first shows the explainer; turning off is immediate. */
    data class SetCrashReporting(
        val enabled: Boolean,
    ) : SettingsAction

    data object ConfirmCrashReporting : SettingsAction

    data object RequestDeleteAll : SettingsAction

    data object ConfirmDeleteAll : SettingsAction

    data object DismissDialog : SettingsAction
}

/**
 * Settings (SCREENS.md §10). "Delete all data" wipes everything through [DataWiper]; settings are
 * reset with it, so the app root returns to onboarding by itself.
 */
class SettingsViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val settingsRepository: SettingsRepository,
    private val dataWiper: DataWiper,
    private val screenSecurity: ScreenSecurity,
    buildInfo: BuildInfo,
    languageProvider: AppLanguageProvider,
    reminderSummarySource: ReminderSummarySource = ReminderSummarySource.None,
) : ViewModel() {
    private val ui = MutableStateFlow(UiOnly())

    private val initial =
        SettingsUiState(
            hasCrashReporting = buildInfo.hasCrashReporting,
            secureScreenBlocksScreenshots = buildInfo.platform == BuildInfo.Platform.ANDROID,
            versionName = buildInfo.versionName,
            versionCode = buildInfo.versionCode,
            flavor = buildInfo.flavor,
            language = languageProvider.current(),
        )

    val state: StateFlow<SettingsUiState> =
        combine(
            combine(activeBaby.observeActiveBaby(), activeBaby.observeBabies()) { baby, babies -> baby to babies },
            settingsRepository.observeSettings(),
            reminderSummarySource.observe(),
            ui,
        ) { (baby, babies), settings, reminders, ui ->
            initial.copy(
                baby = baby,
                babies = babies,
                themeMode = settings.themeFor(baby?.id).mode,
                startPage = settings.startPage,
                reminderSummary = reminders,
                crashReportingEnabled = settings.crashReportingEnabled,
                measurementSystem = settings.measurementSystem,
                keepScreenOnWhileFeeding = settings.keepScreenOnWhileFeeding,
                animationsEnabled = settings.animationsEnabled,
                secureScreenEnabled = settings.secureScreenEnabled,
                showBabyNameOnLockScreen = settings.showBabyNameOnLockScreen,
                dialog = ui.dialog,
                isDeleting = ui.isDeleting,
                deleteFailed = ui.deleteFailed,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OpenTheme -> ui.update { it.copy(dialog = SettingsDialog.THEME) }
            is SettingsAction.SetDesign -> updateTheme { it.copy(design = action.design) }
            is SettingsAction.SetThemeMode -> updateTheme { it.copy(mode = action.mode) }
            SettingsAction.OpenUnits -> ui.update { it.copy(dialog = SettingsDialog.UNITS) }
            SettingsAction.OpenStartPage -> ui.update { it.copy(dialog = SettingsDialog.START_PAGE) }
            is SettingsAction.SetStartPage -> {
                ui.update { it.copy(dialog = SettingsDialog.NONE) }
                updateSettings { it.copy(startPage = action.page) }
            }
            is SettingsAction.SetUnits -> {
                ui.update { it.copy(dialog = SettingsDialog.NONE) }
                updateSettings { it.copy(measurementSystem = action.system) }
            }
            is SettingsAction.SetKeepScreenOnWhileFeeding ->
                updateSettings { it.copy(keepScreenOnWhileFeeding = action.enabled) }
            is SettingsAction.SetAnimations -> updateSettings { it.copy(animationsEnabled = action.enabled) }
            is SettingsAction.SetShowBabyNameOnLockScreen ->
                updateSettings { it.copy(showBabyNameOnLockScreen = action.enabled) }
            is SettingsAction.SetSecureScreen -> {
                screenSecurity.setSecure(action.enabled)
                updateSettings { it.copy(secureScreenEnabled = action.enabled) }
            }
            is SettingsAction.SetCrashReporting ->
                if (action.enabled) {
                    ui.update { it.copy(dialog = SettingsDialog.CRASH_REPORTS_EXPLAINER) }
                } else {
                    updateSettings { it.copy(crashReportingEnabled = false) }
                }
            SettingsAction.ConfirmCrashReporting -> {
                ui.update { it.copy(dialog = SettingsDialog.NONE) }
                updateSettings { it.copy(crashReportingEnabled = true) }
            }
            SettingsAction.RequestDeleteAll ->
                ui.update {
                    it.copy(
                        dialog = SettingsDialog.DELETE_ALL,
                        deleteFailed = false,
                    )
                }
            SettingsAction.ConfirmDeleteAll -> deleteAll()
            SettingsAction.DismissDialog -> ui.update { it.copy(dialog = SettingsDialog.NONE) }
        }
    }

    private fun deleteAll() {
        if (ui.value.isDeleting) return
        ui.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = runCatching { dataWiper.wipeAll() }
            if (result.isSuccess) screenSecurity.setSecure(false)
            ui.update {
                it.copy(
                    isDeleting = false,
                    dialog = if (result.isSuccess) SettingsDialog.NONE else it.dialog,
                    deleteFailed = result.isFailure,
                )
            }
        }
    }

    private fun updateTheme(transform: (BabyTheme) -> BabyTheme) {
        val displayed = state.value.baby?.id
        viewModelScope.launch {
            val id = displayed ?: activeBaby.activeBabyId() ?: return@launch
            settingsRepository.update { it.withBabyTheme(id, transform(it.themeFor(id))) }
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    private data class UiOnly(
        val dialog: SettingsDialog = SettingsDialog.NONE,
        val isDeleting: Boolean = false,
        val deleteFailed: Boolean = false,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
