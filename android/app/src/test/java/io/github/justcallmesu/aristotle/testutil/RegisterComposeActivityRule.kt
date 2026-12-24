package io.github.justcallmesu.aristotle.testutil

import android.content.ComponentName
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.robolectric.Shadows.shadowOf

/**
 * Registers [ComponentActivity] with Robolectric's package manager, because `ui-test-manifest`
 * (which declares it) is kept out of every APK. Must run before the compose rule launches it.
 */
class RegisterComposeActivityRule : ExternalResource() {
    override fun before() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager)
            .addActivityIfNotPresent(ComponentName(context.packageName, ComponentActivity::class.java.name))
    }
}

/** Orders [RegisterComposeActivityRule] outside [compose], so the activity is registered before it launches. */
fun registeredFirst(compose: ComposeContentTestRule): TestRule =
    RuleChain.outerRule(RegisterComposeActivityRule()).around(compose)
