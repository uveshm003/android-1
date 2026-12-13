package io.homeassistant.companion.android.common.sensors

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.LinkProperties
import android.net.Network
import dagger.hilt.android.testing.HiltTestApplication
import io.homeassistant.companion.android.common.data.servers.ServerManager
import io.homeassistant.companion.android.common.util.mdiName
import io.homeassistant.companion.android.database.sensor.Attribute
import io.homeassistant.companion.android.database.sensor.Sensor
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.unmockkAll
import java.net.InetAddress
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class NetworkSensorManagerTest {

    private lateinit var sensorManager: NetworkSensorManager
    private lateinit var context: Context
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var sensorRepository: SensorRepository
    private lateinit var serverManager: ServerManager

    private val ip6Sensor =
        Sensor(
            id = NetworkSensorManager.ip6Addresses.id,
            serverId = 1,
            enabled = true,
            state = "1",
            lastSentState = "1",
            lastSentIcon = NetworkSensorManager.ip6Addresses.statelessIcon.mdiName,
            icon = NetworkSensorManager.ip6Addresses.statelessIcon.mdiName,
            stateType = "int",
        )

    @Before
    fun setUp() {
        context = mockk(relaxed = true)
        connectivityManager = mockk()
        sensorRepository = mockk()
        serverManager = mockk()
        sensorManager = NetworkSensorManager(context, sensorRepository, serverManager)

        val network = mockk<Network>()
        val linkProperties = mockk<LinkProperties>()
        val linkAddress = mockk<LinkAddress> {
            every { address } returns InetAddress.getByName("2001:db8::2")
            every { this@mockk.toString() } returns "2001:db8::2/64"
        }
        every { context.getSystemService(ConnectivityManager::class.java) } returns connectivityManager
        every { context.checkPermission(any(), any(), any()) } returns PackageManager.PERMISSION_GRANTED
        every { connectivityManager.activeNetwork } returns network
        every { connectivityManager.getLinkProperties(network) } returns linkProperties
        every { linkProperties.linkAddresses } returns listOf(linkAddress)

        coEvery { sensorRepository.get(any()) } returns emptyList()
        coEvery { sensorRepository.get(NetworkSensorManager.ip6Addresses.id) } returns listOf(ip6Sensor)
        coJustRun { sensorRepository.update(any()) }
        coJustRun { sensorRepository.replaceAllAttributes(any(), any()) }
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `Given changed IPv6 address with the same count when requesting update then force update`() = runTest {
        val updatedSensor = slot<Sensor>()
        coEvery { sensorRepository.getFull(NetworkSensorManager.ip6Addresses.id) } returns mapOf(
            ip6Sensor to listOf(
                Attribute(NetworkSensorManager.ip6Addresses.id, "ip6_addresses", """["2001:db8::1/64"]""", "liststring"),
            ),
        )
        coJustRun { sensorRepository.update(capture(updatedSensor)) }

        sensorManager.requestSensorUpdate()

        assertEquals("1", updatedSensor.captured.state)
        assertNull(updatedSensor.captured.lastSentState)
        assertNull(updatedSensor.captured.lastSentIcon)
    }

    @Test
    fun `Given unchanged IPv6 addresses when requesting update then does not force update`() = runTest {
        val updatedSensor = slot<Sensor>()
        coEvery { sensorRepository.getFull(NetworkSensorManager.ip6Addresses.id) } returns mapOf(
            ip6Sensor to listOf(
                Attribute(NetworkSensorManager.ip6Addresses.id, "ip6_addresses", """["2001:db8::2/64"]""", "liststring"),
            ),
        )
        coJustRun { sensorRepository.update(capture(updatedSensor)) }

        sensorManager.requestSensorUpdate()

        assertEquals("1", updatedSensor.captured.lastSentState)
        assertEquals(NetworkSensorManager.ip6Addresses.statelessIcon.mdiName, updatedSensor.captured.lastSentIcon)
    }
}
