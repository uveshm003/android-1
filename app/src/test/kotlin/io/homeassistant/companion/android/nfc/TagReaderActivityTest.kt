package io.homeassistant.companion.android.nfc

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.homeassistant.companion.android.common.data.servers.ServerManager
import io.homeassistant.companion.android.di.ServerManagerModule
import io.homeassistant.companion.android.testing.unit.seedFakeAndroidId
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
@UninstallModules(ServerManagerModule::class)
@HiltAndroidTest
class TagReaderActivityTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @BindValue
    @JvmField
    val serverManager: ServerManager = mockk(relaxed = true) {
        coEvery { isRegistered() } returns false
    }

    @Before
    fun setUp() {
        ApplicationProvider.getApplicationContext<Context>().seedFakeAndroidId()
    }

    @Test
    fun `Given tag intent when activity is recreated then tag is not handled again`() {
        ActivityScenario.launch<TagReaderActivity>(tagIntent()).use { scenario ->
            scenario.recreate()

            // Handling a tag always starts by checking that a server is registered
            coVerify(exactly = 1) { serverManager.isRegistered() }
        }
    }

    private fun tagIntent(): Intent = Intent(
        Intent.ACTION_VIEW,
        "https://www.home-assistant.io/tag/5f0ba733-172f-430d-a7f8-e4ad940c88d7".toUri(),
        ApplicationProvider.getApplicationContext(),
        TagReaderActivity::class.java,
    )
}
