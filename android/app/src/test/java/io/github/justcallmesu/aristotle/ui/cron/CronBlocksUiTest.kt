package io.github.justcallmesu.aristotle.ui.cron

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalView
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.RpcError
import io.github.justcallmesu.aristotle.data.RpcException
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleStyles
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2g1: the Scheduled list and a job's page are Blocks on the page slot, and "New job" is a floating bar. The real screen over a fake link. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CronBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val context: Context = ApplicationProvider.getApplicationContext()
    private var density = 1f
    private lateinit var host: View
    private var block = Color.Unspecified
    private var surface = Color.Unspecified
    private var error = Color.Unspecified

    @After
    fun stop() = scope.cancel()

    private class Call(val params: JsonObject) {
        val action: String? get() = (params["action"] as? JsonPrimitive)?.content
    }

    private class FakeLink(var answer: suspend (Call) -> JsonElement) : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        override val events = MutableSharedFlow<InboundFrame>(extraBufferCapacity = 64)
        val calls = CopyOnWriteArrayList<Call>()

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            val call = Call(params)
            calls += call
            return answer(call)
        }

        override fun respond(requestId: String, result: JsonObject) = false
        override fun retryNow() = Unit

        fun actions(name: String) = calls.filter { it.action == name }
    }

    private fun px(dp: Int): Float = dp * density

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun json(text: String): JsonElement = HermesJson.parseToJsonElement(text)

    private fun waitFor(what: String, condition: () -> Boolean) = runBlocking {
        try {
            withTimeout(5_000) { while (!condition()) delay(5) }
        } catch (e: Exception) {
            throw AssertionError(what, e)
        }
    }

    private val digest = """{"job_id":"j1","name":"Digest","prompt_preview":"Read mail","schedule":"0 9 * * *","enabled":true,"state":"scheduled",
        "next_run_at":"2030-01-01T09:00:00+07:00","last_status":"ok","last_delivery_error":"smtp down"}"""
    private val backup = """{"job_id":"j2","name":"Backup","prompt_preview":"Copy files","schedule":"every 30m","enabled":true,"state":"scheduled",
        "next_run_at":"2030-01-01T09:30:00+07:00","last_status":"error","last_error":"disk full"}"""
    private var jobs = "$digest,$backup"
    private var extra = ""
    private var change: (Call) -> JsonElement = { json("""{"success":true}""") }

    private fun hermes(call: Call): JsonElement =
        if (call.action == "list") json("""{$extra"success":true,"jobs":[$jobs]}""") else change(call)

    /** A view model over [link], listed when [online]. */
    private fun start(link: FakeLink = FakeLink(::hermes), profile: String? = null, online: Boolean = true): Pair<FakeLink, CronViewModel> {
        val vm = CronViewModel(link, profile, CronTimings(changeWindowMillis = 100, pollMillis = 60_000), scope = scope)
        if (online) {
            link.state.value = LinkState.Online("pc", lan, 1)
            waitFor("listed") { vm.uiState.value.jobs != null || vm.uiState.value.problem != null }
        }
        return link to vm
    }

    @Composable
    private fun Themed(body: @Composable () -> Unit) {
        AristotleTheme(darkTheme = false) {
            density = LocalDensity.current.density
            host = LocalView.current
            block = AristotleSurfaces.block
            surface = MaterialTheme.colorScheme.surface
            error = MaterialTheme.colorScheme.error
            body()
        }
    }

    private fun screen(vm: CronViewModel, navInset: Int = 0) {
        rule.setContent { Themed { Column(Modifier.fillMaxSize()) { Box(Modifier.weight(1f)) { CronScreen(vm, "pm", onBack = {}) } } } }
        rule.waitForIdle()
        if (navInset > 0) {
            // Robolectric reports no insets; hand the compose view a navigation bar
            val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, px(navInset).toInt())).build()
            rule.runOnUiThread { host.dispatchApplyWindowInsets(insets.toWindowInsets()!!) }
            rule.waitForIdle()
        }
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap. */
    private fun drawn(vm: CronViewModel): Bitmap {
        rule.setContent {
            Themed {
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize().testTag("screen")) { CronScreen(vm, "pm", onBack = {}) }
                }
            }
        }
        rule.waitForIdle()
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        return image
    }

    private fun boundsOf(text: String): Rect {
        val nodes = rule.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("\"$text\" is on screen", nodes.isNotEmpty())
        return nodes.first().boundsInWindow
    }

    private fun clickable(text: String) = rule.onNode(hasClickAction() and hasText(text))

    private fun pixel(image: Bitmap, xDp: Int, y: Float) = image.getPixel(px(xDp).toInt(), y.toInt())

    private fun assertOnBlock(image: Bitmap, text: String, xDp: Int = 10) {
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), pixel(image, xDp, boundsOf(text).center.y))
    }

    private fun colorOf(text: String): Color {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        return layoutOf(node).layoutInput.style.color
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val out = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(out)
        return out.first()
    }

    private val newJob get() = rule.onAllNodesWithText(string(R.string.cron_new))

    @Test
    fun `all job rows sit in one block on the slot with no divider between them`() {
        val image = drawn(start().second)
        val rows = listOf("Digest", "Backup").map { clickable(it).fetchSemanticsNode().boundsInWindow }
        listOf("Digest", "Backup").forEach { assertOnBlock(image, it) }
        assertEquals("rows of one block touch", rows[0].bottom, rows[1].top, 1f)
        listOf(10, 150).forEach { assertEquals("no divider at $it dp", block.toArgb(), pixel(image, it, rows[0].bottom)) }
        assertNotEquals("the block is inset by the 8 dp slot", block.toArgb(), pixel(image, 4, rows[0].bottom))
    }

    @Test
    fun `a job name is one line in the list title style, a row is one button of at least 72 dp`() {
        screen(start().second)
        val name = layoutOf(rule.onNodeWithText("Digest", useUnmergedTree = true).fetchSemanticsNode())
        val title = AristotleStyles(1f).listTitle
        assertEquals(title.fontSize, name.layoutInput.style.fontSize)
        assertEquals(title.fontFamily, name.layoutInput.style.fontFamily)
        assertEquals(title.fontWeight, name.layoutInput.style.fontWeight)
        assertEquals(1, name.lineCount)
        val row = clickable("Digest").fetchSemanticsNode()
        assertEquals(Role.Button, row.config.getOrNull(SemanticsProperties.Role))
        assertTrue("a row is at least 72 dp: ${row.boundsInRoot}", row.boundsInRoot.height >= px(72) - 1f)
    }

    @Test
    fun `a row without a result line is still at least 72 dp`() {
        jobs = """{"job_id":"j3","name":"Plain","schedule":"every 30m","enabled":true,"state":"scheduled"}"""
        screen(start().second)
        val row = clickable("Plain").fetchSemanticsNode().boundsInRoot
        assertTrue("a row is at least 72 dp: $row", row.height >= px(72) - 1f)
    }

    @Test
    fun `a failed result keeps the error colour on the row`() {
        screen(start().second)
        assertEquals(error, colorOf(string(R.string.cron_last_failed)))
        assertNotEquals(error, colorOf(string(R.string.cron_last_ok)))
    }

    @Test
    fun `each row keeps its switch, which still toggles once armed, and a tap on the row opens the job`() {
        val (link, vm) = start()
        screen(vm)
        assertEquals(2, rule.onAllNodes(isToggleable()).fetchSemanticsNodes().size)
        waitFor("armed") { "toggle:j1:true" in vm.uiState.value.armed }
        rule.waitForIdle()
        rule.onAllNodes(isToggleable())[0].performClick()
        waitFor("paused") { link.actions("pause").isNotEmpty() }
        clickable("Backup").performClick()
        rule.waitForIdle()
        assertEquals("j2", vm.uiState.value.open)
        rule.onNodeWithText(string(R.string.cron_fact_schedule)).assertExists()
    }

    @Test
    fun `New job is a full width bar item with a button role and opens the form`() {
        val (_, vm) = start()
        screen(vm, navInset = 48)
        val item = rule.onNode(hasClickAction() and hasText(string(R.string.cron_new))).fetchSemanticsNode()
        val root = rule.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        assertEquals(Role.Button, item.config.getOrNull(SemanticsProperties.Role))
        assertEquals("the bar item starts after the 12 dp inset and its 8 dp padding", px(20), item.boundsInRoot.left, 1f)
        assertEquals("and ends at the same distance from the right", root.right - px(20), item.boundsInRoot.right, 1f)
        assertTrue("at least 48 dp: ${item.boundsInRoot}", item.boundsInRoot.height >= px(48) - 1f)
        assertEquals("the bar item's bottom is the 48 dp navigation bar plus 16 dp above the screen's bottom", root.bottom - px(48 + 16), item.boundsInRoot.bottom, 1f)
        clickable(string(R.string.cron_new)).performClick()
        rule.waitForIdle()
        assertTrue(vm.uiState.value.form != null)
        newJob.assertCountEquals(0)
    }

    private fun assertNoBar(vm: CronViewModel) {
        screen(vm)
        newJob.assertCountEquals(0)
    }

    @Test
    fun `the bar is hidden while offline`() {
        val (link, vm) = start()
        link.state.value = LinkState.Connecting
        waitFor("offline") { !vm.uiState.value.online }
        assertNoBar(vm)
    }

    @Test
    fun `the bar is hidden when the profile is unscoped`() {
        val (_, vm) = start(profile = "pm")
        assertTrue(vm.uiState.value.unscoped)
        assertNoBar(vm)
    }

    @Test
    fun `the bar is hidden on a problem that follows a list`() {
        var failing = false
        val (_, vm) = start(FakeLink { call -> if (call.action == "list" && failing) throw RpcException(RpcError(4064, "gone"), "x") else hermes(call) })
        failing = true
        vm.refresh()
        waitFor("problem") { vm.uiState.value.problem != null }
        assertTrue(vm.uiState.value.jobs != null)
        assertNoBar(vm)
    }

    @Test
    fun `the bar is hidden while the first list is on its way`() {
        val link = FakeLink { awaitCancellation() }
        val (_, vm) = start(link, online = false)
        link.state.value = LinkState.Online("pc", lan, 1)
        waitFor("online") { vm.uiState.value.online }
        assertNoBar(vm)
    }

    @Test
    fun `the bar is hidden on a job's page`() {
        val (_, vm) = start()
        vm.open("j1")
        assertNoBar(vm)
    }

    @Test
    fun `the last row scrolls clear of the bar`() {
        jobs = (1..12).joinToString(",") { """{"job_id":"k$it","name":"Job $it","schedule":"every 30m","enabled":true,"state":"scheduled"}""" }
        screen(start().second, navInset = 48)
        repeat(4) { rule.onNode(hasScrollAction()).performTouchInput { swipeUp() } }
        rule.waitForIdle()
        val last = clickable("Job 12").fetchSemanticsNode().boundsInRoot
        val bar = rule.onNode(hasClickAction() and hasText(string(R.string.cron_new))).fetchSemanticsNode().boundsInRoot
        assertTrue("the last row ($last) ends above the bar item ($bar)", last.bottom <= bar.top - px(8))
    }

    @Test
    fun `a refusal's snackbar sits above the bar`() {
        val link = FakeLink(::hermes)
        change = { throw RpcException(RpcError(4064, "nope"), "x") }
        val (_, vm) = start(link)
        screen(vm, navInset = 48)
        waitFor("armed") { "toggle:j1:true" in vm.uiState.value.armed }
        rule.waitForIdle()
        rule.onAllNodes(isToggleable())[0].performClick()
        val text = string(R.string.cron_refused, "nope")
        rule.waitUntil(5_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        val snackbar = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
        val bar = rule.onNode(hasClickAction() and hasText(string(R.string.cron_new))).fetchSemanticsNode().boundsInRoot
        assertTrue("the snackbar ($snackbar) ends above the bar ($bar)", snackbar.bottom <= bar.top - px(8) + 1f)
    }

    @Test
    fun `offline, unscoped and warning notices are blocks and keep their text`() {
        extra = """"gateway_running":false,"warning":"No gateway runs",""" // Hermes' own warning, the profile has no `scoped`
        val (link, vm) = start(profile = "pm")
        link.state.value = LinkState.Connecting
        waitFor("offline") { !vm.uiState.value.online }
        val image = drawn(vm)
        listOf(R.string.cron_offline, R.string.cron_unscoped).forEach { assertOnBlock(image, string(it)) }
        assertOnBlock(image, "No gateway runs")
        assertEquals(px(28), boundsOf("No gateway runs").left, 1f)
    }

    @Test
    fun `the problem body is one block with its text and a Retry that lists again`() {
        var failing = true
        val link = FakeLink { call -> if (call.action == "list" && failing) throw RpcException(RpcError(4064, "profile gone"), "x") else hermes(call) }
        val (_, vm) = start(link)
        val image = drawn(vm)
        assertOnBlock(image, string(R.string.cron_failed))
        assertOnBlock(image, "profile gone")
        newJob.assertCountEquals(0)
        failing = false
        clickable(string(R.string.cron_retry)).performClick()
        waitFor("listed again") { vm.uiState.value.jobs != null }
        assertTrue(link.actions("list").size >= 2)
    }

    @Test
    fun `the empty body is one block with its title and body`() {
        jobs = ""
        val image = drawn(start().second)
        assertOnBlock(image, string(R.string.cron_empty_title))
        assertOnBlock(image, string(R.string.cron_empty_body))
        assertEquals(px(28), boundsOf(string(R.string.cron_empty_title)).left, 1f)
    }

    @Test
    @Config(qualifiers = "w360dp-h1600dp") // tall enough that the whole page is in the drawn window
    fun `a job page has its active row, facts, prompt and delete each in a block, and the quiet lines outside`() {
        val (_, vm) = start()
        vm.open("j1")
        val image = drawn(vm)
        assertOnBlock(image, string(R.string.cron_active))
        listOf(R.string.cron_fact_schedule, R.string.cron_fact_last_run, R.string.cron_fact_last_result).forEach {
            assertOnBlock(image, string(it))
            assertEquals(px(28), boundsOf(string(it)).left, 1f)
        }
        assertOnBlock(image, string(R.string.cron_fact_prompt))
        assertOnBlock(image, "Read mail")
        assertOnBlock(image, "smtp down")
        assertOnBlock(image, string(R.string.cron_delete), xDp = 12)
        assertNotEquals("the PC-only line is quiet text between blocks", block.toArgb(), pixel(image, 10, boundsOf(string(R.string.cron_pc_only)).center.y))
        assertTrue(rule.onNodeWithText(string(R.string.cron_fact_prompt), useUnmergedTree = true).fetchSemanticsNode().config.contains(SemanticsProperties.Heading))
    }

    @Test
    fun `the active row of a job page is one switch that toggles once armed`() {
        val (link, vm) = start()
        vm.open("j1")
        screen(vm)
        val toggle = rule.onNode(isToggleable())
        assertEquals(Role.Switch, toggle.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        waitFor("armed") { "toggle:j1:true" in vm.uiState.value.armed }
        rule.waitForIdle()
        toggle.performClick()
        waitFor("paused") { link.actions("pause").isNotEmpty() }
    }

    @Test
    fun `Delete stays an error coloured button, enabled only once armed`() {
        val (_, vm) = start()
        vm.open("j1")
        screen(vm)
        val delete = string(R.string.cron_delete)
        rule.onNode(hasClickAction() and hasText(delete)).assertIsNotEnabled()
        waitFor("armed") { "delete:j1" in vm.uiState.value.armed }
        rule.waitForIdle()
        rule.onNode(hasClickAction() and hasText(delete)).assertIsEnabled()
        assertEquals(error, colorOf(delete))
    }

    @Test
    fun `Delete is disabled while offline`() {
        val (link, vm) = start()
        vm.open("j1")
        screen(vm)
        waitFor("armed") { "delete:j1" in vm.uiState.value.armed }
        rule.waitForIdle()
        val delete = rule.onNode(hasClickAction() and hasText(string(R.string.cron_delete)))
        delete.assertIsEnabled()
        link.state.value = LinkState.Connecting
        waitFor("offline") { !vm.uiState.value.online }
        rule.waitForIdle()
        delete.assertIsNotEnabled()
    }

    @Test
    fun `a failed last result is an error coloured fact`() {
        val (_, vm) = start()
        vm.open("j2")
        screen(vm)
        assertEquals(error, colorOf(string(R.string.cron_last_failed)))
        rule.onNodeWithText("disk full").assertExists()
    }

    @Test
    fun `the active row of a job page keeps the 64 dp two-line height`() {
        val (_, vm) = start()
        vm.open("j1")
        screen(vm)
        val row = rule.onNode(isToggleable()).fetchSemanticsNode().boundsInRoot
        assertEquals("two lines: ${row.height}", px(64), row.height, 1f)
    }

    @Test
    @Config(qualifiers = "w840dp-h1600dp")
    fun `a one-line banner is at least 56 dp tall, not a pill`() {
        extra = """"gateway_running":false,"warning":"No gateway runs","""
        val image = drawn(start().second)
        val text = boundsOf("No gateway runs")
        val x = 200
        assertEquals("the probe is on the block", block.toArgb(), pixel(image, x, text.center.y))
        var top = text.center.y
        while (pixel(image, x, top - 1) == block.toArgb()) top--
        var bottom = text.center.y
        while (pixel(image, x, bottom + 1) == block.toArgb()) bottom++
        assertTrue("the banner is ${(bottom - top) / density} dp tall", bottom - top + 1 >= px(56) - 1f)
    }

    @Test
    fun `the list switch keeps its Active description`() {
        screen(start().second)
        val nodes = rule.onAllNodes(isToggleable()).fetchSemanticsNodes()
        assertEquals(2, nodes.size)
        nodes.forEach { assertEquals(listOf(string(R.string.cron_active)), it.config.getOrNull(SemanticsProperties.ContentDescription)) }
    }

    @Test
    fun `a long job name stays on one line and is ellipsized`() {
        jobs = """{"job_id":"j9","name":"A very long job name that cannot possibly fit on one line of a phone","schedule":"every 30m","enabled":true,"state":"scheduled"}"""
        screen(start().second)
        val name = layoutOf(rule.onNodeWithText("A very long job name", substring = true, useUnmergedTree = true).fetchSemanticsNode())
        assertEquals(1, name.lineCount)
        assertTrue("ellipsized", name.isLineEllipsized(0))
    }
}
