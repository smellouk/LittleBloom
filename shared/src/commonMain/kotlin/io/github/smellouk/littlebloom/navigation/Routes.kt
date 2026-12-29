package io.github.smellouk.littlebloom.navigation

import kotlinx.serialization.Serializable

/*
 * Cross-feature routes, declared centrally so any feature can navigate to them. Each route is
 * implemented (composable destination) by exactly one feature graph — owner noted per route.
 * Tab entry routes live in their feature packages (HomeRoute, FeedingRoute, …).
 */

// --- Feeding & reminders (feature.home / feature.feeding / feature.diaper / feature.reminders)
@Serializable data object FeedingHistoryRoute

@Serializable data object FeedingOverviewRoute

@Serializable data class FeedingEditRoute(val id: String? = null, val bottle: Boolean = false)

@Serializable data object ReminderSettingsRoute

@Serializable data class DiaperEditRoute(val id: String? = null)

// --- Symptoms, growth, sleep, backup (feature.symptoms / feature.growth / feature.sleep / feature.backup)
@Serializable data class ObservationEditRoute(val id: String? = null)

@Serializable data class ObservationDetailRoute(val id: String)

@Serializable data class MeasurementEditRoute(val id: String? = null)

@Serializable data object SleepHistoryRoute

@Serializable data class SleepEditRoute(val id: String? = null)

@Serializable data object BackupRoute

@Serializable data object ExportRoute

// --- Settings, legal, onboarding (feature.settings / feature.legal / feature.onboarding / feature.emergency)

/**
 * Baby profile form. [babyId] edits that baby; null edits the active baby unless [addNew] is set
 * (Settings → Babies / switcher "Add baby"). [makeActive]: show the new baby once saved.
 */
@Serializable data class BabyProfileRoute(
    val babyId: String? = null,
    val addNew: Boolean = false,
    val makeActive: Boolean = false,
)

/** Settings → Babies (PRD FR-25). */
@Serializable data object BabiesRoute

@Serializable data object LearnRoute

@Serializable data object AboutLegalRoute

/** [document] is a [io.github.smellouk.littlebloom.core.model.LegalDocument] name. */
@Serializable data class LegalDocumentRoute(val document: String)

@Serializable data object LicensesRoute

@Serializable data object WhatsNewHistoryRoute
