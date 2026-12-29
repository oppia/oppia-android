package org.oppia.android.app.player.exploration

import android.app.Application
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import android.text.Spannable
import android.text.TextUtils
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToHolder
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToPosition
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isClickable
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
import org.hamcrest.BaseMatcher
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.containsString
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.Matchers.not
import org.hamcrest.TypeSafeMatcher
import org.junit.After
import org.junit.Before
import org.junit.Ignore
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
import org.oppia.android.app.help.HelpActivity
import org.oppia.android.app.model.EventLog.Context.ActivityContextCase.LESSON_SAVED_ADVERTENTLY_CONTEXT
import org.oppia.android.app.model.ExplorationActivityParams
import org.oppia.android.app.model.HelpActivityParams
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.OppiaLanguage
import org.oppia.android.app.model.OptionsActivityParams
import org.oppia.android.app.model.ProfileId
import org.oppia.android.app.model.ScreenName
import org.oppia.android.app.model.Spotlight
import org.oppia.android.app.model.WrittenTranslationLanguageSelection
import org.oppia.android.app.options.OptionsActivity
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTINUE_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FLASHBACK_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FRACTION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.NUMERIC_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.RATIO_EXPRESSION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SELECTION_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON
import org.oppia.android.app.recyclerview.RecyclerViewMatcher.Companion.atPositionOnView
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.app.utility.EspressoTestsMatchers.hasProtoExtra
import org.oppia.android.app.utility.EspressoTestsMatchers.withDrawable
import org.oppia.android.app.utility.OrientationChangeAction.Companion.orientationLandscape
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
import org.oppia.android.domain.classroom.TEST_CLASSROOM_ID_0
import org.oppia.android.domain.classroom.TEST_CLASSROOM_ID_1
import org.oppia.android.domain.exploration.ExplorationDataController
import org.oppia.android.domain.exploration.ExplorationProgressModule
import org.oppia.android.domain.exploration.testing.ExplorationStorageTestModule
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
import org.oppia.android.domain.spotlight.SpotlightStateController
import org.oppia.android.domain.topic.FRACTIONS_EXPLORATION_ID_0
import org.oppia.android.domain.topic.FRACTIONS_EXPLORATION_ID_1
import org.oppia.android.domain.topic.FRACTIONS_STORY_ID_0
import org.oppia.android.domain.topic.FRACTIONS_TOPIC_ID
import org.oppia.android.domain.topic.RATIOS_EXPLORATION_ID_0
import org.oppia.android.domain.topic.RATIOS_STORY_ID_0
import org.oppia.android.domain.topic.RATIOS_TOPIC_ID
import org.oppia.android.domain.topic.TEST_EXPLORATION_ID_2
import org.oppia.android.domain.topic.TEST_STORY_ID_0
import org.oppia.android.domain.topic.TEST_TOPIC_ID_0
import org.oppia.android.domain.translation.TranslationController
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.FakeAnalyticsEventLogger
import org.oppia.android.testing.OppiaTestRule
import org.oppia.android.testing.RunOn
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.TestPlatform
import org.oppia.android.testing.data.DataProviderTestMonitor
import org.oppia.android.testing.espresso.EditTextInputAction.appendText
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.lightweightcheckpointing.ExplorationCheckpointTestHelper
import org.oppia.android.testing.lightweightcheckpointing.FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
import org.oppia.android.testing.lightweightcheckpointing.RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.profile.ProfileTestHelper
import org.oppia.android.testing.robolectric.IsOnRobolectric
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClock
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.accessibility.FakeAccessibilityService
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.CurrentAppScreenNameIntentDecorator.extractCurrentAppScreenName
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtil
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtil.ProdConnectionStatus
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.html.HtmlParserEntityTypeModule
import org.oppia.android.util.parser.image.GlideImageLoaderModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.oppia.android.util.profile.toProfileIdPreservingZero
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [ExplorationActivity]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(
  application = ExplorationActivityTest.TestApplication::class,
  qualifiers = "port-xxhdpi"
)
class ExplorationActivityTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @get:Rule val oppiaTestRule = OppiaTestRule()

  @Inject lateinit var explorationCheckpointTestHelper: ExplorationCheckpointTestHelper
  @Inject lateinit var profileTestHelper: ProfileTestHelper
  @Inject lateinit var spotlightStateController: SpotlightStateController
  @Inject lateinit var explorationDataController: ExplorationDataController
  @Inject lateinit var networkConnectionUtil: NetworkConnectionDebugUtil
  @Inject lateinit var context: Context
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject lateinit var fakeOppiaClock: FakeOppiaClock
  @Inject lateinit var translationController: TranslationController
  @Inject lateinit var monitorFactory: DataProviderTestMonitor.Factory
  @Inject lateinit var fakeAccessibilityService: FakeAccessibilityService
  @Inject lateinit var fakeAnalyticsEventLogger: FakeAnalyticsEventLogger

  private val internalProfileId: Int = 0

  @Before
  fun setUp() {
    Intents.init()
    TestPlatformParameterModule.forceEnableFlashbackSupport(true)
    TestPlatformParameterModule.forceEnableSpotlightUi(true)
    setUpTestApplicationComponent()
    testCoroutineDispatchers.registerIdlingResource()
    profileTestHelper.initializeProfiles()
    fakeOppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_UPTIME_MILLIS)
    setUpShadowMediaPlayerProvider()
  }

  @After
  fun tearDown() {
    TestPlatformParameterModule.reset()
    testCoroutineDispatchers.unregisterIdlingResource()
    Intents.release()
  }

  // TODO(#388): Fill in remaining tests for this activity.

  @Test
  fun testActivity_createIntent_verifyScreenNameInIntent() {
    val screenName =
      ExplorationActivity.createExplorationActivityIntent(
        ApplicationProvider.getApplicationContext(),
        LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
        TEST_CLASSROOM_ID_0,
        TEST_TOPIC_ID_0,
        TEST_STORY_ID_0,
        TEST_EXPLORATION_ID_2,
        parentScreen = ExplorationActivityParams.ParentScreen.TOPIC_SCREEN_LESSONS_TAB,
        isCheckpointingEnabled = false
      ).extractCurrentAppScreenName()

    assertThat(screenName).isEqualTo(ScreenName.EXPLORATION_ACTIVITY)
  }

  @Test
  fun testExplorationActivity_hasCorrectActivityLabel() {
    markAllSpotlightsSeen()
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onActivity { activity ->
        val title = activity.title

        // Verify that the activity label is correct as a proxy to verify TalkBack will announce the
        // correct string when it's read out.
        assertThat(title).isEqualTo(context.getString(R.string.exploration_activity_title))
      }
    }
  }

  @Test
  fun testExploration_toolbarTitle_isDisplayedSuccessfully() {
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.exploration_toolbar_title))
        .check(matches(withText("Prototype Exploration")))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExploration_toolbarTitle_readerOff_marqueeInRtl_isDisplayedCorrectly() {
    markAllSpotlightsSeen()
    fakeAccessibilityService.setScreenReaderEnabled(false)
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onActivity { activity ->
        val toolbarTitle: TextView = activity.findViewById(R.id.exploration_toolbar_title)
        ViewCompat.setLayoutDirection(toolbarTitle, ViewCompat.LAYOUT_DIRECTION_RTL)

        onView(withId(R.id.exploration_toolbar_title)).perform(click())
        assertThat(toolbarTitle.ellipsize).isEqualTo(TextUtils.TruncateAt.MARQUEE)
        assertThat(toolbarTitle.isSelected).isEqualTo(true)
        assertThat(toolbarTitle.textAlignment).isEqualTo(View.TEXT_ALIGNMENT_VIEW_START)
      }
    }
  }

  @Test
  fun testExploration_toolbarTitle_readerOn_marqueeInRtl_isDisplayedCorrectly() {
    markAllSpotlightsSeen()
    fakeAccessibilityService.setScreenReaderEnabled(true)
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onActivity { activity ->
        val toolbarTitle: TextView = activity.findViewById(R.id.exploration_toolbar_title)
        ViewCompat.setLayoutDirection(toolbarTitle, ViewCompat.LAYOUT_DIRECTION_RTL)

        onView(withId(R.id.exploration_toolbar_title)).perform(click())
        assertThat(toolbarTitle.ellipsize).isEqualTo(TextUtils.TruncateAt.MARQUEE)
        assertThat(toolbarTitle.isSelected).isEqualTo(false)
        assertThat(toolbarTitle.textAlignment).isEqualTo(View.TEXT_ALIGNMENT_VIEW_START)
      }
    }
  }

  @Test
  fun testExploration_toolbarTitle_readerOff_marqueeInLtr_isDisplayedCorrectly() {
    markAllSpotlightsSeen()
    fakeAccessibilityService.setScreenReaderEnabled(false)
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onActivity { activity ->
        val toolbarTitle: TextView = activity.findViewById(R.id.exploration_toolbar_title)
        ViewCompat.setLayoutDirection(toolbarTitle, ViewCompat.LAYOUT_DIRECTION_LTR)

        onView(withId(R.id.exploration_toolbar_title)).perform(click())
        assertThat(toolbarTitle.isSelected).isEqualTo(true)
        assertThat(toolbarTitle.ellipsize).isEqualTo(TextUtils.TruncateAt.MARQUEE)
        assertThat(toolbarTitle.textAlignment).isEqualTo(View.TEXT_ALIGNMENT_VIEW_START)
      }
    }
  }

  @Test
  fun testExploration_toolbarTitle_readerOn_marqueeInLtr_isDisplayedCorrectly() {
    markAllSpotlightsSeen()
    fakeAccessibilityService.setScreenReaderEnabled(true)
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onActivity { activity ->
        val toolbarTitle: TextView = activity.findViewById(R.id.exploration_toolbar_title)
        ViewCompat.setLayoutDirection(toolbarTitle, ViewCompat.LAYOUT_DIRECTION_LTR)

        onView(withId(R.id.exploration_toolbar_title)).perform(click())
        assertThat(toolbarTitle.ellipsize).isEqualTo(TextUtils.TruncateAt.MARQUEE)
        assertThat(toolbarTitle.isSelected).isEqualTo(false)
        assertThat(toolbarTitle.textAlignment).isEqualTo(View.TEXT_ALIGNMENT_VIEW_START)
      }
    }
  }

  @Test
  fun testExploration_configurationChange_toolbarTitle_isDisplayedSuccessfully() {
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(isRoot()).perform(orientationLandscape())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.exploration_toolbar_title))
        .check(matches(withText("Prototype Exploration")))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExploration_toolbarAudioIcon_defaultContentDescription_isCorrect() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player))
        .check(matches(withContentDescription(context.getString(R.string.audio_player_off))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testVoiceoverLangIconSpotlight_setToShowOnIconClick_notSeen_checkSpotlightIsShown() {
    setUpAudioForFractionLesson()
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    markSpotlightSeen(Spotlight.FeatureCase.VOICEOVER_PLAY_ICON)
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withText(R.string.voiceover_language_icon_spotlight_hint))
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testVoiceoverLangIconSpotlight_setToShowOnIconClick_alreadySeen_checkSpotlightIsNotShown() {
    setUpAudioForFractionLesson()
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    markSpotlightSeen(Spotlight.FeatureCase.VOICEOVER_PLAY_ICON)
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.close_spotlight_button)).perform(click())
    }

    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withText(R.string.voiceover_language_icon_spotlight_hint)).check(doesNotExist())
    }
  }

  @Test
  fun testBackButtonSpotlight_setToShowOnFirstLogin_notSeen_checkSpotlightIsShown() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withText(R.string.exploration_exit_button_spotlight_hint))
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testBackButtonSpotlight_setToShowOnFirstLogin_alreadySeen_checkSpotlightIsNotShown() {
    markSpotlightSeen(Spotlight.FeatureCase.VOICEOVER_PLAY_ICON)
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.close_spotlight_button)).perform(click())
    }

    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withText(R.string.exploration_exit_button_spotlight_hint)).check(doesNotExist())
    }
  }

  @Test
  fun testVoiceoverIconSpotlight_setToShowAfter3rdLogin_notSeen_checkSpotlightShown() {
    logIntoAdminThrice()
    setUpAudioForFractionLesson()
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withText("Would you like Oppia to read for you? Tap on this button to try it!"))
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testVoiceoverIconSpotlight_setToShowAfter3rdLogin_alreadySeen_checkSpotlightNotShown() {
    logIntoAdminThrice()
    setUpAudioForFractionLesson()
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.close_spotlight_button)).perform(click())
    }

    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withText("Would you like Oppia to read for you? Tap on this button to try it!"))
        .check(doesNotExist())
    }
  }

  @Test
  fun testVoiceoverIconSpotlight_setToShowAfter3rdLogin_1stLogin_checkNotShown() {
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withText("Would you like Oppia to read for you? Tap on this button to try it!"))
        .check(doesNotExist())
    }
  }

  @Test
  fun testExploration_clickAudioIcon_contentDescription_changesCorrectly() {
    markAllSpotlightsSeen()
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withId(R.id.action_audio_player))
        .check(matches(withContentDescription(context.getString(R.string.audio_player_on))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExploration_clickAudioIconTwice_contentDescription_changesToDefault() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withId(R.id.action_audio_player))
        .check(matches(withContentDescription(context.getString(R.string.audio_player_off))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWithNoVoiceover_openPrototypeExploration_checkAudioButtonIsHidden() {
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.action_audio_player)).check(matches(not(isDisplayed())))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWithNoVoiceover_prototypeExploration_configChange_checkAudioButtonIsHidden() {
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(isRoot()).perform(orientationLandscape())
      onView(withId(R.id.action_audio_player)).check(matches(not(isDisplayed())))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWithNoConnection_openRatioExploration_clickAudioIcon_checkOpensNoConnectionDialog() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.NONE)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withText(context.getString(R.string.audio_dialog_offline_message)))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWithCellular_openRatioExploration_clickAudioIcon_checkOpensCellularAudioDialog() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioCellular_ratioExp_audioIcon_configChange_opensCellularAudioDialog() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(isRoot()).perform(orientationLandscape())
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioCellular_ratioExp_audioIcon_clickNegative_audioFragmentIsHidden() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(
        allOf(
          withText(context.getString(R.string.cellular_data_alert_dialog_title)),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      )
      onView(
        allOf(
          withText(context.getString(R.string.audio_language_select_dialog_cancel_button)),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      ).inRoot(isDialog()).perform(click())
      onView(withId(R.id.play_pause_audio_icon)).check(matches(not(isDisplayed())))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioCellular_ratioExp_audioIcon_clickPositive_checkAudioFragmentIsVisible() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(
        allOf(
          withText(context.getString(R.string.cellular_data_alert_dialog_title)),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      )

      onView(
        allOf(
          withText(context.getString(R.string.cellular_data_alert_dialog_okay_button)),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      ).inRoot(isDialog()).perform(click())

      onView(
        allOf(
          withId(R.id.play_pause_audio_icon),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioCellular_ratioExp_check_negative_audioIcon_audioFragHiddenDialogNotDisplay() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withId(R.id.cellular_data_dialog_checkbox))
        .inRoot(isDialog())
        .perform(click())
      onView(withText(context.getString(R.string.audio_language_select_dialog_cancel_button)))
        .inRoot(isDialog())
        .perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.play_pause_audio_icon)).check(matches(not(isDisplayed())))
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .check(doesNotExist())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioCellular_ratioExp_checkPositive_audioIconTwice_audioFragVisDialogNotDisplay() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.CELLULAR)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withId(R.id.cellular_data_dialog_checkbox))
        .inRoot(isDialog())
        .perform(click())
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_okay_button)))
        .inRoot(isDialog())
        .perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(withId(R.id.action_audio_player)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.audio_bar_container)).check(matches(isDisplayed()))
      onView(withText(context.getString(R.string.cellular_data_alert_dialog_title)))
        .check(doesNotExist())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWifi_ratioExp_audioIcon_audioFragHasDefaultLangAndAutoPlays() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.audio_bar_container)).check(matches(isDisplayed()))
      onView(withId(R.id.audio_fragment_voiceover_progressbar)).check(matches(isDisplayed()))

      onView(withId(R.id.play_pause_audio_icon)).check(
        matches(
          withDrawable(R.drawable.ic_pause_circle_filled_white_24dp)
        )
      )

      onView(withText("What is a Ratio?")).check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testAudioWifi_fractionsExp_changeLang_next_langIsHinglish() {
    markAllSpotlightsSeen()
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.state_recycler_view)).perform(
        scrollToPosition<RecyclerView.ViewHolder>(
          1
        )
      )
      onView(withId(R.id.continue_interaction_button)).perform(click())
      onView(withId(R.id.action_audio_player)).perform(click())
      onView(
        allOf(
          withId(R.id.audio_language_icon),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      ).perform(click())
      onView(withText("Hinglish"))
        .inRoot(isDialog())
        .perform(click())

      onView(withText(context.getString(R.string.audio_language_select_dialog_okay_button)))
        .inRoot(isDialog())
        .perform(click())

      onView(withId(R.id.state_recycler_view)).perform(
        scrollToPosition<RecyclerView.ViewHolder>(
          1
        )
      )
      onView(withId(R.id.continue_interaction_button)).perform(click())
      onView(
        allOf(
          withId(R.id.audio_language_icon),
          withEffectiveVisibility(Visibility.VISIBLE)
        )
      ).perform(click())
      onView(withText("Hinglish"))
        .inRoot(isDialog())
        .check(matches(isChecked()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testAudioWifi_ratioExp_continueInteraction_audioButton_submitAns_feedbackAudioPlays() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()

      clickContinueButton()
      clickContinueButton()
      clickContinueButton()
      clickContinueButton()
      clickContinueButton()

      onView(withId(R.id.action_audio_player)).perform(click())
      testCoroutineDispatchers.runCurrent()

      scrollToViewType(StateItemViewModel.ViewType.TEXT_INPUT_INTERACTION)
      onView(withId(R.id.text_input_interaction_view)).perform(
        appendText("123"),
        closeSoftKeyboard()
      )
      onView(withId(R.id.submit_answer_button)).perform(click())
      Thread.sleep(1000)

      onView(withId(R.id.play_pause_audio_icon))
        .check(matches(withContentDescription(context.getString(R.string.audio_pause_description))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_loadExplorationFragment_hasDummyString() {
    markAllSpotlightsSeen()
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.exploration_fragment_placeholder)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testExplorationActivity_onBackPressed_showsUnsavedExplorationDialog() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      pressBack()
      onView(withText(R.string.stop_exploration_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withText(R.string.unsaved_exploration_dialog_description)).inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_onToolbarClosePressed_showsUnsavedExplorationDialog() {
    markAllSpotlightsSeen()
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      onView(withText(R.string.stop_exploration_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withText(R.string.unsaved_exploration_dialog_description)).inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_loadingAudio_progressbarIsDisplayed() {
    markAllSpotlightsSeen()
    setUpAudio()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      RATIOS_TOPIC_ID,
      RATIOS_STORY_ID_0,
      RATIOS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      networkConnectionUtil.setCurrentConnectionStatus(ProdConnectionStatus.LOCAL)
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.action_audio_player)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.audio_bar_container)).check(matches(isDisplayed()))
      onView(withId(R.id.audio_fragment_voiceover_progressbar)).check(matches(isDisplayed()))

      onView(withId(R.id.play_pause_audio_icon)).check(
        matches(
          withDrawable(R.drawable.ic_pause_circle_filled_white_24dp)
        )
      )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#89): Check this test case too. It works in pair with below test cases.
  @Test
  fun testExpActivity_showUnsavedExpDialog_cancel_dismissesDialog() {
    markAllSpotlightsSeen()
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      pressBack()
      onView(withText(R.string.unsaved_exploration_dialog_cancel_button)).inRoot(isDialog())
        .perform(click())
      onActivity { assertThat(it.isFinishing).isFalse() }
      explorationDataController.stopPlayingExploration(isCompletion = false)
    }
  }

  // TODO(#89): The ExplorationActivity takes time to finish. This test case is failing currently.
  @Test
  @Ignore("The ExplorationActivity takes time to finish, needs to fixed in #89.")
  fun testExpActivity_showUnsavedExpDialog_leave_closesExpActivity() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      pressBack()
      onView(withText(R.string.stop_exploration_dialog_leave_button)).inRoot(isDialog())
        .perform(click())
      onActivity { assertThat(it.isFinishing).isTrue() }
    }
  }

  @Test
  fun testExpActivity_showUnsavedExpDialog_cancel_checkOldestProgressIsSaved() {
    markAllSpotlightsSeen()
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      pressBack()
      onView(withText(R.string.stop_exploration_dialog_cancel_button)).inRoot(isDialog())
        .perform(click())

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        RATIOS_EXPLORATION_ID_0
      )
    }
  }

  // TODO(#89): Check this test case too. It works in pair with test cases ignored above.
  @Test
  fun testExpActivity_showUnsavedExpDialog_leave_checkOldestProgressIsSaved() {
    markAllSpotlightsSeen()
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      pressBack()
      onView(withText(R.string.stop_exploration_dialog_leave_button)).inRoot(isDialog())
        .perform(click())

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        RATIOS_EXPLORATION_ID_0
      )
    }
  }

  // TODO(#89): The ExplorationActivity takes time to finish. This test case is failing currently.
  @Test
  @Ignore("The ExplorationActivity takes time to finish, needs to fixed in #89.")
  fun testExpActivity_progressSaved_onBackPressed_closesExpActivity() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()
      onActivity { assertThat(it.isFinishing).isTrue() }
    }
  }

  // TODO(#89): The ExplorationActivity takes time to finish. This test case is failing currently.
  @Test
  @Ignore("The ExplorationActivity takes time to finish, needs to fixed in #89.")
  fun testExpActivity_progressSaved_onToolbarClosePressed_closesExpActivity() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      onView(withText(R.string.progress_database_full_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))

      onActivity { assertThat(it.isFinishing).isTrue() }
    }
  }

  // TODO(#89): Check this test case too. It works in pair with test cases ignored above.
  @Test
  fun testExpActivity_progressSaved_onBackPress_checkNoProgressDeleted() {
    markAllSpotlightsSeen()
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        RATIOS_EXPLORATION_ID_0
      )
      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_0
      )
    }
  }

  @Test
  fun testExplorationActivity_databaseFull_onBackPressed_showsProgressDatabaseFullDialog() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()
      onView(withText(R.string.progress_database_full_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_databaseFull_onToolbarClosePressed_showsProgressDatabaseFullDialog() {
    markAllSpotlightsSeen()
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      onView(withText(R.string.progress_database_full_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#89): Check this test case too. It works in pair with below test cases.
  @Test
  fun testExplorationActivity_showProgressDatabaseFullDialog_backToLesson_checkDialogDismisses() {
    markAllSpotlightsSeen()
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      onView(withText(R.string.progress_database_full_dialog_title)).inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withText(R.string.progress_database_full_dialog_back_to_lesson_button))
        .inRoot(isDialog()).perform(click())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#89): The ExplorationActivity takes time to finish. This test case is failing currently.
  @Test
  @Ignore("The ExplorationActivity takes time to finish, needs to fixed in #89.")
  fun testExplorationActivity_showProgressDatabaseFullDialog_continue_closesExpActivity() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      onView(withText(R.string.progress_database_full_dialog_continue_button))
        .inRoot(isDialog()).perform(click())

      onActivity { assertThat(it.isFinishing).isTrue() }
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#89): The ExplorationActivity takes time to finish. This test case is failing currently.
  @Test
  @Ignore("The ExplorationActivity takes time to finish, needs to fixed in #89.")
  fun testExpActivity_showProgressDatabaseFullDialog_leaveWithoutSaving_closesExpActivity() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      onView(withText(R.string.progress_database_full_dialog_leave_without_saving_progress_button))
        .inRoot(isDialog()).perform(click())

      onActivity { assertThat(it.isFinishing).isTrue() }
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#89): Check this test case too. It works in pair with test cases ignored above.
  @Test
  fun testExpActivity_showProgressDatabaseFullDialog_leaveWithoutSaving_correctProgressIsDeleted() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      onView(withText(R.string.progress_database_full_dialog_leave_without_saving_progress_button))
        .inRoot(isDialog()).perform(click())

      testCoroutineDispatchers.runCurrent()

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        RATIOS_EXPLORATION_ID_0
      )
      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_1
      )
      explorationCheckpointTestHelper.verifyExplorationProgressIsDeleted(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_0
      )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExpActivity_showProgressDatabaseFullDialog_continue_correctProgressIsDeleted() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      onView(withText(R.string.progress_database_full_dialog_continue_button))
        .inRoot(isDialog()).perform(click())

      testCoroutineDispatchers.runCurrent()

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_0
      )
      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_1
      )
    }
    explorationCheckpointTestHelper.verifyExplorationProgressIsDeleted(
      LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      RATIOS_EXPLORATION_ID_0
    )
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExpActivity_showProgressDatabaseFullDialog_backToLesson_noProgressIsDeleted() {
    explorationCheckpointTestHelper.saveCheckpointForRatiosStory0Exploration0(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = RATIOS_STORY_0_EXPLORATION_0_CURRENT_VERSION
    )
    explorationCheckpointTestHelper.saveCheckpointForFractionsStory0Exploration1(
      profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      version = FRACTIONS_STORY_0_EXPLORATION_1_CURRENT_VERSION
    )
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()

      onView(withText(R.string.progress_database_full_dialog_back_to_lesson_button))
        .inRoot(isDialog()).perform(click())

      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_0
      )
      explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
        LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
        FRACTIONS_EXPLORATION_ID_1
      )
    }
    explorationCheckpointTestHelper.verifyExplorationProgressIsSaved(
      LegacyProfileId.newBuilder().setInternalId(internalProfileId).build(),
      RATIOS_EXPLORATION_ID_0
    )
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExpActivity_pressBack_whenProgressControllerBroken_stillEndsActivity() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      // Simulate cases when the data controller enters a bad state by pre-finishing the exploration
      // prior to trying to exit. While this seems impossible, it's been observed in real situations
      // without a known cause. If it does happen, the user needs to have an escape hatch to
      // actually leave. See #5233.
      explorationDataController.stopPlayingExploration(isCompletion = false)
      testCoroutineDispatchers.runCurrent()
      pressBack()
      testCoroutineDispatchers.runCurrent()

      onActivity { assertThat(it.isFinishing).isTrue() }
    }
  }

  @Test
  fun testExpActivity_startNewExploration_pressBack_logsLessonSavedAdvertentlyEvent() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      pressBack()
      testCoroutineDispatchers.runCurrent()

      val lessonSavedAdvertentlyEventCount = fakeAnalyticsEventLogger.countEvents {
        it.context.activityContextCase == LESSON_SAVED_ADVERTENTLY_CONTEXT
      }
      assertThat(lessonSavedAdvertentlyEventCount).isEqualTo(1)
    }
  }

  @Test
  fun testExpActivity_startNewExploration_pressToolbarBackIcon_logsLessonSavedAdvertentlyEvent() {
    setUpAudioForFractionLesson()
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = true
    ) {
      // Click on 'X' icon on toolbar.
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      testCoroutineDispatchers.runCurrent()

      explorationDataController.stopPlayingExploration(isCompletion = false)
      testCoroutineDispatchers.runCurrent()

      val lessonSavedAdvertentlyEventCount = fakeAnalyticsEventLogger.countEvents {
        it.context.activityContextCase == LESSON_SAVED_ADVERTENTLY_CONTEXT
      }
      assertThat(lessonSavedAdvertentlyEventCount).isEqualTo(1)
    }
  }

  @Test
  fun testExpActivity_replayExploration_pressBack_doesNotLogLessonSavedAdvertentlyEvent() {
    setUpAudioForFractionLesson()
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      explorationDataController.replayExploration(
        ProfileId.newBuilder().setInternalId(internalProfileId).build(),
        TEST_CLASSROOM_ID_1,
        FRACTIONS_TOPIC_ID,
        FRACTIONS_STORY_ID_0,
        FRACTIONS_EXPLORATION_ID_0
      )
      testCoroutineDispatchers.runCurrent()

      pressBack()
      testCoroutineDispatchers.runCurrent()

      val lessonSavedAdvertentlyEventCount = fakeAnalyticsEventLogger.countEvents {
        it.context.activityContextCase == LESSON_SAVED_ADVERTENTLY_CONTEXT
      }
      assertThat(lessonSavedAdvertentlyEventCount).isEqualTo(0)
    }
  }

  @Test
  fun testExpActivity_replayExp_pressToolbarBackIcon_doesNotLogLessonSavedAdvertentlyEvent() {
    setUpAudioForFractionLesson()
    markAllSpotlightsSeen()
    runWithLaunchedActivity(
      TEST_CLASSROOM_ID_1,
      FRACTIONS_TOPIC_ID,
      FRACTIONS_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_0,
      shouldSavePartialProgress = false
    ) {
      explorationDataController.replayExploration(
        ProfileId.newBuilder().setInternalId(internalProfileId).build(),
        TEST_CLASSROOM_ID_1,
        FRACTIONS_TOPIC_ID,
        FRACTIONS_STORY_ID_0,
        FRACTIONS_EXPLORATION_ID_0
      )
      testCoroutineDispatchers.runCurrent()

      // Click on 'X' icon on toolbar.
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      testCoroutineDispatchers.runCurrent()

      val lessonSavedAdvertentlyEventCount = fakeAnalyticsEventLogger.countEvents {
        it.context.activityContextCase == LESSON_SAVED_ADVERTENTLY_CONTEXT
      }
      assertThat(lessonSavedAdvertentlyEventCount).isEqualTo(0)
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_englishContentLang_contentIsInEnglish() {
    updateContentLanguage(
      LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
      OppiaLanguage.ENGLISH
    )
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      verifyContentContains("Test exploration with interactions")
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testExpActivity_profileWithArabicContentLang_contentIsInArabic() {
    updateContentLanguage(
      LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
      OppiaLanguage.ARABIC
    )
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      verifyContentContains("التفاعلات")
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_englishContentLang_showHint_explanationInEnglish() {
    markAllSpotlightsSeen()
    updateContentLanguage(
      LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
      OppiaLanguage.ENGLISH
    )
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      // The hint explanation should be in English.
      onView(withId(R.id.hints_and_solution_summary))
        .check(matches(withText(containsString("Remember that two halves"))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_showHint_hasCorrectContentDescription() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      onView(withId(R.id.hints_and_solution_summary))
        .check(
          matches(
            withContentDescription(
              "Remember that two halves, when added together, make one whole.\n" +
                "Click on this test_skill_id_1 concept card."
            )
          )
        )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_hintsDialog_revealHint_rotate_timerResumesAfterDismiss() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers to make the first hint available.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the first hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      // Rotate the activity while the dialog is open.
      onView(isRoot()).perform(orientationLandscape())
      testCoroutineDispatchers.runCurrent()

      // Advance time past the 30-second delay for the next help item while still in the dialog.
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(35))

      // Verify the solution is still unavailable inside the recreated dialog.
      onView(withId(R.id.solution_title)).check(doesNotExist())

      // Dismiss the recreated dialog.
      pressBack()
      testCoroutineDispatchers.runCurrent()

      // Verify that the next help item is NOT available yet outside the dialog.
      onView(withId(R.id.hint_bulb))
        .check(matches(withContentDescription(R.string.no_new_hint_available)))

      // Wait 30 seconds outside the dialog (the full remaining delay).
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))

      // Verify that the next help item is now available.
      onView(withId(R.id.hint_bulb))
        .check(matches(withContentDescription(R.string.new_hint_available)))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_showHint_checkExpandListIconWithScreenReader_isClickable() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Enable screen reader.
      fakeAccessibilityService.setScreenReaderEnabled(true)
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)
      // Check whether expand list icon is clickable or not.
      onView(withId(R.id.expand_hint_list_icon)).check(matches(isClickable()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_showHint_checkExpandListIconWithoutScreenReader_isNotClickable() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Disable screen reader.
      fakeAccessibilityService.setScreenReaderEnabled(false)
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)
      // Check whether expand list icon is clickable or not.
      onView(withId(R.id.expand_hint_list_icon)).check(matches(not(isClickable())))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_wrongAnswer_announcesFeedbackForAccessibility() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      fakeAccessibilityService.setScreenReaderEnabled(true)
      fakeAccessibilityService.resetLatestAnnouncement()

      submitFractionAnswer(answerText = "1/3")
      shadowOf(Looper.getMainLooper()).idleFor(1_000L, TimeUnit.MILLISECONDS)

      val announcement = fakeAccessibilityService.getLatestAnnouncement()?.toString()
      assertThat(announcement).isNotEmpty()
      assertThat(announcement).doesNotContain("<")
      assertThat(announcement).doesNotContain(">")
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_fractionInputErrorView_hasPoliteAccessibilityLiveRegion() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()

      onView(withId(R.id.fraction_input_error)).check { view, _ ->
        assertThat(view.accessibilityLiveRegion).isEqualTo(View.ACCESSIBILITY_LIVE_REGION_POLITE)
      }
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testExpActivity_profileWithArabicContentLang_showHint_explanationInArabic() {
    markAllSpotlightsSeen()
    updateContentLanguage(
      LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
      OppiaLanguage.ARABIC
    )
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      // The hint explanation should be in Arabic. This helps demonstrate that the activity is
      // correctly piping the profile ID along to the hint dialog fragment.
      onView(withId(R.id.hints_and_solution_summary))
        .check(matches(withText(containsString("واحدة كاملة"))))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_initialise_openBottomSheet_showsBottomSheet() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.action_bottom_sheet_options_menu)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.options_menu_bottom_sheet_container)).inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testExplorationActivity_openBottomsheet_selectHelpInBottomsheet_opensHelpActivity() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.action_bottom_sheet_options_menu)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withText(context.getString(R.string.menu_help))).inRoot(isDialog()).perform(click())
      testCoroutineDispatchers.runCurrent()
      val args = HelpActivityParams.newBuilder().apply {
        this.isFromNavigationDrawer = false
      }.build()
      intended(hasComponent(HelpActivity::class.java.name))
      intended(
        hasProtoExtra(
          HelpActivity.HELP_ACTIVITY_PARAMS_KEY,
          /* value= */ args
        )
      )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_openBottomsheet_selectOptionsInBottomsheet_opensOptionsActivity() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.action_bottom_sheet_options_menu)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withText(context.getString(R.string.menu_options))).inRoot(isDialog()).perform(click())
      testCoroutineDispatchers.runCurrent()
      val args =
        OptionsActivityParams.newBuilder().setIsFromNavigationDrawer(false)
          .build()
      intended(hasComponent(OptionsActivity::class.java.name))
      intended(
        hasProtoExtra(
          OptionsActivity.OPTIONS_ACTIVITY_PARAMS_KEY,
          /* value= */ args
        )
      )
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExplorationActivity_openBottomsheet_selectCloseOption_bottomSheetCloses() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.action_bottom_sheet_options_menu)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withText(context.getString(R.string.bottom_sheet_options_menu_close)))
        .inRoot(isDialog())
        .perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.options_menu_bottom_sheet_container)).check(doesNotExist())
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testActivity_openConceptCard_onHintsAndSolutionDialog_selectNavigationUp_conceptCardCloses() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      onView(withId(R.id.hints_and_solution_summary))
        .inRoot(isDialog())
        .perform(openClickableSpan("test_skill_id_1 concept card"))

      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withText("Another important skill")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_toolbar)).check(matches(isDisplayed()))

      onView(withContentDescription(R.string.navigate_up)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.concept_card_toolbar)).check(doesNotExist())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testExpActivity_openConceptCard_fromStateFragment_selectNavigationUp_conceptCardCloses() {
    setUpAudioForFractionLesson()
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      FRACTIONS_EXPLORATION_ID_1,
      shouldSavePartialProgress = false
    ) {
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Submit an incorrect answers.
      submitFractionAnswer(answerText = "3/2")

      onView(withId(R.id.feedback_text_view)).perform(openClickableSpan("refresher lesson"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_heading_text))
        .inRoot(isDialog())
        .check(matches(withText(containsString("Identify the numerator and denominator"))))
      onView(withId(R.id.concept_card_toolbar)).check(matches(isDisplayed()))

      onView(withContentDescription(R.string.navigate_up)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.concept_card_toolbar)).check(doesNotExist())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testExpActivity_openConceptCard_fromConceptCard_selectNavigationUp_conceptCardCloses() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      clickContinueButton()
      // Submit two incorrect answers.
      submitFractionAnswer(answerText = "1/3")
      submitFractionAnswer(answerText = "1/4")

      // Reveal the hint.
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      onView(withId(R.id.hints_and_solution_summary))
        .inRoot(isDialog())
        .perform(openClickableSpan("test_skill_id_1 concept card"))

      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withText("Another important skill")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_toolbar)).check(matches(isDisplayed()))

      // Click on concept card link.
      onView(withId(R.id.concept_card_explanation_text))
        .inRoot(isDialog())
        .perform(openClickableSpan("test_skill_id_0 concept card"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withText("An important skill")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withText("Hello. Welcome to Oppia.")).inRoot(isDialog()).check(matches(isDisplayed()))

      // Close concept card.
      onView(withContentDescription(R.string.navigate_up)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.concept_card_toolbar)).check(doesNotExist())
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testExploration_onFlashbackState_flashbackToolbarTitle_isDisplayedSuccessfully() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      onView(withId(R.id.exploration_toolbar_title))
        .check(matches(withText("Prototype Exploration")))

      moveToFlashbackState()

      // Verify text of toolbar title.
      onView(withId(R.id.flashback_toolbar_title))
        .check(matches(withText(R.string.flashback_toolbar_title_text)))

      // Verify toolbar color.
      onView(withId(R.id.exploration_toolbar)).check { view, _ ->
        val toolbar = view as Toolbar
        val actualColor = (toolbar.background as ColorDrawable).color
        val expectedColor = context.getColor(R.color.color_def_oppia_brown_dark)
        assertThat(expectedColor).isEqualTo(actualColor)
      }
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testFlashbackState_configurationChange_flashbackToolbarTitle_isDisplayedSuccessfully() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      moveToFlashbackState()
      onView(isRoot()).perform(orientationLandscape())
      testCoroutineDispatchers.runCurrent()

      // Verify text of toolbar title.
      onView(withId(R.id.flashback_toolbar_title))
        .check(matches(withText(R.string.flashback_toolbar_title_text)))

      // Verify toolbar color.
      onView(withId(R.id.exploration_toolbar)).check { view, _ ->
        val toolbar = view as Toolbar
        val actualColor = (toolbar.background as ColorDrawable).color
        val expectedColor = context.getColor(R.color.color_def_oppia_brown_dark)
        assertThat(expectedColor).isEqualTo(actualColor)
      }
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  @Test
  fun testFlashbackState_onClickCloseIconOnFlashbackState_flashbackToolbarIsNotVisible() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      moveToFlashbackState()

      // Click close icon on flashback toolbar.
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Verify flashback toolbar title is not displayed.
      onView(withId(R.id.flashback_toolbar_title)).check(matches(not(isDisplayed())))

      // Verify toolbar color.
      onView(withId(R.id.exploration_toolbar)).check { view, _ ->
        val toolbar = view as Toolbar
        val actualColor = (toolbar.background as ColorDrawable).color
        val expectedColor = context.getColor(R.color.color_def_oppia_green)
        assertThat(expectedColor).isEqualTo(actualColor)
      }

      // Verify text of toolbar title.
      onView(withId(R.id.exploration_toolbar_title))
        .check(matches(withText("Prototype Exploration")))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  fun testFlashbackState_backPressedOnFlashbackState_flashbackToolbarIsNotVisible() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      moveToFlashbackState()
      pressBack()

      // Verify flashback toolbar title is not displayed.
      onView(withId(R.id.flashback_toolbar_title)).check(matches(not(isDisplayed())))

      // Verify toolbar color.
      onView(withId(R.id.exploration_toolbar)).check { view, _ ->
        val toolbar = view as Toolbar
        val actualColor = (toolbar.background as ColorDrawable).color
        val expectedColor = context.getColor(R.color.color_def_oppia_green)
        assertThat(expectedColor).isEqualTo(actualColor)
      }

      // Verify text of toolbar title.
      onView(withId(R.id.exploration_toolbar_title))
        .check(matches(withText("Prototype Exploration")))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  fun testFlashbackState_onClickCloseIconOnFlashbackState_verifyNavigationToLatestPendingState() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      moveToFlashbackState()

      // Click close icon on flashback toolbar.
      onView(withContentDescription(R.string.nav_app_bar_navigate_up_description)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Verify navigation to latest pending state.
      val expectedText = "Two numbers are respectively 20% and 50% more than a third number." +
        " The ratio of the two numbers is:"
      verifyContentContains(expectedText)

      // Verify submit button is visible.
      onView(withId(R.id.submit_answer_button)).check(matches(isDisplayed()))

      // Verify flashback button is visible.
      onView(withId(R.id.flashback_button)).check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  fun testFlashbackState_backPressedOnFlashbackState_verifyNavigationToLatestPendingState() {
    markAllSpotlightsSeen()
    runWithLaunchedActivityAndStartedExploration(
      TEST_CLASSROOM_ID_0,
      TEST_TOPIC_ID_0,
      TEST_STORY_ID_0,
      TEST_EXPLORATION_ID_2,
      shouldSavePartialProgress = false
    ) {
      moveToFlashbackState()
      pressBack()

      // Verify navigation to latest pending state.
      val expectedText = "Two numbers are respectively 20% and 50% more than a third number." +
        " The ratio of the two numbers is:"
      verifyContentContains(expectedText)

      // Verify submit button is visible.
      onView(withId(R.id.submit_answer_button)).check(matches(isDisplayed()))

      // Verify flashback button is visible.
      onView(withId(R.id.flashback_button)).check(matches(isDisplayed()))
    }
    explorationDataController.stopPlayingExploration(isCompletion = false)
  }

  private fun moveToFlashbackState() {
    playThroughPrototypeState1()
    playThroughPrototypeState2()
    playThroughPrototypeState3()
    playThroughPrototypeState4()
    playThroughPrototypeState5()
    playThroughPrototypeState6()

    // Submit wrong answer.
    typeRatioExpression("4:8")
    clickSubmitAnswerButton()

    // Click on flashback button.
    clickFlashbackButton()
  }

  private fun playThroughPrototypeState1() {
    // First state: Continue interaction.
    clickContinueButton()
  }

  private fun playThroughPrototypeState2() {
    // Second state: Fraction input. Correct answer: 1/2.
    submitFractionAnswer("1/2")
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState3() {
    // Third state: Multiple choice. Correct answer: Eagle.
    selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState4() {
    // Fourth state: Item selection (radio buttons). Correct answer: Green.
    selectMultipleChoiceOption(optionPosition = 0, expectedOptionText = "Green")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState5() {
    // Fifth state: Item selection (checkboxes). Correct answer: {Red, Green, Blue}.
    selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
    selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
    selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState6() {
    // Sixth state: Numeric input. Correct answer: 121.
    typeNumericInput("121")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun typeNumericInput(text: String) {
    scrollToViewType(NUMERIC_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.numeric_input_interaction_view)
  }

  private fun typeTextIntoInteraction(text: String, interactionViewId: Int) {
    onView(withId(interactionViewId)).perform(
      appendText(text),
      closeSoftKeyboard()
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun selectItemSelectionCheckbox(optionPosition: Int, expectedOptionText: String) {
    clickSelection(
      optionPosition,
      targetClickViewId = R.id.item_selection_checkbox,
      expectedText = expectedOptionText,
      targetTextViewId = R.id.item_selection_contents_text_view
    )
  }

  private fun typeRatioExpression(text: String) {
    scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.ratio_input_interaction_view)
  }

  private fun clickFlashbackButton() {
    scrollToViewType(FLASHBACK_BUTTON)
    onView(withId(R.id.flashback_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun runWithLaunchedActivity(
    classroomId: String,
    topicId: String,
    storyId: String,
    explorationId: String,
    shouldSavePartialProgress: Boolean,
    testBlock: ActivityScenario<ExplorationActivity>.() -> Unit
  ) {
    // Note that the parent screen is defaulted to TOPIC_SCREEN_LESSONS_TAB since that's the most
    // typical route to playing an exploration.
    val intent =
      ExplorationActivity.createExplorationActivityIntent(
        ApplicationProvider.getApplicationContext(),
        LegacyProfileId.newBuilder().apply { internalId = internalProfileId }.build(),
        classroomId,
        topicId,
        storyId,
        explorationId,
        parentScreen = ExplorationActivityParams.ParentScreen.TOPIC_SCREEN_LESSONS_TAB,
        shouldSavePartialProgress
      )
    // Note that dispatchers are intentionally not executed here since the exploration needs to be
    // loaded before kicking off the current state DataProvider (otherwise there will be an
    // initialization order problem for ExplorationActivity).
    ActivityScenario.launch<ExplorationActivity>(intent).use(testBlock)
  }

  private fun runWithLaunchedActivityAndStartedExploration(
    classroomId: String,
    topicId: String,
    storyId: String,
    explorationId: String,
    shouldSavePartialProgress: Boolean,
    testBlock: ActivityScenario<ExplorationActivity>.() -> Unit
  ) {
    runWithLaunchedActivity(
      classroomId, topicId, storyId, explorationId, shouldSavePartialProgress
    ) {
      explorationDataController.startPlayingNewExploration(
        ProfileId.newBuilder().setInternalId(internalProfileId).build(),
        classroomId, topicId, storyId, explorationId
      )
      testCoroutineDispatchers.runCurrent()
      testBlock()
    }
  }

  private fun openClickableSpan(text: String): ViewAction {
    return object : ViewAction {
      override fun getDescription(): String = "openClickableSpan"

      override fun getConstraints(): Matcher<View> = hasClickableSpanWithText(text)

      override fun perform(uiController: UiController?, view: View?) {
        // The view shouldn't be null if the constraints are being met.
        (view as? TextView)?.getClickableSpans()?.findMatchingTextOrNull(text)?.onClick(view)
      }
    }
  }

  private fun List<Pair<String, ClickableSpan>>.findMatchingTextOrNull(text: String) =
    find { text in it.first }?.second

  private fun TextView.getClickableSpans(): List<Pair<String, ClickableSpan>> {
    val viewText = text
    return (viewText as Spannable).getSpans(
      /* start= */ 0, /* end= */ text.length, ClickableSpan::class.java
    ).map {
      viewText.subSequence(viewText.getSpanStart(it), viewText.getSpanEnd(it)).toString() to it
    }
  }

  private fun hasClickableSpanWithText(text: String): Matcher<View> {
    return object : TypeSafeMatcher<View>(TextView::class.java) {
      override fun describeTo(description: Description?) {
        description?.appendText("has ClickableSpan with text")?.appendValue(text)
      }

      override fun matchesSafely(item: View?): Boolean {
        return (item as? TextView)?.getClickableSpans()?.findMatchingTextOrNull(text) != null
      }
    }
  }

  private fun markSpotlightSeen(feature: Spotlight.FeatureCase) {
    val profileId = LegacyProfileId.newBuilder().setInternalId(internalProfileId).build()
    spotlightStateController.markSpotlightViewed(profileId, feature)
    testCoroutineDispatchers.runCurrent()
  }

  private fun markAllSpotlightsSeen() {
    markSpotlightSeen(Spotlight.FeatureCase.LESSONS_BACK_BUTTON)
    markSpotlightSeen(Spotlight.FeatureCase.VOICEOVER_PLAY_ICON)
    markSpotlightSeen(Spotlight.FeatureCase.VOICEOVER_LANGUAGE_ICON)
  }

  private fun logIntoAdminThrice() {
    monitorFactory.waitForNextSuccessfulResult(profileTestHelper.logIntoAdmin())
    monitorFactory.waitForNextSuccessfulResult(profileTestHelper.logIntoAdmin())
    monitorFactory.waitForNextSuccessfulResult(profileTestHelper.logIntoAdmin())
  }

  private fun setUpAudio() {
    // Only initialize the Robolectric shadows when running on Robolectric (and use reflection since
    // Espresso can't load Robolectric into its classpath).
    if (isOnRobolectric()) {
      val dataSource = createAudioDataSource(
        explorationId = RATIOS_EXPLORATION_ID_0,
        audioFileName = "content-en-057j51i2es.mp3"
      )
      addShadowMediaPlayerException(dataSource!!, IOException("Test does not have networking"))
    }
  }

  private fun setUpAudioForFractionLesson() {
    // Only initialize the Robolectric shadows when running on Robolectric (and use reflection since
    // Espresso can't load Robolectric into its classpath).
    if (isOnRobolectric()) {
      val dataSource = createAudioDataSource(
        explorationId = FRACTIONS_EXPLORATION_ID_0,
        audioFileName = "content-en-nb3k4zuyir.mp3"
      )
      val dataSource2 = createAudioDataSource(
        explorationId = FRACTIONS_EXPLORATION_ID_0,
        audioFileName = "content-hi-en-l8ik9pdxj2a.mp3"
      )
      val dataSource3 = createAudioDataSource(
        explorationId = FRACTIONS_EXPLORATION_ID_1,
        audioFileName = "content-en-ouqm7j21vt8.mp3"
      )
      addShadowMediaPlayerException(dataSource!!, IOException("Test does not have networking"))
      addShadowMediaPlayerException(dataSource2!!, IOException("Test does not have networking"))
      addShadowMediaPlayerException(dataSource3!!, IOException("Test does not have networking"))
    }
  }

  private fun addShadowMediaPlayerException(dataSource: Any, exception: Exception) {
    val classLoader = ExplorationActivityTest::class.java.classLoader!!
    val shadowMediaPlayerClass = classLoader.loadClass("org.robolectric.shadows.ShadowMediaPlayer")
    val addException =
      shadowMediaPlayerClass.getDeclaredMethod(
        "addException",
        dataSource.javaClass,
        IOException::class.java
      )
    addException.invoke(/* obj= */ null, dataSource, exception)
  }

  private fun setUpShadowMediaPlayerProvider() {
    if (!isOnRobolectric()) return
    val classLoader = ExplorationActivityTest::class.java.classLoader!!
    val shadowMediaPlayerClass = classLoader.loadClass("org.robolectric.shadows.ShadowMediaPlayer")
    val mediaInfoProviderClass =
      classLoader.loadClass("org.robolectric.shadows.ShadowMediaPlayer\$MediaInfoProvider")
    val mediaInfoClass =
      classLoader.loadClass("org.robolectric.shadows.ShadowMediaPlayer\$MediaInfo")
    val mediaInfoConstructor = mediaInfoClass.getConstructor(Int::class.java, Int::class.java)
    val provider = java.lang.reflect.Proxy.newProxyInstance(
      classLoader,
      arrayOf(mediaInfoProviderClass)
    ) { _, _, _ ->
      mediaInfoConstructor.newInstance(/* duration= */ 10_000, /* preparationDelay= */ 0)
    }
    val setMediaInfoProvider =
      shadowMediaPlayerClass.getDeclaredMethod("setMediaInfoProvider", mediaInfoProviderClass)
    setMediaInfoProvider.invoke(/* obj= */ null, provider)
  }

  private fun isOnRobolectric(): Boolean {
    return ApplicationProvider.getApplicationContext<TestApplication>().isOnRobolectric()
  }

  @Suppress("SameParameterValue")
  private fun createAudioDataSource(explorationId: String, audioFileName: String): Any? {
    val audioUrl = createAudioUrl(explorationId, audioFileName)
    val classLoader = ExplorationActivityTest::class.java.classLoader!!
    val dataSourceClass = classLoader.loadClass("org.robolectric.shadows.util.DataSource")
    val toDataSource =
      dataSourceClass.getDeclaredMethod(
        "toDataSource",
        String::class.java,
        Map::class.java
      )
    return toDataSource.invoke(/* obj= */ null, audioUrl, /* headers= */ null)
  }

  private fun createAudioUrl(explorationId: String, audioFileName: String): String {
    return "https://storage.googleapis.com/oppiaserver-resources/" +
      "exploration/$explorationId/assets/audio/$audioFileName"
  }

  private fun updateContentLanguage(profileId: LegacyProfileId, language: OppiaLanguage) {
    val updateProvider = translationController.updateWrittenTranslationContentLanguage(
      profileId.toProfileIdPreservingZero(),
      WrittenTranslationLanguageSelection.newBuilder().apply {
        selectedLanguage = language
      }.build()
    )
    monitorFactory.waitForNextSuccessfulResult(updateProvider)
  }

  private fun clickContinueButton() {
    scrollToViewType(StateItemViewModel.ViewType.CONTINUE_INTERACTION)
    onView(withId(R.id.continue_interaction_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun submitFractionAnswer(answerText: String) {
    scrollToViewType(FRACTION_INPUT_INTERACTION)
    onView(withId(R.id.fraction_input_interaction_view)).perform(
      appendText(answerText)
    )
    testCoroutineDispatchers.runCurrent()

    scrollToViewType(StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun openHintsAndSolutionsDialog() {
    onView(withId(R.id.hints_and_solution_fragment_container)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun pressRevealHintButton(hintPosition: Int) {
    onView(withId(R.id.hints_and_solution_recycler_view))
      .inRoot(isDialog())
      .perform(scrollToPosition<RecyclerView.ViewHolder>(hintPosition * 2))
    onView(allOf(withId(R.id.reveal_hint_button), isDisplayed()))
      .inRoot(isDialog())
      .perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyContentContains(expectedHtml: String) {
    scrollToViewType(StateItemViewModel.ViewType.CONTENT)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.state_recycler_view,
        position = 0,
        targetViewId = R.id.content_text_view
      )
    ).check(matches(withText(containsString(expectedHtml))))
  }

  private fun scrollToViewType(viewType: StateItemViewModel.ViewType) {
    onView(withId(R.id.state_recycler_view)).perform(
      scrollToHolder(StateViewHolderTypeMatcher(viewType))
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickContinueNavigationButton() {
    scrollToViewType(StateItemViewModel.ViewType.CONTINUE_NAVIGATION_BUTTON)
    onView(withId(R.id.continue_navigation_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun selectMultipleChoiceOption(optionPosition: Int, expectedOptionText: String) {
    clickSelection(
      optionPosition,
      targetClickViewId = R.id.multiple_choice_radio_button,
      expectedText = expectedOptionText,
      targetTextViewId = R.id.multiple_choice_content_text_view
    )
  }

  private fun clickSelection(
    optionPosition: Int,
    targetClickViewId: Int,
    expectedText: String,
    targetTextViewId: Int
  ) {
    scrollToViewType(StateItemViewModel.ViewType.SELECTION_INTERACTION)
    // First, check that the option matches what's expected by the test.
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = optionPosition,
        targetViewId = targetTextViewId
      )
    ).check(matches(withText(containsString(expectedText))))
    // Then, click on it.
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = optionPosition,
        targetViewId = targetClickViewId
      )
    ).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickSubmitAnswerButton() {
    scrollToViewType(StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  /**
   * [BaseMatcher] that matches against the first occurrence of the specified view holder type in
   * StateFragment's RecyclerView.
   */
  private class StateViewHolderTypeMatcher(
    private val viewType: StateItemViewModel.ViewType
  ) : BaseMatcher<RecyclerView.ViewHolder>() {
    override fun describeTo(description: Description?) {
      description?.appendText("item view type of $viewType")
    }

    override fun matches(item: Any?): Boolean {
      return (item as? RecyclerView.ViewHolder)?.itemViewType == viewType.ordinal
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
      ExplorationStorageTestModule::class,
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

    fun inject(explorationActivityTest: ExplorationActivityTest)

    @IsOnRobolectric
    fun isOnRobolectric(): Boolean
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerExplorationActivityTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(explorationActivityTest: ExplorationActivityTest) {
      component.inject(explorationActivityTest)
    }

    fun isOnRobolectric(): Boolean = component.isOnRobolectric()

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
