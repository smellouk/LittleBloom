package io.github.smellouk.littlebloom.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import io.github.smellouk.littlebloom.feature.about.LicenseTextRoute
import io.github.smellouk.littlebloom.feature.feeding.FeedingRoute
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.HomeRunningUi
import io.github.smellouk.littlebloom.feature.settings.SettingsRoute
import kotlin.reflect.KClass

/**
 * Routes without the app-wide running-feeding bar: Settings with the pages inside it stays clear.
 * Every other screen shows the bar.
 */
internal val routesWithoutFeedingBar: Set<KClass<*>> =
    setOf(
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

/** Screens that show the active baby's timer themselves: their bar keeps only other babies' feeds. */
private val routesWithTimer: Set<KClass<*>> = setOf(HomeRoute::class, FeedingRoute::class)

internal fun NavDestination.showsFeedingBar(): Boolean =
    hierarchy.none { destination -> routesWithoutFeedingBar.any { destination.hasRoute(it) } }

/** The strips of this bar on [destination]; a timer already on the screen is not repeated. */
internal fun List<HomeRunningUi>.on(destination: NavDestination?, activeBabyId: String?): List<HomeRunningUi> {
    val timerOnScreen = destination != null && routesWithTimer.any { destination.hasRoute(it) }
    return if (timerOnScreen) filter { it.babyId != activeBabyId } else this
}
