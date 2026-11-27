package io.github.smellouk.littlebloom.feature.learn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LearnRoute(onBack: () -> Unit, onEmergency: () -> Unit) {
    val viewModel = koinViewModel<LearnViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LearnScreen(state, viewModel::onAction, onBack, onEmergency)
}
