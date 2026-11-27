package io.github.smellouk.littlebloom.feature.symptoms

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.navigation.LearnRoute
import io.github.smellouk.littlebloom.navigation.ObservationDetailRoute
import io.github.smellouk.littlebloom.navigation.ObservationEditRoute
import kotlinx.serialization.Serializable

/** Entry route of the Symptoms feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object SymptomsRoute

fun NavGraphBuilder.symptomsGraph(navController: NavController) {
    val onEmergency = { navController.navigate(EmergencyRoute) }
    composable<SymptomsRoute> { entry ->
        SymptomsListRoute(
            savedStateHandle = entry.savedStateHandle,
            onAdd = { navController.navigate(ObservationEditRoute()) },
            onOpen = { navController.navigate(ObservationDetailRoute(it.value)) },
            onEdit = { navController.navigate(ObservationEditRoute(it.value)) },
            onLearn = { navController.navigate(LearnRoute) },
            onEmergency = onEmergency,
        )
    }
    composable<ObservationEditRoute> { entry ->
        val route = entry.toRoute<ObservationEditRoute>()
        ObservationEditDestination(
            id = route.id?.let(::RecordId),
            onClose = { navController.popBackStack() },
            onEmergency = onEmergency,
        )
    }
    composable<ObservationDetailRoute> { entry ->
        val route = entry.toRoute<ObservationDetailRoute>()
        ObservationDetailDestination(
            id = RecordId(route.id),
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(ObservationEditRoute(route.id)) },
            onDeleted = { id ->
                navController.previousBackStackEntry?.savedStateHandle?.set(DELETED_OBSERVATION_KEY, id.value)
                navController.popBackStack()
            },
            onEmergency = onEmergency,
        )
    }
}
