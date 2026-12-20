package cn.anitabi.navigator.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import cn.anitabi.navigator.data.network.direct.UsageCounter
import cn.anitabi.navigator.security.ApiKey
import cn.anitabi.navigator.security.KeyService
import cn.anitabi.navigator.security.PastedKey
import cn.anitabi.navigator.security.parsePastedKey
import cn.anitabi.navigator.ui.TestTags
import cn.anitabi.navigator.ui.copy.CommonCopy
import cn.anitabi.navigator.ui.copy.KeyCopy
import cn.anitabi.navigator.ui.copy.keyTestMessage
import cn.anitabi.navigator.ui.design.DialogAction
import cn.anitabi.navigator.ui.design.InkDialog
import cn.anitabi.navigator.ui.design.LocalAppColors
import cn.anitabi.navigator.ui.design.Notice
import cn.anitabi.navigator.ui.design.PageBar
import cn.anitabi.navigator.ui.design.PageTitle
import cn.anitabi.navigator.ui.design.RowGroup
import cn.anitabi.navigator.ui.design.SectionTitle
import cn.anitabi.navigator.ui.design.SettingRow
import cn.anitabi.navigator.ui.design.Space
import cn.anitabi.navigator.ui.design.ValueRow
import cn.anitabi.navigator.ui.map.collectKeys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val HOW_TO_URL = "$REPOSITORY_URL/docs/KEYS.md"

/** The map comes first: it is the first thing missed without a key. */
private val ORDER = listOf(KeyService.MAPBOX, KeyService.AMAP, KeyService.GOOGLE)

/** What the last thing done with a key came to. */
private data class KeyNote(val text: String, val warning: Boolean = false)

/**
 * The user's own keys, one block for each service. A key is pasted, tested and deleted here; once
 * it is stored only its last four characters are ever shown again.
 */
@Composable
fun KeysScreen(desk: KeyDesk, onBack: () -> Unit) {
    val keys by desk.keys.collectKeys()
    // Counts the finished tests: Google's also uses up one route, which the block below shows.
    var tested by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(LocalAppColors.current.surface).testTag(TestTags.KEYS)) {
        PageBar(CommonCopy.BACK, onBack)
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(TestTags.KEYS_CONTENT), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = Space.l, end = Space.l, bottom = Space.xxl),
            ) {
                PageTitle(KeyCopy.TITLE)
                Notice(KeyCopy.INTRO)
                Notice(KeyCopy.PRIVACY)
                ORDER.forEach { service ->
                    KeyBlock(service, desk, keys?.get(service), loading = keys == null, onTested = { tested++ }) {
                        if (service == KeyService.GOOGLE) {
                            UsageRow(KeyCopy.ROUTES_USED, desk, UsageCounter.GOOGLE_ROUTES, tested)
                            UsageRow(KeyCopy.MATRIX_USED, desk, UsageCounter.GOOGLE_MATRIX, tested)
                        }
                    }
                }
                SectionTitle(KeyCopy.TRANSITOUS)
                RowGroup { UsageRow(KeyCopy.TRANSITOUS_USED, desk, UsageCounter.TRANSITOUS, tested) }
                Notice(KeyCopy.TRANSITOUS_USE)
            }
        }
    }
}

@Composable
private fun UsageRow(label: String, desk: KeyDesk, counter: UsageCounter, tested: Int) {
    val used by produceState<Int?>(null, desk, counter, tested) { value = desk.used(counter) }
    ValueRow(label, value = used?.let { KeyCopy.used(it, counter.limit) } ?: KeyCopy.READING)
}

@Composable
private fun KeyBlock(
    service: KeyService,
    desk: KeyDesk,
    key: ApiKey?,
    loading: Boolean,
    onTested: () -> Unit,
    usage: @Composable ColumnScope.() -> Unit,
) {
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<KeyNote?>(null) }
    var test by remember { mutableStateOf<Job?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    // A test of the key that was there before says nothing about the one that replaced it.
    val stopTest = { test?.cancel(); test = null }

    SectionTitle(KeyCopy.name(service))
    RowGroup(Modifier.testTag(TestTags.keyBlock(service.name))) {
        ValueRow(KeyCopy.KEY, value = keyState(key, loading))
        usage()
        SettingRow(if (key == null) KeyCopy.PASTE else KeyCopy.REPLACE, onClick = {
            stopTest()
            scope.launch { note = pasteKey(service, clipboard, desk) }
        }, modifier = Modifier.testTag(TestTags.keyPaste(service.name)))
        if (key != null) {
            SettingRow(KeyCopy.TEST, onClick = {
                if (test == null) {
                    note = null
                    test = scope.launch {
                        note = testKey(service, desk)
                        test = null
                        onTested()
                    }
                }
            }, value = KeyCopy.TESTING.takeIf { test != null }, modifier = Modifier.testTag(TestTags.keyTest(service.name)))
            SettingRow(KeyCopy.DELETE, onClick = { deleting = true }, modifier = Modifier.testTag(TestTags.keyDelete(service.name)))
        }
        SettingRow(KeyCopy.HOW_TO, onClick = { runCatching { uriHandler.openUri(HOW_TO_URL) } })
    }
    note?.let { Notice(it.text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, warning = it.warning) }
    Notice(KeyCopy.use(service))
    if (service == KeyService.GOOGLE) Notice(KeyCopy.USAGE_NOTE)

    if (deleting) DeleteKeyDialog(service, onKeep = { deleting = false }, onDelete = {
        deleting = false
        stopTest()
        note = null
        scope.launch { desk.remove(service) }
    })
}

@Composable
private fun DeleteKeyDialog(service: KeyService, onKeep: () -> Unit, onDelete: () -> Unit) = InkDialog(
    onDismissRequest = onKeep,
    title = { Text(KeyCopy.deleteTitle(service)) },
    text = { Text(KeyCopy.DELETE_BODY) },
    dismissButton = { DialogAction(KeyCopy.KEEP, onKeep) },
    confirmButton = { DialogAction(KeyCopy.DELETE, onDelete, Modifier.testTag(TestTags.KEY_DELETE_CONFIRM), warning = true) },
)

private fun keyState(key: ApiKey?, loading: Boolean): String = when {
    loading -> KeyCopy.READING
    key == null -> KeyCopy.EMPTY
    else -> KeyCopy.filled(key.tail)
}

/** Takes the key from the clipboard. What was copied is only looked at, never shown or logged. */
private suspend fun pasteKey(service: KeyService, clipboard: Clipboard, desk: KeyDesk): KeyNote {
    val copied = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text
    if (copied.isNullOrBlank()) return KeyNote(KeyCopy.NOTHING_COPIED, warning = true)
    return when (val pasted = parsePastedKey(service, copied.toString())) {
        is PastedKey.Refused -> KeyNote(KeyCopy.refused(pasted.problem), warning = true)
        is PastedKey.Usable ->
            if (desk.save(service, pasted.key)) KeyNote(KeyCopy.SAVED) else KeyNote(KeyCopy.SAVE_FAILED, warning = true)
    }
}

private suspend fun testKey(service: KeyService, desk: KeyDesk): KeyNote = try {
    desk.check(service)
    KeyNote(KeyCopy.WORKS)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    KeyNote(keyTestMessage(service, failure), warning = true)
}
