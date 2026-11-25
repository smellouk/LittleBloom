package io.github.smellouk.littlebloom.feature.growth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.backup.BackupDestination
import io.github.smellouk.littlebloom.feature.backup.ExportDestination
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.feature.sleep.SleepEditDestination
import io.github.smellouk.littlebloom.feature.sleep.SleepHistoryDestination
import io.github.smellouk.littlebloom.navigation.BackupRoute
import io.github.smellouk.littlebloom.navigation.ExportRoute
import io.github.smellouk.littlebloom.navigation.MeasurementEditRoute
import io.github.smellouk.littlebloom.navigation.SleepEditRoute
import io.github.smellouk.littlebloom.navigation.SleepHistoryRoute
import kotlinx.serialization.Serializable

/** Entry route of the Growth feature (growth + sleep, PRD §5). Also hosts Backup and Export. */
@Serializable
data object GrowthRoute

fun NavGraphBuilder.growthGraph(navController: NavController) {
    val onEmergency = { navController.navigate(EmergencyRoute) }
    val back: () -> Unit = { navController.popBackStack() }
    composable<GrowthRoute> {
        GrowthTabRoute(
            GrowthNavigation(
                onAddMeasurement = { navController.navigate(MeasurementEditRoute()) },
                onEditMeasurement = { navController.navigate(MeasurementEditRoute(it.value)) },
                onAddSleep = { navController.navigate(SleepEditRoute()) },
                onEditSleep = { navController.navigate(SleepEditRoute(it.value)) },
                onSleepHistory = { navController.navigate(SleepHistoryRoute) },
                onEmergency = onEmergency,
            ),
        )
    }
    composable<MeasurementEditRoute> { entry ->
        MeasurementEditDestination(entry.toRoute<MeasurementEditRoute>().id?.let(::RecordId), back, onEmergency)
    }
    composable<SleepEditRoute> { entry ->
        SleepEditDestination(entry.toRoute<SleepEditRoute>().id?.let(::RecordId), back, onEmergency)
    }
    composable<SleepHistoryRoute> {
        SleepHistoryDestination(onBack = back, onEdit = {
            navController.navigate(SleepEditRoute(it.value))
        }, onEmergency = onEmergency)
    }
    composable<BackupRoute> {
        BackupDestination(onBack = back, onExport = { navController.navigate(ExportRoute) }, onEmergency = onEmergency)
    }
    composable<ExportRoute> { ExportDestination(onBack = back, onEmergency = onEmergency) }
}
