package io.github.smellouk.littlebloom.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import io.github.smellouk.littlebloom.feature.about.LicenseTextRoute
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.settings.SettingsRoute
import kotlin.reflect.KClass

/**
 * Routes without the app-wide running-feeding bar: Home draws its own below the header, and
 * Settings with the pages inside it stays clear. Every other screen shows the bar.
 */
internal val routesWithoutFeedingBar: Set<KClass<*>> =
    setOf(
        HomeRoute::class,
        SettingsRoute::class,
        BabyProfileRoute::class,
        BabiesRoute::class,
        ReminderSettingsRoute::class,
        BackupRoute::class,
        ExportRoute::class,
        AboutLegalRoute::class,
        WhatsNewHistoryRoute::class,
        LicensesRoute::class,
        LicenseTextRoute::class,
        LegalDocumentRoute::class,
    )

internal fun NavDestination.showsFeedingBar(): Boolean =
    hierarchy.none { destination -> routesWithoutFeedingBar.any { destination.hasRoute(it) } }
