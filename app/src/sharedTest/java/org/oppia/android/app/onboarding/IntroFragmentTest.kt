package org.oppia.android.app.onboarding

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtraWithKey
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
import org.hamcrest.CoreMatchers.not
import org.junit.After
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
import org.oppia.android.app.model.AudioLanguage
import org.oppia.android.app.model.AudioLanguageActivityParams
import org.oppia.android.app.model.IntroActivityParams
import org.oppia.android.app.model.IntroActivityParams.ParentScreen.CREATE_PROFILE_SCREEN
import org.oppia.android.app.model.IntroActivityParams.ParentScreen.PIN_PASSWORD_SCREEN
import org.oppia.android.app.model.IntroActivityParams.ParentScreen.PROFILE_CHOOSER_SCREEN
import org.oppia.android.app.model.IntroFragmentArguments
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.options.AudioLanguageActivity
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.app.utility.EspressoTestsMatchers.hasProtoExtra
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
import org.oppia.android.testing.FakeAnalyticsEventLogger
import org.oppia.android.testing.OppiaTestRule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.logging.EventLogSubject.Companion.assertThat
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.profile.ProfileTestHelper
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.extensions.getProto
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.html.HtmlParserEntityTypeModule
import org.oppia.android.util.parser.image.GlideImageLoaderModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.oppia.android.util.profile.CurrentUserProfileIdIntentDecorator.extractCurrentUserProfileId
import org.oppia.android.util.profile.PROFILE_ID_INTENT_DECORATOR
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [IntroFragmentTest]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(
  application = IntroFragmentTest.TestApplication::class,
  qualifiers = "port-xxhdpi"
)
class IntroFragmentTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @get:Rule val oppiaTestRule = OppiaTestRule()
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject lateinit var context: Context
  @Inject lateinit var profileTestHelper: ProfileTestHelper
  @Inject lateinit var fakeAnalyticsEventLogger: FakeAnalyticsEventLogger

  private val testProfileNickname = "John"
  private val testInternalProfileId = 0
  private val testProfileId =
    LegacyProfileId.newBuilder().setInternalId(testInternalProfileId).build()

  @Before
  fun setUp() {
    Intents.init()
    setUpTestApplicationComponent()
    profileTestHelper.initializeProfiles()
    testCoroutineDispatchers.registerIdlingResource()
  }

  @After
  fun tearDown() {
    testCoroutineDispatchers.unregisterIdlingResource()
    Intents.release()
  }

  @Test
  fun testFragment_explanationText_isDisplayed() {
    launchOnboardingLearnerIntroActivity().use {
      onView(withId(R.id.onboarding_learner_intro_title))
        .check(matches(withText("Welcome, John!")))
      onView(withText(R.string.onboarding_learner_intro_classroom_text))
        .check(matches(isDisplayed()))
      onView(withText(R.string.onboarding_learner_intro_practice_text))
        .check(matches(isDisplayed()))
      onView(
        withText(
          context.getString(
            R.string.onboarding_learner_intro_feedback_text,
            context.getString(R.string.app_name)
          )
        )
      ).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testFragment_parentScreenIsCreateProfile_stepCountTextIsDisplayed() {
    launchOnboardingLearnerIntroActivity().use {
      onView(withId(R.id.onboarding_steps_count))
        .check(matches(isDisplayed()))
      onView(withId(R.id.onboarding_steps_count))
        .check(matches(withText(R.string.onboarding_step_count_four)))
    }
  }

  @Test
  fun testFragment_parentScreenIsProfileChooser_stepCountTextIsNotDisplayed() {
    launchOnboardingLearnerIntroActivity(PROFILE_CHOOSER_SCREEN).use {
      onView(withId(R.id.onboarding_steps_count))
        .check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testFragment_parentScreenIsPinActivity_stepCountTextIsNotDisplayed() {
    launchOnboardingLearnerIntroActivity(PIN_PASSWORD_SCREEN).use {
      onView(withId(R.id.onboarding_steps_count))
        .check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testFragment_portraitMode_backButtonPressed_currentScreenIsDestroyed() {
    launchOnboardingLearnerIntroActivity().use { scenario ->
      onView(withId(R.id.onboarding_navigation_back)).perform(click())
      testCoroutineDispatchers.runCurrent()
      scenario?.onActivity { activity ->
        assertThat(activity.isFinishing).isTrue()
      }
    }
  }

  @Test
  fun testFragment_landscapeMode_backButtonPressed_currentScreenIsDestroyed() {
    launchOnboardingLearnerIntroActivity().use { scenario ->
      onView(ViewMatchers.isRoot()).perform(orientationLandscape())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.onboarding_navigation_back)).perform(click())
      testCoroutineDispatchers.runCurrent()
      scenario?.onActivity { activity ->
        assertThat(activity.isFinishing).isTrue()
      }
    }
  }

  @Test
  fun testFragment_portraitMode_continueButtonClicked_launchesAudioLanguageScreen() {
    launchOnboardingLearnerIntroActivity().use {
      onView(withId(R.id.onboarding_navigation_continue)).perform(click())
      testCoroutineDispatchers.runCurrent()

      val expectedParams = AudioLanguageActivityParams.newBuilder().apply {
        this.audioLanguage = AudioLanguage.ENGLISH_AUDIO_LANGUAGE
        this.parentScreen = AudioLanguageActivityParams.ParentScreen.LEARNER_INTRO_SCREEN
      }.build()

      intended(hasComponent(AudioLanguageActivity::class.java.name))
      intended(hasExtraWithKey(PROFILE_ID_INTENT_DECORATOR))
      intended(hasProtoExtra("AudioLanguageActivity.params", expectedParams))
    }
  }

  @Test
  fun testFragment_landscapeMode_continueButtonClicked_launchesAudioLanguageScreen() {
    launchOnboardingLearnerIntroActivity().use {
      onView(ViewMatchers.isRoot()).perform(orientationLandscape())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.onboarding_navigation_continue)).perform(click())
      testCoroutineDispatchers.runCurrent()

      intended(hasComponent(AudioLanguageActivity::class.java.name))
      intended(hasExtraWithKey(PROFILE_ID_INTENT_DECORATOR))
    }
  }

  @Test
  fun testFragment_launchFragment_logsProfileOnboardingStartedEvent() {
    launchOnboardingLearnerIntroActivity().use {
      val event = fakeAnalyticsEventLogger.getMostRecentEvent()
      assertThat(event).hasStartProfileOnboardingContextThat {
        hasProfileIdThat().isEqualTo(testProfileId)
      }
    }
  }

  @Test
  fun testFragment_argumentsAreCorrect() {
    val nonDefaultProfileId = LegacyProfileId.newBuilder().setInternalId(1).build()

    launchOnboardingLearnerIntroActivity(profileId = nonDefaultProfileId)?.use { scenario ->
      scenario.onActivity { activity ->
        val introFragment = activity.supportFragmentManager
          .findFragmentById(R.id.learner_intro_fragment_placeholder) as IntroFragment

        val args = checkNotNull(introFragment.arguments) {
          "Expected arguments to be passed to IntroFragment"
        }
        val receivedArgs = args.getProto(
          IntroFragment.INTRO_FRAGMENT_ARGUMENT_KEY,
          IntroFragmentArguments.getDefaultInstance()
        )

        assertThat(args.extractCurrentUserProfileId()).isEqualTo(nonDefaultProfileId)
        assertThat(receivedArgs.profileNickname).isEqualTo(testProfileNickname)
        assertThat(receivedArgs.parentScreen).isEqualTo(CREATE_PROFILE_SCREEN)
      }
    }
  }

  private fun launchOnboardingLearnerIntroActivity(
    parentScreen: IntroActivityParams.ParentScreen = CREATE_PROFILE_SCREEN,
    profileId: LegacyProfileId = testProfileId
  ): ActivityScenario<IntroActivity>? {
    val params = IntroActivityParams.newBuilder()
      .setProfileNickname(testProfileNickname)
      .setParentScreen(parentScreen)
      .build()

    val scenario = ActivityScenario.launch<IntroActivity>(
      IntroActivity.createIntroActivity(context, params, profileId)
    )
    testCoroutineDispatchers.runCurrent()
    return scenario
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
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
    interface Builder : ApplicationComponent.Builder

    fun inject(introFragmentTest: IntroFragmentTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerIntroFragmentTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(introFragmentTest: IntroFragmentTest) {
      component.inject(introFragmentTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
