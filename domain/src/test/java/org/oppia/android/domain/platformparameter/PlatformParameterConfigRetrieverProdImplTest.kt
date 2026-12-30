package org.oppia.android.domain.platformparameter

import android.app.Application
import android.content.Context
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
import org.oppia.android.app.model.FeatureFlagDefinition
import org.oppia.android.app.model.FeatureFlagId
import org.oppia.android.app.model.FeatureFlagId.DOWNLOADS_SUPPORT
import org.oppia.android.app.model.FeatureFlagId.EDGE_TO_EDGE
import org.oppia.android.app.model.FeatureFlagId.SPOTLIGHT_UI
import org.oppia.android.app.model.PlatformParameterDefinition
import org.oppia.android.app.model.PlatformParameterId
import org.oppia.android.app.model.PlatformParameterValue
import org.oppia.android.app.model.SupportedFeatureFlags
import org.oppia.android.app.model.SupportedPlatformParameters
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.caching.AssetRepository
import org.oppia.android.util.caching.testing.FakeAssetRepository
import org.oppia.android.util.locale.testing.LocaleTestModule
import org.oppia.android.util.logging.LoggerModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [PlatformParameterConfigRetrieverProdImpl]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = PlatformParameterConfigRetrieverProdImplTest.TestApplication::class)
class PlatformParameterConfigRetrieverProdImplTest {
  private companion object {
    private val DOWNLOADS_SUPPORT_DISABLED =
      createFlag(DOWNLOADS_SUPPORT, "android_enable_downloads_support", isEnabled = false)
    private val SPOTLIGHT_UI_DISABLED =
      createFlag(SPOTLIGHT_UI, "android_enable_spotlight_ui", isEnabled = false)
    private val EDGE_TO_EDGE_ENABLED =
      createFlag(EDGE_TO_EDGE, "android_enable_edge_to_edge", isEnabled = true)

    private fun createFlag(
      id: FeatureFlagId,
      remoteServerName: String,
      isEnabled: Boolean
    ): FeatureFlagDefinition {
      return FeatureFlagDefinition.newBuilder().apply {
        this.id = id
        this.remoteServerName = remoteServerName
        this.defaultIsEnabled = isEnabled
      }.build()
    }

    private fun createOverride(id: FeatureFlagId, isEnabled: Boolean): FeatureFlagDefinition {
      return FeatureFlagDefinition.newBuilder().apply {
        this.id = id
        this.defaultIsEnabled = isEnabled
      }.build()
    }

    private fun createFlags(vararg definitions: FeatureFlagDefinition): SupportedFeatureFlags {
      return SupportedFeatureFlags.newBuilder().addAllFeatureFlagDefinition(definitions.toList())
        .build()
    }
  }

  @Inject lateinit var fakeAssetRepository: FakeAssetRepository
  @Inject lateinit var configRetriever: PlatformParameterConfigRetrieverProdImpl

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
  }

  @Test
  fun testLoadSupportedFeatureFlags_noOverrides_returnsBaseFlags() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)

    val flags = configRetriever.loadSupportedFeatureFlags()

    assertThat(flags.featureFlagDefinitionList)
      .containsExactly(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
      .inOrder()
  }

  @Test
  fun testLoadSupportedFeatureFlags_withOverrides_returnsEachFlagOnce() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(
      createOverride(SPOTLIGHT_UI, isEnabled = true),
      createOverride(EDGE_TO_EDGE, isEnabled = false)
    )

    val flags = configRetriever.loadSupportedFeatureFlags()

    assertThat(flags.featureFlagDefinitionList.map { it.id })
      .containsExactly(DOWNLOADS_SUPPORT, SPOTLIGHT_UI, EDGE_TO_EDGE)
  }

  @Test
  fun testLoadSupportedFeatureFlags_overrideEnablesFlag_returnsFlagAsEnabled() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(createOverride(SPOTLIGHT_UI, isEnabled = true))

    val flags = configRetriever.loadSupportedFeatureFlags()

    val spotlightFlag = flags.featureFlagDefinitionList.single { it.id == SPOTLIGHT_UI }
    assertThat(spotlightFlag.defaultIsEnabled).isTrue()
  }

  @Test
  fun testLoadSupportedFeatureFlags_overrideDisablesFlag_returnsFlagAsDisabled() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(createOverride(EDGE_TO_EDGE, isEnabled = false))

    val flags = configRetriever.loadSupportedFeatureFlags()

    val edgeToEdgeFlag = flags.featureFlagDefinitionList.single { it.id == EDGE_TO_EDGE }
    assertThat(edgeToEdgeFlag.defaultIsEnabled).isFalse()
  }

  @Test
  fun testLoadSupportedFeatureFlags_withOverride_keepsRemoteServerNameOfBaseFlag() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(createOverride(SPOTLIGHT_UI, isEnabled = true))

    val flags = configRetriever.loadSupportedFeatureFlags()

    val spotlightFlag = flags.featureFlagDefinitionList.single { it.id == SPOTLIGHT_UI }
    assertThat(spotlightFlag.remoteServerName).isEqualTo("android_enable_spotlight_ui")
  }

  @Test
  fun testLoadSupportedFeatureFlags_withOverrides_keepsOrderOfBaseFlags() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(
      createOverride(EDGE_TO_EDGE, isEnabled = false),
      createOverride(DOWNLOADS_SUPPORT, isEnabled = true)
    )

    val flags = configRetriever.loadSupportedFeatureFlags()

    assertThat(flags.featureFlagDefinitionList.map { it.id })
      .containsExactly(DOWNLOADS_SUPPORT, SPOTLIGHT_UI, EDGE_TO_EDGE)
      .inOrder()
  }

  @Test
  fun testLoadSupportedFeatureFlags_withOverride_doesNotChangeOtherFlags() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, EDGE_TO_EDGE_ENABLED)
    setFlagOverrides(createOverride(SPOTLIGHT_UI, isEnabled = true))

    val flags = configRetriever.loadSupportedFeatureFlags()

    assertThat(flags.featureFlagDefinitionList)
      .containsAtLeast(DOWNLOADS_SUPPORT_DISABLED, EDGE_TO_EDGE_ENABLED)
  }

  @Test
  fun testLoadSupportedFeatureFlags_overrideForFlagNotInBaseFlags_addsFlagAfterBaseFlags() {
    setBaseFlags(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED)
    val edgeToEdgeOverride = createOverride(EDGE_TO_EDGE, isEnabled = true)
    setFlagOverrides(edgeToEdgeOverride)

    val flags = configRetriever.loadSupportedFeatureFlags()

    assertThat(flags.featureFlagDefinitionList)
      .containsExactly(DOWNLOADS_SUPPORT_DISABLED, SPOTLIGHT_UI_DISABLED, edgeToEdgeOverride)
      .inOrder()
  }

  @Test
  fun testLoadSupportedPlatformParameters_returnsPlatformParametersFromAssets() {
    val platformParameters = SupportedPlatformParameters.newBuilder().apply {
      addPlatformParameterDefinition(
        PlatformParameterDefinition.newBuilder().apply {
          id = PlatformParameterId.SYNC_UP_WORKER_TIME_PERIOD_IN_HOURS
          defaultValue = PlatformParameterValue.newBuilder().setInteger(12).build()
        }.build()
      )
    }.build()
    fakeAssetRepository.setProtoAssetOverride("platform_parameters", platformParameters)

    val loadedParameters = configRetriever.loadSupportedPlatformParameters()

    assertThat(loadedParameters).isEqualTo(platformParameters)
  }

  private fun setBaseFlags(vararg definitions: FeatureFlagDefinition) {
    fakeAssetRepository.setProtoAssetOverride("feature_flags", createFlags(*definitions))
  }

  private fun setFlagOverrides(vararg definitions: FeatureFlagDefinition) {
    fakeAssetRepository.setProtoAssetOverride("feature_flags_overrides", createFlags(*definitions))
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  // TODO(#89): Move this to a common test application component.
  @Module
  class TestModule {
    @Provides
    @Singleton
    fun provideContext(application: Application): Context = application

    @Provides
    fun provideAssetRepository(fakeImpl: FakeAssetRepository): AssetRepository = fakeImpl
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      FakeOppiaClockModule::class,
      LocaleTestModule::class,
      LoggerModule::class,
      RobolectricModule::class,
      TestDispatcherModule::class,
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

    fun inject(test: PlatformParameterConfigRetrieverProdImplTest)
  }

  class TestApplication : Application() {
    private val component: TestApplicationComponent by lazy {
      DaggerPlatformParameterConfigRetrieverProdImplTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build()
    }

    fun inject(test: PlatformParameterConfigRetrieverProdImplTest) {
      component.inject(test)
    }
  }
}
