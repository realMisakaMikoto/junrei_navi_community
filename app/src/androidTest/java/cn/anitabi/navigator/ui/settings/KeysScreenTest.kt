package cn.anitabi.navigator.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import cn.anitabi.navigator.data.network.ApiException
import cn.anitabi.navigator.data.network.KeyProblem
import cn.anitabi.navigator.data.network.direct.UsageCounter
import cn.anitabi.navigator.security.ApiKey
import cn.anitabi.navigator.security.ApiKeys
import cn.anitabi.navigator.security.KeyService
import cn.anitabi.navigator.ui.TestTags
import cn.anitabi.navigator.ui.copy.KeyCopy
import cn.anitabi.navigator.ui.theme.AnitabiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The page for the user's keys, with a desk that keeps them in memory and asks nobody. */
class KeysScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val desk = MemoryKeyDesk()
    private val clipboard = FakeClipboard()

    private fun show() = composeRule.setContent {
        AnitabiTheme {
            CompositionLocalProvider(LocalClipboard provides clipboard) { KeysScreen(desk, onBack = {}) }
        }
    }

    private fun tap(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()

    @Test
    fun aPastedKeyIsSavedAndOnlyItsEndIsShown() {
        clipboard.copied = " $KEY\n"
        show()
        composeRule.onNodeWithTag(TestTags.keyTest(AMAP)).assertDoesNotExist()
        tap(TestTags.keyPaste(AMAP))

        composeRule.onNodeWithText(KeyCopy.SAVED).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(KeyCopy.filled("0001")).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(KEY, substring = true).fetchSemanticsNodes().let { assertEquals(0, it.size) }
        assertEquals(mapOf(KeyService.AMAP to ApiKey(KEY)), desk.keys.keys.value)
    }

    @Test
    fun whatIsNoKeyIsRefusedAndTheOldKeyStays() {
        desk.state.value = mapOf(KeyService.MAPBOX to ApiKey("pk.$KEY"))
        clipboard.copied = "sk.$KEY"
        show()
        tap(TestTags.keyPaste(MAPBOX))
        composeRule.onNodeWithText(KeyCopy.SECRET_TOKEN).performScrollTo().assertIsDisplayed()

        clipboard.copied = null
        tap(TestTags.keyPaste(MAPBOX))
        composeRule.onNodeWithText(KeyCopy.NOTHING_COPIED).performScrollTo().assertIsDisplayed()
        assertEquals(ApiKey("pk.$KEY"), desk.keys.key(KeyService.MAPBOX))
    }

    @Test
    fun theTestSaysWhatIsWrongAndShowsWhatItUsed() {
        desk.state.value = mapOf(KeyService.GOOGLE to ApiKey(KEY))
        desk.failure = ApiException.KeyRejected(KeyService.GOOGLE, KeyProblem.BILLING)
        show()
        // Routes and travel times both start at nothing.
        assertEquals(2, composeRule.onAllNodesWithText(KeyCopy.used(0, 9_000)).fetchSemanticsNodes().size)
        tap(TestTags.keyTest(GOOGLE))
        composeRule.onNodeWithText(KeyCopy.rejected(KeyService.GOOGLE, KeyProblem.BILLING)).performScrollTo().assertIsDisplayed()

        desk.failure = null
        tap(TestTags.keyTest(GOOGLE))
        composeRule.onNodeWithText(KeyCopy.WORKS).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(KeyCopy.used(2, 9_000)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun deletingAsksFirst() {
        desk.state.value = mapOf(KeyService.GOOGLE to ApiKey(KEY))
        show()
        tap(TestTags.keyDelete(GOOGLE))
        composeRule.onNodeWithText(KeyCopy.deleteTitle(KeyService.GOOGLE)).assertIsDisplayed()
        composeRule.onNodeWithText(KeyCopy.KEEP).performClick()
        assertEquals(1, desk.keys.keys.value.size)

        tap(TestTags.keyDelete(GOOGLE))
        composeRule.onNodeWithTag(TestTags.KEY_DELETE_CONFIRM).performClick()
        composeRule.waitForIdle()
        assertEquals(emptyMap<KeyService, ApiKey>(), desk.keys.keys.value)
    }

    private class MemoryKeyDesk : KeyDesk {
        val state = MutableStateFlow<Map<KeyService, ApiKey>>(emptyMap())
        var failure: ApiException? = null
        private var checks = 0

        override val keys = object : ApiKeys {
            override val keys get() = state
        }

        override suspend fun save(service: KeyService, key: ApiKey): Boolean {
            state.update { it + (service to key) }
            return true
        }

        override suspend fun remove(service: KeyService) = state.update { it - service }

        override suspend fun check(service: KeyService) {
            checks++
            failure?.let { throw it }
        }

        override suspend fun used(counter: UsageCounter): Int = if (counter == UsageCounter.GOOGLE_ROUTES) checks else 0
    }

    private class FakeClipboard : Clipboard {
        var copied: String? = null

        override suspend fun getClipEntry(): ClipEntry? = copied?.let { ClipEntry(ClipData.newPlainText("TEST_ONLY", it)) }
        override suspend fun setClipEntry(clipEntry: ClipEntry?) = error("The page never writes to the clipboard")
        override val nativeClipboard: ClipboardManager
            get() = error("The page only reads through getClipEntry")
    }

    private companion object {
        const val KEY = "TEST_ONLY_KEY_0001"
        val AMAP = KeyService.AMAP.name
        val GOOGLE = KeyService.GOOGLE.name
        val MAPBOX = KeyService.MAPBOX.name
    }
}
