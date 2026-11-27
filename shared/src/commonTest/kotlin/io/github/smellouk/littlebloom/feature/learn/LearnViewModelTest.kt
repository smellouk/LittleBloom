package io.github.smellouk.littlebloom.feature.learn

import io.github.smellouk.littlebloom.core.testing.FakeExternalActions
import io.github.smellouk.littlebloom.feature.legal.FakeBundledContent
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LearnViewModelTest {
    private val external = FakeExternalActions()
    private val session = LearnBrowserSession()
    private val bundled = FakeBundledContent(mutableMapOf("files/resources/laryngomalacia/en.json" to catalogue))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = LearnViewModel(LearnContentLoader(bundled), FixedLanguageProvider(), external, session)

    @Test
    fun select_cancel_neverOpensAndDoesNotConsent() =
        runTest {
            val vm = viewModel()
            val item =
                vm.state.value.content!!
                    .sections
                    .first()
                    .items
                    .first()
            vm.onAction(LearnAction.Select(item))
            assertEquals(item, vm.state.value.pending)
            assertTrue(external.openedUrls.isEmpty())
            vm.onAction(LearnAction.Cancel)
            vm.onAction(LearnAction.Confirm)
            assertNull(vm.state.value.pending)
            assertFalse(session.confirmed)
            assertTrue(external.openedUrls.isEmpty())
            vm.onAction(LearnAction.Select(item))
            assertEquals(item, vm.state.value.pending)
        }

    @Test
    fun confirm_revisit_opensOncePerTapWithoutAnotherPrompt() =
        runTest {
            val vm = viewModel()
            val item =
                vm.state.value.content!!
                    .sections
                    .first()
                    .items
                    .first()
            vm.onAction(LearnAction.Select(item))
            vm.onAction(LearnAction.Confirm)
            vm.onAction(LearnAction.Confirm)
            assertEquals(listOf(item.url), external.openedUrls)
            val revisited = viewModel()
            revisited.onAction(LearnAction.Select(item))
            assertNull(revisited.state.value.pending)
            assertEquals(listOf(item.url, item.url), external.openedUrls)
            val fresh =
                LearnViewModel(
                    LearnContentLoader(bundled),
                    FixedLanguageProvider(),
                    external,
                    LearnBrowserSession(),
                )
            fresh.onAction(LearnAction.Select(item))
            assertEquals(item, fresh.state.value.pending)
            assertEquals(2, external.openedUrls.size)
        }

    @Test
    fun select_unbundledItem_isIgnored() =
        runTest {
            val vm = viewModel()
            vm.onAction(LearnAction.Select(LearnItem("Other", "", "https://example.org/", "Other", "en")))
            assertNull(vm.state.value.pending)
            assertTrue(external.openedUrls.isEmpty())
        }

    @Test
    fun load_missingFile_retryRecovers() =
        runTest {
            bundled.files.clear()
            val vm = viewModel()
            assertTrue(vm.state.value.failed)
            bundled.files["files/resources/laryngomalacia/en.json"] = catalogue
            vm.onAction(LearnAction.Retry)
            assertFalse(vm.state.value.failed)
            assertEquals(
                1,
                vm.state.value.content!!
                    .version,
            )
        }

    companion object {
        private val catalogue =
            """
            {"version":1,"checked":"2026-11-27","sections":[
              {"type":"Article","items":[{"title":"Article","summary":"Summary","url":"https://example.org/article","publisher":"Hospital","language":"en"}]},
              {"type":"Parent story","items":[]},
              {"type":"Clinician video","items":[]},
              {"type":"Community","items":[]}
            ]}
            """.trimIndent()
    }
}
