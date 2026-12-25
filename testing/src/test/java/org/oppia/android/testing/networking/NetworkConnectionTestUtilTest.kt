@file:Suppress("DEPRECATION") // These references are needed for testing prod classes.

package org.oppia.android.testing.networking

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import dagger.Provides
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.logging.EnableConsoleLog
import org.oppia.android.util.logging.EnableFileLog
import org.oppia.android.util.logging.GlobalLogLevel
import org.oppia.android.util.logging.LogLevel
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

/** Test for [NetworkConnectionTestUtil]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(manifest = Config.NONE)
@SuppressLint("MissingPermission") // This is a warning produced by Android Studio's local checks.
class NetworkConnectionTestUtilTest {

  private val NO_CONNECTION = -1

  @Inject
  lateinit var context: Context

  @Inject
  lateinit var networkConnectionTestUtil: NetworkConnectionTestUtil

  lateinit var connectivityManager: ConnectivityManager

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    connectivityManager = context.getSystemService(
      Context.CONNECTIVITY_SERVICE
    ) as ConnectivityManager
  }

  private fun setUpTestApplicationComponent() {
    DaggerNetworkConnectionTestUtilTest_TestApplicationComponent.builder()
      .setApplication(ApplicationProvider.getApplicationContext())
      .build()
      .inject(this)
  }

  @Test
  fun testSetNetworkInfo_wifiShadowNetwork_connected_networkInfoIsWifiConnected() {
    networkConnectionTestUtil.setNetworkInfo(
      status = ConnectivityManager.TYPE_WIFI,
      networkState = NetworkInfo.State.CONNECTED
    )
    assertThat(connectivityManager.getActiveType()).isEqualTo(ConnectivityManager.TYPE_WIFI)
    assertThat(connectivityManager.getActiveState()).isEqualTo(NetworkInfo.State.CONNECTED)
  }

  @Test
  fun testSetNetworkInfo_wifiShadowNetwork_notConnected_networkInfoIsWifiDisconnected() {
    networkConnectionTestUtil.setNetworkInfo(
      status = ConnectivityManager.TYPE_WIFI,
      networkState = NetworkInfo.State.DISCONNECTED
    )
    assertThat(connectivityManager.getActiveType()).isEqualTo(ConnectivityManager.TYPE_WIFI)
    assertThat(connectivityManager.getActiveState()).isEqualTo(NetworkInfo.State.DISCONNECTED)
  }

  @Test
  fun testSetNetworkInfo_cellularShadowNetwork_connected_networkInfoIsCellularConnected() {
    networkConnectionTestUtil.setNetworkInfo(
      status = ConnectivityManager.TYPE_MOBILE,
      networkState = NetworkInfo.State.CONNECTED
    )
    assertThat(connectivityManager.getActiveType()).isEqualTo(ConnectivityManager.TYPE_MOBILE)
    assertThat(connectivityManager.getActiveState()).isEqualTo(NetworkInfo.State.CONNECTED)
  }

  @Test
  fun testSetNetworkInfo_cellularShadowNetwork_notConnected_networkInfoIsCellularDisconnected() {
    networkConnectionTestUtil.setNetworkInfo(
      status = ConnectivityManager.TYPE_MOBILE,
      networkState = NetworkInfo.State.DISCONNECTED
    )
    assertThat(connectivityManager.getActiveType()).isEqualTo(ConnectivityManager.TYPE_MOBILE)
    assertThat(connectivityManager.getActiveState()).isEqualTo(NetworkInfo.State.DISCONNECTED)
  }

  @Test
  fun testSetNetworkInfo_noActiveShadowNetwork_networkInfoIsNoNetwork() {
    networkConnectionTestUtil.setNetworkInfo(
      status = NO_CONNECTION,
      networkState = NetworkInfo.State.DISCONNECTED
    )
    assertThat(connectivityManager.getActiveType()).isEqualTo(NO_CONNECTION)
    assertThat(connectivityManager.getActiveState()).isEqualTo(NetworkInfo.State.DISCONNECTED)
  }

  @Test
  @Config(sdk = [Build.VERSION_CODES.Q])
  fun testSetNetworkCapabilities_wifi_capabilitiesAreWifi() {
    networkConnectionTestUtil.setNetworkCapabilities(
      transportType = NetworkCapabilities.TRANSPORT_WIFI
    )
    val capabilities = connectivityManager.getActiveCapabilities()
    assertThat(capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).isTrue()
  }

  @Test
  @Config(sdk = [Build.VERSION_CODES.Q])
  fun testSetNetworkCapabilities_cellular_capabilitiesAreCellular() {
    networkConnectionTestUtil.setNetworkCapabilities(
      transportType = NetworkCapabilities.TRANSPORT_CELLULAR
    )
    val capabilities = connectivityManager.getActiveCapabilities()
    assertThat(capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)).isTrue()
  }

  @Test
  @Config(sdk = [Build.VERSION_CODES.P])
  fun testSetNetworkCapabilities_ethernet_setsEthernetNetworkInfoType() {
    networkConnectionTestUtil.setNetworkCapabilities(
      transportType = NetworkCapabilities.TRANSPORT_ETHERNET
    )
    assertThat(connectivityManager.activeNetworkInfo?.type)
      .isEqualTo(ConnectivityManager.TYPE_ETHERNET)
  }

  @Test
  @Config(sdk = [Build.VERSION_CODES.Q])
  fun testSetNoActiveNetwork_afterSettingCapabilities_hasNoActiveNetwork() {
    networkConnectionTestUtil.setNetworkCapabilities(
      transportType = NetworkCapabilities.TRANSPORT_CELLULAR
    )
    networkConnectionTestUtil.setNoActiveNetwork()
    assertThat(connectivityManager.activeNetwork).isNull()
    assertThat(connectivityManager.activeNetworkInfo).isNull()
  }

  private fun ConnectivityManager.getActiveCapabilities() =
    activeNetwork?.let(this::getNetworkCapabilities)

  private fun ConnectivityManager.getActiveType() = activeNetworkInfo?.type

  private fun ConnectivityManager.getActiveState() = activeNetworkInfo?.state

  // TODO(#89): Move this to a common test application component.
  @Module
  class TestModule {
    @Provides
    @Singleton
    fun provideContext(application: Application): Context {
      return application
    }

    // TODO(#59): Either isolate these to their own shared test module, or use the real logging
    // module in tests to avoid needing to specify these settings for tests.
    @EnableConsoleLog
    @Provides
    fun provideEnableConsoleLog(): Boolean = true

    @EnableFileLog
    @Provides
    fun provideEnableFileLog(): Boolean = false

    @GlobalLogLevel
    @Provides
    fun provideGlobalLogLevel(): LogLevel = LogLevel.VERBOSE
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      FakeOppiaClockModule::class,
      RobolectricModule::class,
      TestModule::class
    ]
  )
  interface TestApplicationComponent {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder

      fun build(): TestApplicationComponent
    }

    fun inject(networkConnectionTestUtilTest: NetworkConnectionTestUtilTest)
  }
}
