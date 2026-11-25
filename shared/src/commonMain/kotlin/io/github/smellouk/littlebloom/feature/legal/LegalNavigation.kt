package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.navigation.LegalDocumentRoute
import io.github.smellouk.littlebloom.navigation.navigateToEmergency
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Legal reader destination. Registered in every NavHost that can show legal texts or Emergency. */
fun NavGraphBuilder.legalGraph(navController: NavController) {
    composable<LegalDocumentRoute> { entry ->
        val route = entry.toRoute<LegalDocumentRoute>()
        val document = LegalDocument.entries.firstOrNull { it.name == route.document } ?: LegalDocument.DISCLAIMER
        LegalDocumentDestination(
            document = document,
            onBack = { navController.popBackStack() },
            onEmergency = { navController.navigateToEmergency() },
            onOpenDocument = { navController.navigateToLegalDocument(it) },
        )
    }
}

fun NavController.navigateToLegalDocument(document: LegalDocument) {
    navigate(LegalDocumentRoute(document.name)) { launchSingleTop = true }
}

@Composable
private fun LegalDocumentDestination(
    document: LegalDocument,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    onOpenDocument: (LegalDocument) -> Unit,
) {
    val viewModel = koinViewModel<LegalDocumentViewModel> { parametersOf(document) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    DocumentLinkHost(onOpenDocument) { onLink ->
        LegalDocumentScreen(
            state = state,
            onAction = viewModel::onAction,
            onBack = onBack,
            onEmergency = onEmergency,
            onLink = onLink,
        )
    }
}

/**
 * Provides a link handler for bundled documents: relative `*.md` links open [onOpenDocument];
 * `https` links ask for confirmation, then open the browser via [ExternalActions].
 */
@Composable
fun DocumentLinkHost(
    onOpenDocument: (LegalDocument) -> Unit,
    content: @Composable (onLink: (String) -> Unit) -> Unit,
) {
    val external = koinInject<ExternalActions>()
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    content { uri ->
        when (val link = DocumentLink.parse(uri)) {
            is DocumentLink.Document -> onOpenDocument(link.document)
            is DocumentLink.External -> pendingUrl = link.url
            DocumentLink.Unsupported -> Unit
        }
    }
    pendingUrl?.let { url ->
        ExternalLinkDialog(
            url = url,
            onOpen = {
                pendingUrl = null
                external.openUrl(url)
            },
            onDismiss = { pendingUrl = null },
        )
    }
}
