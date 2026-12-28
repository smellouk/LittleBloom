package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.about.AboutLegalViewModel
import io.github.smellouk.littlebloom.feature.about.BundledAsset
import io.github.smellouk.littlebloom.feature.about.LicenseTextViewModel
import io.github.smellouk.littlebloom.feature.about.LicensesViewModel
import io.github.smellouk.littlebloom.feature.about.WhatsNewHistoryViewModel
import io.github.smellouk.littlebloom.feature.babies.BabiesViewModel
import io.github.smellouk.littlebloom.feature.emergency.EmergencyViewModel
import io.github.smellouk.littlebloom.feature.learn.LearnBrowserSession
import io.github.smellouk.littlebloom.feature.learn.LearnContentLoader
import io.github.smellouk.littlebloom.feature.learn.LearnViewModel
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.BundledContent
import io.github.smellouk.littlebloom.feature.legal.ComposeLocaleLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.ComposeResourcesBundledContent
import io.github.smellouk.littlebloom.feature.legal.LegalDocumentViewModel
import io.github.smellouk.littlebloom.feature.legal.LegalTextLoader
import io.github.smellouk.littlebloom.feature.legal.ReacceptanceViewModel
import io.github.smellouk.littlebloom.feature.onboarding.AppGateViewModel
import io.github.smellouk.littlebloom.feature.onboarding.OnboardingViewModel
import io.github.smellouk.littlebloom.feature.settings.BabyProfileTarget
import io.github.smellouk.littlebloom.feature.settings.BabyProfileViewModel
import io.github.smellouk.littlebloom.feature.settings.ReminderStatusSummarySource
import io.github.smellouk.littlebloom.feature.settings.ReminderSummarySource
import io.github.smellouk.littlebloom.feature.settings.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.scope.Scope
import org.koin.dsl.module

/** Koin bindings (ViewModels, UI-layer providers) owned by feature team A. */
internal val featureAModule: Module =
    module {
        single<BundledContent> { ComposeResourcesBundledContent() }
        single<AppLanguageProvider> { ComposeLocaleLanguageProvider() }
        factory { LegalTextLoader(get()) }
        single { LearnBrowserSession() }
        factory { LearnContentLoader(get()) }
        viewModelOf(::LearnViewModel)

        viewModel {
            AppGateViewModel(get(), get(), get(), get(), get(), screenSecurity(), get())
        }
        viewModelOf(::OnboardingViewModel)
        viewModelOf(::ReacceptanceViewModel)
        viewModel { (document: LegalDocument) -> LegalDocumentViewModel(document, get(), get()) }
        viewModelOf(::EmergencyViewModel)
        factory<ReminderSummarySource> { ReminderStatusSummarySource(get()) }
        viewModel { SettingsViewModel(get(), get(), get(), screenSecurity(), get(), get(), get()) }
        viewModel { (target: BabyProfileTarget) ->
            BabyProfileViewModel(
                target,
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get<SettingsRepository>().observeSettings().value.measurementSystem,
            )
        }
        viewModelOf(::BabiesViewModel)
        viewModelOf(::AboutLegalViewModel)
        viewModelOf(::WhatsNewHistoryViewModel)
        viewModelOf(::LicensesViewModel)
        viewModel { (asset: BundledAsset) -> LicenseTextViewModel(asset, get()) }
    }

/** Both platforms bind [ScreenSecurity]; the no-op only keeps partial graphs (tests) working. */
private fun Scope.screenSecurity(): ScreenSecurity = getOrNull<ScreenSecurity>() ?: NoOpScreenSecurity

private object NoOpScreenSecurity : ScreenSecurity {
    override fun setSecure(enabled: Boolean) = Unit
}
