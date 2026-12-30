package io.github.justcallmesu.aristotle.ui.cron

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W2g1 fix round: a job's Delete is enabled only online, scoped, not busy and armed. `CronArm.keys` already drops the arm
 * while offline or unscoped, so a view model cannot hold that state; the screen's own condition is pinned in its source.
 */
class CronDeleteSourceTest {
    private val enabled: String by lazy {
        val path = "src/main/java/io/github/justcallmesu/aristotle/ui/cron/CronScreen.kt"
        val source = listOf(File(path), File("app/$path")).first { it.exists() }.readText()
        val start = source.indexOf("onClick = { vm.askDelete(job.id) }")
        val line = source.indexOf("enabled =", start)
        source.substring(line, source.indexOf('\n', line))
    }

    @Test
    fun `Delete is enabled only online, scoped, not busy and armed`() {
        listOf("state.online", "!state.unscoped", "!busy", "CronArm.deleteKey(job.id) in state.armed").forEach {
            assertTrue("Delete's enabled condition has $it: $enabled", enabled.contains(it))
        }
    }
}
