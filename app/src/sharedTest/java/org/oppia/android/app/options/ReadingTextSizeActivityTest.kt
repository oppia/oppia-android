package org.oppia.android.app.options

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.app.activity.ActivityComponent
import org.oppia.android.app.activity.ActivityComponentFactory
import org.oppia.android.app.activity.route.ActivityRouterModule
import org.oppia.android.app.application.ApplicationComponent
import org.oppia.android.app.application.ApplicationInjector
import org.oppia.android.app.application.ApplicationInjectorProvider
import org.oppia.android.app.application.ApplicationModule
import org.oppia.android.app.application.ApplicationStartupListenerModule
import org.oppia.android.app.application.testing.TestingBuildFlavorModule
import org.oppia.android.app.devoptions.DeveloperOptionsModule
import org.oppia.android.app.devoptions.DeveloperOptionsStarterModule
import org.oppia.android.app.model.ReadingTextSize
import org.oppia.android.app.model.ReadingTextSize.EXTRA_LARGE_TEXT_SIZE
import org.oppia.android.app.model.ReadingTextSize.LARGE_TEXT_SIZE
import org.oppia.android.app.model.ReadingTextSize.MEDIUM_TEXT_SIZE
import org.oppia.android.app.model.ReadingTextSize.SMALL_TEXT_SIZE
import org.oppia.android.app.model.ReadingTextSize.TEXT_SIZE_UNSPECIFIED
import org.oppia.android.app.model.ReadingTextSizeActivityResultBundle
import org.oppia.android.app.model.ScreenName
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.data.backends.gae.NetworkConfigProdModule
import org.oppia.android.data.backends.gae.RetrofitModule
import org.oppia.android.data.backends.gae.RetrofitServiceModule
import org.oppia.android.domain.classify.InteractionsModule
import org.oppia.android.domain.classify.rules.algebraicexpressioninput.AlgebraicExpressionInputModule
import org.oppia.android.domain.classify.rules.continueinteraction.ContinueModule
import org.oppia.android.domain.classify.rules.dragAndDropSortInput.DragDropSortInputModule
import org.oppia.android.domain.classify.rules.fractioninput.FractionInputModule
import org.oppia.android.domain.classify.rules.imageClickInput.ImageClickInputModule
import org.oppia.android.domain.classify.rules.itemselectioninput.ItemSelectionInputModule
import org.oppia.android.domain.classify.rules.mathequationinput.MathEquationInputModule
import org.oppia.android.domain.classify.rules.multiplechoiceinput.MultipleChoiceInputModule
import org.oppia.android.domain.classify.rules.numberwithunits.NumberWithUnitsRuleModule
import org.oppia.android.domain.classify.rules.numericexpressioninput.NumericExpressionInputModule
import org.oppia.android.domain.classify.rules.numericinput.NumericInputRuleModule
import org.oppia.android.domain.classify.rules.ratioinput.RatioInputModule
import org.oppia.android.domain.classify.rules.textinput.TextInputRuleModule
import org.oppia.android.domain.exploration.ExplorationProgressModule
import org.oppia.android.domain.exploration.ExplorationStorageModule
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionConfigModule
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionProdModule
import org.oppia.android.domain.onboarding.ExpirationMetaDataRetrieverModule
import org.oppia.android.domain.oppialogger.LogStorageModule
import org.oppia.android.domain.oppialogger.LoggingIdentifierModule
import org.oppia.android.domain.oppialogger.analytics.ApplicationLifecycleModule
import org.oppia.android.domain.oppialogger.analytics.CpuPerformanceSnapshotterModule
import org.oppia.android.domain.oppialogger.logscheduler.MetricLogSchedulerModule
import org.oppia.android.domain.oppialogger.loguploader.LogReportWorkerModule
import org.oppia.android.domain.platformparameter.PlatformParameterSingletonModule
import org.oppia.android.domain.question.QuestionModule
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.OppiaTestRule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.extensions.getProtoExtra
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.CurrentAppScreenNameIntentDecorator.extractCurrentAppScreenName
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.html.HtmlParserEntityTypeModule
import org.oppia.android.util.parser.image.GlideImageLoaderModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [ReadingTextSizeActivity]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(
  application = ReadingTextSizeActivityTest.TestApplication::class,
  qualifiers = "port-xxhdpi"
)
class ReadingTextSizeActivityTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @get:Rule val oppiaTestRule = OppiaTestRule()

  @Inject lateinit var context: Context
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
  }

  @Test
  fun testActivity_createIntent_verifyScreenNameInIntent() {
    val intent =
      ReadingTextSizeActivity.createReadingTextSizeActivityIntent(context, MEDIUM_TEXT_SIZE)

    val screenName = intent.extractCurrentAppScreenName()
    assertThat(screenName).isEqualTo(ScreenName.READING_TEXT_SIZE_ACTIVITY)
  }

  @Test
  fun testReadingTextSizeActivity_hasCorrectActivityLabel() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val title = activity.title

        // Verify that the activity label is correct as a proxy to verify TalkBack will announce the
        // correct string when it's read out.
        assertThat(title).isEqualTo(context.getString(R.string.reading_text_size_activity_title))
      }
    }
  }

  @Test
  fun testReadingTextSizeActivity_initialTextSize_backNavigation_returnsCorrectResult() {
    runWithLaunchedActivity {
      // Trigger back press.
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(MEDIUM_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_newTextSizeSelected_backNavigation_returnsUpdatedResult() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      // Change selection before pressing back.
      selectTextSize(LARGE_TEXT_SIZE)

      // Trigger back press — result should report the updated selection.
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testActivity_selectSize_finishWithoutDispatcher_returnsSelection() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      selectTextSize(EXTRA_LARGE_TEXT_SIZE)

      // Exercise the result contract when the system finishes without calling the dispatcher.
      onActivity { it.finish() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(EXTRA_LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testActivity_selectTwice_recreateAndFinishWithoutDispatcher_returnsLatestSize() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      selectTextSize(LARGE_TEXT_SIZE)
      selectTextSize(EXTRA_LARGE_TEXT_SIZE)
      recreate()
      testCoroutineDispatchers.runCurrent()

      onActivity { it.finish() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(EXTRA_LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testActivity_revertSelection_finishWithoutDispatcher_returnsOriginalSize() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      selectTextSize(EXTRA_LARGE_TEXT_SIZE)
      selectTextSize(SMALL_TEXT_SIZE)

      onActivity { it.finish() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(SMALL_TEXT_SIZE)
    }
  }

  @Test
  fun testActivity_revertSelection_recreateAndFinishWithoutDispatcher_returnsOriginalSize() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      selectTextSize(EXTRA_LARGE_TEXT_SIZE)
      selectTextSize(SMALL_TEXT_SIZE)
      recreate()
      testCoroutineDispatchers.runCurrent()

      onActivity { it.finish() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(SMALL_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_smallTextSize_backNavigation_returnsSmallResult() {
    runWithLaunchedActivity(initialSize = SMALL_TEXT_SIZE) {
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(SMALL_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_largeTextSize_backNavigation_returnsLargeResult() {
    runWithLaunchedActivity(initialSize = LARGE_TEXT_SIZE) {
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_extraLargeTextSize_backNavigation_returnsExtraLargeResult() {
    runWithLaunchedActivity(initialSize = EXTRA_LARGE_TEXT_SIZE) {
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(EXTRA_LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_mediumSize_changesToSmall_backNavigation_returnsSmallResult() {
    runWithLaunchedActivity(initialSize = MEDIUM_TEXT_SIZE) {
      selectTextSize(SMALL_TEXT_SIZE)

      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(SMALL_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_extraLargeSize_toMedium_backNavigation_returnsMediumResult() {
    runWithLaunchedActivity(initialSize = EXTRA_LARGE_TEXT_SIZE) {
      selectTextSize(MEDIUM_TEXT_SIZE)

      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(MEDIUM_TEXT_SIZE)
    }
  }

  @Test
  @Config(qualifiers = "ar-port-xxhdpi")
  fun testReadingTextSizeActivity_arabicLocale_largeTextSize_backNavigation_returnsLargeResult() {
    runWithLaunchedActivity(initialSize = LARGE_TEXT_SIZE) {
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(LARGE_TEXT_SIZE)
    }
  }

  @Test
  @Config(qualifiers = "ar-port-xxhdpi")
  fun testReadingTextSizeActivity_arabicLocale_newTextSizeSelected_backNavigation_returnsResult() {
    runWithLaunchedActivity(initialSize = MEDIUM_TEXT_SIZE) {
      selectTextSize(EXTRA_LARGE_TEXT_SIZE)

      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(EXTRA_LARGE_TEXT_SIZE)
    }
  }

  @Test
  fun testReadingTextSizeActivity_unspecifiedTextSize_backNavigation_returnsUnspecifiedResult() {
    runWithLaunchedActivity(initialSize = TEXT_SIZE_UNSPECIFIED) {
      onActivity { it.onBackPressedDispatcher.onBackPressed() }
      testCoroutineDispatchers.runCurrent()

      val result = this.result
      assertThat(result.resultCode).isEqualTo(Activity.RESULT_OK)
      val resultBundle = result.resultData.getProtoExtra(
        MESSAGE_READING_TEXT_SIZE_RESULTS_KEY,
        ReadingTextSizeActivityResultBundle.getDefaultInstance()
      )
      // Verify that TEXT_SIZE_UNSPECIFIED is passed back unchanged.
      assertThat(resultBundle.selectedReadingTextSize).isEqualTo(TEXT_SIZE_UNSPECIFIED)
    }
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun runWithLaunchedActivity(
    initialSize: ReadingTextSize = MEDIUM_TEXT_SIZE,
    testBlock: ActivityScenario<ReadingTextSizeActivity>.() -> Unit
  ) {
    val intent =
      ReadingTextSizeActivity.createReadingTextSizeActivityIntent(context, initialSize)
    ActivityScenario.launch<ReadingTextSizeActivity>(intent).use { scenario ->
      testCoroutineDispatchers.runCurrent()
      scenario.testBlock()
    }
  }

  private fun ActivityScenario<ReadingTextSizeActivity>.selectTextSize(
    textSize: ReadingTextSize
  ) {
    onActivity { activity ->
      val fragment = activity.supportFragmentManager
        .findFragmentById(R.id.reading_text_size_container) as ReadingTextSizeFragment
      fragment.readingTextSizeFragmentPresenter.onTextSizeSelected(textSize)
    }
  }

  // TODO(#59): Figure out a way to reuse modules instead of needing to re-declare them.
  @Singleton
  @Component(
    modules = [
      AccessibilityTestModule::class,
      ActivityRecreatorTestModule::class,
      ActivityRouterModule::class,
      AlgebraicExpressionInputModule::class,
      ApplicationLifecycleModule::class,
      ApplicationModule::class,
      ApplicationStartupListenerModule::class,
      AssetModule::class,
      ContinueModule::class,
      CpuPerformanceSnapshotterModule::class,
      DeveloperOptionsModule::class,
      DeveloperOptionsStarterModule::class,
      DragDropSortInputModule::class,
      ExpirationMetaDataRetrieverModule::class,
      ExplorationProgressModule::class,
      ExplorationStorageModule::class,
      FakeOppiaClockModule::class,
      FractionInputModule::class,
      GcsResourceModule::class,
      GlideImageLoaderModule::class,
      HintsAndSolutionConfigModule::class,
      HintsAndSolutionProdModule::class,
      HtmlParserEntityTypeModule::class,
      ImageClickInputModule::class,
      ImageParsingModule::class,
      InteractionsModule::class,
      ItemSelectionInputModule::class,
      LocaleProdModule::class,
      LogReportWorkerModule::class,
      LogStorageModule::class,
      LoggerModule::class,
      LoggingIdentifierModule::class,
      MathEquationInputModule::class,
      MetricLogSchedulerModule::class,
      MultipleChoiceInputModule::class,
      NetworkConfigProdModule::class,
      NetworkConnectionDebugUtilModule::class,
      NetworkConnectionUtilDebugModule::class,
      NumberWithUnitsRuleModule::class,
      NumericExpressionInputModule::class,
      NumericInputRuleModule::class,
      PlatformParameterSingletonModule::class,
      QuestionModule::class,
      RatioInputModule::class,
      RetrofitModule::class,
      RetrofitServiceModule::class,
      RobolectricModule::class,
      SplitScreenInteractionModule::class,
      SyncStatusModule::class,
      TestAuthenticationModule::class,
      TestDispatcherModule::class,
      TestLogReportingModule::class,
      TestPlatformParameterModule::class,
      TestingBuildFlavorModule::class,
      TextInputRuleModule::class,
      ViewBindingShimModule::class,
      WorkManagerConfigurationModule::class
    ]
  )
  interface TestApplicationComponent : ApplicationComponent {
    @Component.Builder
    interface Builder : ApplicationComponent.Builder {
      override fun build(): TestApplicationComponent
    }

    fun inject(readingTextSizeActivityTest: ReadingTextSizeActivityTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerReadingTextSizeActivityTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(readingTextSizeActivityTest: ReadingTextSizeActivityTest) {
      component.inject(readingTextSizeActivityTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
