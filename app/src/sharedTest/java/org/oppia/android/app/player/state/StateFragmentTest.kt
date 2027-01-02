package org.oppia.android.app.player.state

import android.app.Application
import android.content.Context
import android.os.Looper
import android.text.InputType
import android.text.Spanned
import android.text.style.ClickableSpan
import android.text.style.ImageSpan
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ActivityScenario.launch
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.PerformException
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToHolder
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import androidx.test.espresso.matcher.ViewMatchers.Visibility.VISIBLE
import androidx.test.espresso.matcher.ViewMatchers.hasChildCount
import androidx.test.espresso.matcher.ViewMatchers.hasFocus
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isClickable
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isDisplayingAtLeast
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isFocusable
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withHint
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.util.HumanReadables
import androidx.test.espresso.util.TreeIterables
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.load.engine.executor.MockGlideExecutor
import com.google.common.truth.Truth.assertThat
import dagger.BindsInstance
import dagger.Component
import kotlinx.coroutines.CoroutineDispatcher
import org.hamcrest.BaseMatcher
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.containsString
import org.hamcrest.CoreMatchers.not
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.TypeSafeMatcher
import org.junit.After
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
import org.oppia.android.app.customview.LessonProgressIndicatorView
import org.oppia.android.app.devoptions.DeveloperOptionsModule
import org.oppia.android.app.devoptions.DeveloperOptionsStarterModule
import org.oppia.android.app.model.InteractionObject
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.OppiaLanguage
import org.oppia.android.app.model.OppiaLanguage.ARABIC_VALUE
import org.oppia.android.app.model.StateFragmentArguments
import org.oppia.android.app.model.UserAnswer
import org.oppia.android.app.model.WrittenTranslationLanguageSelection
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.ALGEBRAIC_EXPRESSION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTENT
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTINUE_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTINUE_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.DRAG_DROP_SORT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FEEDBACK
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FLASHBACK_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FLASHBACK_SOLUTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FRACTION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.LESSON_PROGRESS_INDICATOR
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.MATH_EQUATION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.NEXT_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.NUMERIC_EXPRESSION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.NUMERIC_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.PREVIOUS_RESPONSES_HEADER
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.RATIO_EXPRESSION_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.RETURN_TO_QUESTION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.RETURN_TO_TOPIC_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SELECTION_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMITTED_ANSWER
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.TEXT_INPUT_INTERACTION
import org.oppia.android.app.player.state.testing.StateFragmentTestActivity
import org.oppia.android.app.recyclerview.RecyclerViewMatcher.Companion.atPositionOnView
import org.oppia.android.app.recyclerview.RecyclerViewMatcher.Companion.scrollToNestedPosition
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.app.utility.ChildViewCoordinatesProvider
import org.oppia.android.app.utility.CustomGeneralLocation
import org.oppia.android.app.utility.DragViewAction
import org.oppia.android.app.utility.EspressoTestsMatchers.withDrawable
import org.oppia.android.app.utility.OrientationChangeAction.Companion.orientationLandscape
import org.oppia.android.app.utility.RecyclerViewCoordinatesProvider
import org.oppia.android.app.utility.clickPoint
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
import org.oppia.android.domain.exploration.ExplorationProgressModule
import org.oppia.android.domain.exploration.ExplorationStorageModule
import org.oppia.android.domain.exploration.lightweightcheckpointing.ExplorationCheckpointController
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionConfigFastShowTestModule
import org.oppia.android.domain.hintsandsolution.HintsAndSolutionProdModule
import org.oppia.android.domain.onboarding.ExpirationMetaDataRetrieverModule
import org.oppia.android.domain.oppialogger.LogStorageModule
import org.oppia.android.domain.oppialogger.LoggingIdentifierModule
import org.oppia.android.domain.oppialogger.analytics.ApplicationLifecycleModule
import org.oppia.android.domain.oppialogger.analytics.CpuPerformanceSnapshotterModule
import org.oppia.android.domain.oppialogger.logscheduler.MetricLogSchedulerModule
import org.oppia.android.domain.oppialogger.loguploader.LogReportWorkerModule
import org.oppia.android.domain.platformparameter.PlatformParameterSingletonModule
import org.oppia.android.domain.profile.ProfileManagementController
import org.oppia.android.domain.question.QuestionModule
import org.oppia.android.domain.topic.FRACTIONS_EXPLORATION_ID_0
import org.oppia.android.domain.topic.FRACTIONS_EXPLORATION_ID_1
import org.oppia.android.domain.topic.RATIOS_EXPLORATION_ID_0
import org.oppia.android.domain.topic.TEST_EXPLORATION_ID_13
import org.oppia.android.domain.topic.TEST_EXPLORATION_ID_2
import org.oppia.android.domain.topic.TEST_EXPLORATION_ID_4
import org.oppia.android.domain.topic.TEST_EXPLORATION_ID_5
import org.oppia.android.domain.topic.TEST_STORY_ID_0
import org.oppia.android.domain.topic.TEST_TOPIC_ID_0
import org.oppia.android.domain.translation.TranslationController
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.FakeAnalyticsEventLogger
import org.oppia.android.testing.OppiaTestRule
import org.oppia.android.testing.RunOn
import org.oppia.android.testing.TestImageLoaderModule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.TestPlatform
import org.oppia.android.testing.assertThrows
import org.oppia.android.testing.data.DataProviderTestMonitor
import org.oppia.android.testing.espresso.EditTextInputAction.replaceText
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.DefineAppLanguageLocaleContext
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.lightweightcheckpointing.ExplorationCheckpointTestHelper
import org.oppia.android.testing.logging.EventLogSubject.Companion.assertThat
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.profile.ProfileTestHelper
import org.oppia.android.testing.robolectric.IsOnRobolectric
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.CoroutineExecutorService
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClock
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
import org.oppia.android.util.parser.image.ImageParsingModule
import org.oppia.android.util.parser.image.TestGlideImageLoader
import org.oppia.android.util.profile.toProfileIdPreservingZero
import org.oppia.android.util.threading.BackgroundDispatcher
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.io.IOException
import java.lang.reflect.InvocationTargetException
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [StateFragment]. */
@RunWith(AndroidJUnit4::class)
@Config(application = StateFragmentTest.TestApplication::class, qualifiers = "port-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
// FunctionName: test names are conventionally named with underscores.
// SameParameterValue: tests should have specific context included/excluded for readability.
@Suppress("FunctionName", "SameParameterValue")
class StateFragmentTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @get:Rule val oppiaTestRule = OppiaTestRule()

  @Inject lateinit var profileTestHelper: ProfileTestHelper
  @Inject lateinit var context: Context
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @field:[Inject BackgroundDispatcher] lateinit var backgroundDispatcher: CoroutineDispatcher
  @Inject lateinit var explorationCheckpointTestHelper: ExplorationCheckpointTestHelper
  @Inject lateinit var explorationCheckpointController: ExplorationCheckpointController
  @Inject lateinit var translationController: TranslationController
  @Inject lateinit var monitorFactory: DataProviderTestMonitor.Factory
  @Inject lateinit var testGlideImageLoader: TestGlideImageLoader
  @Inject lateinit var profileManagementController: ProfileManagementController
  @Inject lateinit var fakeAnalyticsEventLogger: FakeAnalyticsEventLogger
  @Inject lateinit var oppiaClock: FakeOppiaClock

  private val profileId = LegacyProfileId.newBuilder().apply { internalId = 1 }.build()

  @After
  fun tearDown() {
    TestPlatformParameterModule.reset()
    testCoroutineDispatchers.unregisterIdlingResource()
    Intents.release()
  }

  // TODO(#388): Add more test-cases
  //  1. Actually going through each of the exploration states with typing text/clicking the correct
  //     answers for each of the interactions.
  //  2. Verifying the button visibility state based on whether text is missing, then
  //     present/missing for text input or numeric input.
  //  3. Testing providing the wrong answer and showing feedback and the same question again.
  //  4. Configuration change with typed text (e.g. for numeric or text input) retains that
  //     temporary
  //     text and you can continue with the exploration after rotating.
  //  5. Configuration change after submitting the wrong answer to show that the old answer & re-ask
  //     of the question stay the same.
  //  6. Backward/forward navigation along with configuration changes to verify that you stay on the
  //     navigated state.
  //  7. Verifying that old answers were present when navigation backward/forward.
  //  8. Testing providing the wrong answer and showing hints.
  //  9. Testing all possible invalid/error input cases for each interaction.
  //  10. Testing interactions with custom Oppia tags (including images) render correctly (when
  //      manually inspected) and are correctly functional.
  //  11. Add tests for hints & solutions.
  //  13. Add tests for audio states, including: audio playing & having an error, or no-network
  //      connectivity scenarios. See the PR introducing this comment & #1340 / #1341 for context.
  //  14. Add tests to check the placeholder in FractionInput, TextInput and NumericInput.
  //  15. Add tests to check drag and drop answers are persisted when orientation changes.

  @Test
  fun testStateFragment_loadExp_explorationLoads() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Due to the exploration activity loading, the play button should no longer be visible.
      onView(withId(R.id.play_test_exploration_button)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testStateFragment_loadExp_explorationLoads_changeConfiguration_buttonIsNotVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      rotateToLandscape()

      // Due to the exploration activity loading, the play button should no longer be visible.
      onView(withId(R.id.play_test_exploration_button)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testStateFragment_loadExp_explorationHasContinueButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      scrollToViewType(CONTINUE_INTERACTION)

      onView(withId(R.id.continue_interaction_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfiguration_explorationHasContinueButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      rotateToLandscape()

      scrollToViewType(CONTINUE_INTERACTION)
      onView(withId(R.id.continue_interaction_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_configurationChange_previousButtonStateRetained() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()
      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
      rotateToLandscape()
      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_configurationChange_nextButtonStateRetained() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()
      clickPreviousNavigationButton()
      onView(withId(R.id.next_state_navigation_button)).check(matches(isDisplayed()))
      rotateToLandscape()
      onView(withId(R.id.next_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_hasSubmitButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      clickContinueInteractionButton()

      verifySubmitAnswerButtonIsEnabled()
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfiguration_secondState_hasSubmitButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()

      clickContinueInteractionButton()

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_submitAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      typeFractionText("1/2")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_textInputInteraction_submitButtonVisibility_basedOnTextPresence() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()

      verifySubmitAnswerButtonIsEnabled()

      clickSubmitAnswerButton()
      scrollToViewType(TEXT_INPUT_INTERACTION)
      onView(withId(R.id.text_input_error)).check(matches(isDisplayed()))
      verifySubmitAnswerButtonIsDisabled()

      typeTextInput("finnish")
      verifySubmitAnswerButtonIsEnabled()
    }
  }

  @Test
  fun testStateFragment_numericInputInteraction_submitButtonVisibility_basedOnTextPresence() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()

      verifySubmitAnswerButtonIsEnabled()

      clickSubmitAnswerButton()
      scrollToViewType(NUMERIC_INPUT_INTERACTION)
      onView(withId(R.id.numeric_input_interaction_text_view))
        .check(matches(isDisplayed()))
      verifySubmitAnswerButtonIsDisabled()

      typeNumericInput("121")
      verifySubmitAnswerButtonIsEnabled()
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_submitAnswer_clickSubmit_continueButtonIsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()
      typeFractionText("1/2")

      clickSubmitAnswerButton()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(
        matches(withText(R.string.state_continue_button))
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_landscape_secondState_submitAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()

      typeFractionText("1/2")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_land_secondState_submitAnswer_clickSubmit_continueIsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()
      typeFractionText("1/2")

      clickSubmitAnswerButton()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(
        matches(withText(R.string.state_continue_button))
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_submitInvalidAnswer_disablesSubmitAndShowsError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      // Attempt to submit an invalid answer.
      typeFractionText("1/")
      clickSubmitAnswerButton()

      // The submission button should now be disabled and there should be an error.
      verifySubmitAnswerButtonIsDisabled()
      onView(withId(R.id.fraction_input_error)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_land_secondState_submitInvalidAnswer_disablesSubmitAndShowsError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()

      // Attempt to submit an invalid answer.
      typeFractionText("1/")
      clickSubmitAnswerButton()

      // The submission button should now be disabled and there should be an error.
      verifySubmitAnswerButtonIsDisabled()
      onView(withId(R.id.fraction_input_error)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_invalidAnswer_submitAnswerIsNotEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      typeFractionText("1/")
      clickSubmitAnswerButton()

      verifySubmitAnswerButtonIsDisabled()
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // Robolectric tests don't rotate like this to recreate activity
  fun testStateFragment_loadExp_invalidAnswer_changeConfiguration_submitButtonIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      typeFractionText("1/")

      clickSubmitAnswerButton()

      rotateToLandscape()

      onView(withId(R.id.submit_answer_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_invalidAnswer_updated_submitAnswerIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()
      typeFractionText("1/")
      clickSubmitAnswerButton()

      // Add another '2' to change the pending input text.
      typeFractionText("2")

      // The submit button should be re-enabled since the text view changed.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_land_secondState_invalidAnswer_submitAnswerIsNotEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()

      typeFractionText("1/")
      clickSubmitAnswerButton()

      verifySubmitAnswerButtonIsDisabled()
    }
  }

  @Test
  fun testStateFragment_loadExp_land_secondState_invalidAnswer_updated_submitAnswerIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()
      typeFractionText("1/")
      clickSubmitAnswerButton()

      // Add another '2' to change the pending input text.
      typeFractionText("2")

      // The submit button should be re-enabled since the text view changed.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_submitWrongAnswer_contentDescriptionIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      // Attempt to submit an wrong answer.
      typeFractionText("1/4")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withContentDescription(
            "Incorrect submitted answer: 1/4"
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_secondState_submitCorrectAnswer_contentDescriptionIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      // Attempt to submit a correct answer.
      typeFractionText("1/2")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withContentDescription(
            "Correct submitted answer: 1/2"
          )
        )
      )
    }
  }

  /**
   * Tests that when answer classification fails with an internal exception during exploration play,
   * an [IllegalStateException] is thrown on the main thread, preserving the classifier error cause.
   */
  @Test
  fun testStateFragment_submitAnswer_classificationFails_throwsIllegalStateException() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()

      val mismatchedAnswer = UserAnswer.newBuilder()
        .setAnswer(InteractionObject.newBuilder().setBoolValue(true).build())
        .build()

      scenario.onActivity { activity ->
        val fragment = activity.supportFragmentManager
          .findFragmentById(R.id.state_fragment_placeholder) as StateFragment
        fragment.onAnswerReadyForSubmission(mismatchedAnswer)
      }

      val exception = assertThrows<Exception> {
        testCoroutineDispatchers.runCurrent()
      }
      val outcomeException = (exception as? InvocationTargetException)?.cause ?: exception
      assertThat(outcomeException).isInstanceOf(IllegalStateException::class.java)
      assertThat(outcomeException).hasMessageThat().contains("Failed to retrieve answer outcome")
      assertThat(outcomeException).hasCauseThat().isInstanceOf(IllegalStateException::class.java)
      assertThat(outcomeException).hasCauseThat()
        .hasMessageThat()
        .contains("Failed when classifying answer")
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_hasEnabledSubmitButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfiguration_thirdState_hasEnabledSubmitButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()

      playThroughPrototypeState1()
      playThroughPrototypeState2()

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_submitWithoutAnswer_showsErrorMessage() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      clickSubmitAnswerButton()
      onView(withId(R.id.selection_input_error))
        .check(
          matches(
            withText(
              R.string.selection_error_empty_input
            )
          )
        )
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_selectAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_selectAnswer_clickSubmit_continueButtonIsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(
        matches(withText(R.string.state_continue_button))
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_landscape_thirdState_selectAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_land_thirdState_selectAnswer_clickSubmit_continueIsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()
      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(
        matches(withText(R.string.state_continue_button))
      )
    }
  }

  @Test
  fun testStateFragment_fractionInput_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()
      typeFractionText("1/2")
      rotateToLandscape()
      onView(withId(R.id.fraction_input_interaction_view)).check(matches(withText("1/2")))
    }
  }

  @Test
  fun testStateFragment_numericInput_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      typeNumericInput("90")
      rotateToLandscape()
      onView(withId(R.id.numeric_input_interaction_view)).check(matches(withText("90")))
    }
  }

  @Test
  fun testStateFragment_ratioInput_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      typeRatioExpression("3:5")
      rotateToLandscape()
      onView(withId(R.id.ratio_input_interaction_view)).check(matches(withText("3:5")))
    }
  }

  @Test
  fun testStateFragment_textInput_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      typeTextInput("finnish")
      rotateToLandscape()
      onView(withId(R.id.text_input_interaction_view)).check(matches(withText("finnish")))
    }
  }

  @Test
  fun testStateFragment_selectMultipleChoiceOption_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      rotateToLandscape()
      scrollToViewType(SELECTION_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isNotChecked()))
    }
  }

  @Test
  fun testStateFragment_selectItemSelectionCheckbox_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")
      rotateToLandscape()
      scrollToViewType(SELECTION_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 3,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 4,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 5,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      typeNumericExpression("1+2")
      rotateToLandscape()
      onView(withId(R.id.math_expression_input_interaction_view)).check(matches(withText("1+2")))
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()
      typeAlgebraicExpression("x^2-x-2")
      rotateToLandscape()
      onView(withId(R.id.math_expression_input_interaction_view)).check(
        matches(withText("x^2-x-2"))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()
      typeMathEquation("x^2-x-2=2y")
      rotateToLandscape()
      onView(withId(R.id.math_expression_input_interaction_view)).check(
        matches(withText("x^2-x-2=2y"))
      )
    }
  }

  @Test
  fun testStateFragment_differentSelectionInteractions_doesNotShareSavedInputState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      selectMultipleChoiceOption(optionPosition = 0, expectedOptionText = "Green")
      rotateToLandscape()
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isChecked()))
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      // Ensure all checkboxes are unchecked, indicating no saved input state
      // from previous interactions.
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 3,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 4,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 5,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isNotChecked()))
    }
  }

  @Test
  fun testStateFragment_sameSelectionInteractions_doesNotShareSavedInputState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      rotateToLandscape()
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isChecked()))
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      // Ensure all radio buttons are not selected, indicating no saved input state
      // from previous interactions.
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isNotChecked()))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_radio_button
        )
      ).check(matches(isNotChecked()))
    }
  }

  @Test
  fun testStateFragment_textBasedInteractions_doesNotShareSavedInputState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      typeNumericExpression("1+2")
      rotateToLandscape()
      onView(withId(R.id.math_expression_input_interaction_view)).check(matches(withText("1+2")))
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      // Ensure empty input, indicating no saved input state from previous interactions.
      onView(withId(R.id.math_expression_input_interaction_view)).check(matches(withText("")))
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_submitInvalidAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Attempt to submit an invalid answer.
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Chicken")
      clickSubmitAnswerButton()

      // The submission button should now still be enabled as empty input error will be displayed
      // if submit button is clicked without choosing an answer.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_land_thirdState_submitInvalidAnswer_submitButtonIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Attempt to submit an invalid answer.
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Chicken")
      clickSubmitAnswerButton()

      // The submission button should now still be enabled as empty input error will be displayed
      // if submit button is clicked without choosing an answer.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_thirdState_invalidAnswer_updated_submitAnswerIsEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      // Attempt to submit an invalid answer.
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Chicken")
      clickSubmitAnswerButton()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")

      // The submit button should be re-enabled since the item selected again.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_loadExp_firstState_previousAndNextButtonIsNotDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      onView(withId(R.id.previous_state_navigation_button)).check(matches(not(isDisplayed())))
      onView(withId(R.id.next_state_navigation_button)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_submitWithoutArranging_showsErrorMessage() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickSubmitAnswerButton()
      onView(withId(R.id.drag_drop_interaction_error))
        .check(
          matches(
            withText(
              R.string.drag_and_drop_interaction_empty_input
            )
          )
        )
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_withGrouping_submitWithoutArranging_showsErrorMessage_dragItem_errorMessageIsReset() { // ktlint-disable max-line-length
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Drag and drop interaction with grouping.
      // Submit answer without any changes.
      clickSubmitAnswerButton()
      // Empty input error is displayed.
      onView(withId(R.id.drag_drop_interaction_error))
        .check(
          matches(
            isDisplayed()
          )
        )
      // Submit button is disabled due to the error.
      verifySubmitAnswerButtonIsDisabled()
      // Drag and rearrange an item.
      dragAndDropItem(fromPosition = 0, toPosition = 1)
      // Empty input error is reset.
      onView(withId(R.id.drag_drop_interaction_error))
        .check(
          matches(
            not(isDisplayed())
          )
        )
      // Submit button is enabled back.
      verifySubmitAnswerButtonIsEnabled()
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_groupingItemsEnablesSubmitButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickSubmitAnswerButton()
      verifySubmitAnswerButtonIsDisabled()
      mergeDragAndDropItems(position = 0)
      verifySubmitAnswerButtonIsEnabled()
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      dragAndDropItem(fromPosition = 0, toPosition = 1)
      rotateToLandscape()
      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText(containsString("a camera at the store"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_mergeItems_dragAndDrop_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      mergeDragAndDropItems(position = 0)
      dragAndDropItem(fromPosition = 0, toPosition = 2)
      rotateToLandscape()
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 2,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(2)))
      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 2,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText(containsString("a camera at the store"))))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_submitTimeError_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
      clickSubmitAnswerButton()
      rotateToLandscape()
      onView(withId(R.id.drag_drop_interaction_error)).check(
        matches(withText(R.string.drag_and_drop_interaction_empty_input))
      )
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      mergeDragAndDropItems(position = 0)
      rotateToLandscape()
      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(2)))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_withoutGrouping_submitWithoutArranging_showsErrorMessage_dragItem_errorMessageIsReset() { // ktlint-disable max-line-length
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()

      // Drag and drop interaction without grouping.
      // Ninth state: Drag Drop Sort. Correct answer: Move 1st item to 4th position.
      // Submit answer without any changes.
      clickSubmitAnswerButton()
      // Empty input error is displayed.
      onView(withId(R.id.drag_drop_interaction_error))
        .check(
          matches(
            isDisplayed()
          )
        )
      // Submit button is disabled due to the error.
      verifySubmitAnswerButtonIsDisabled()
      // Drag and rearrange an item.
      dragAndDropItem(fromPosition = 0, toPosition = 1)
      // Empty input error is reset.
      onView(withId(R.id.drag_drop_interaction_error))
        .check(
          matches(
            not(isDisplayed())
          )
        )
      // Submit button is enabled back.
      verifySubmitAnswerButtonIsEnabled()
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_worksCorrectly() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(2)))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_invalidAnswer_correctItemCount() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_recycler_view)).check(matches(hasChildCount(3)))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.submitted_answer_recycler_view,
          position = 0,
          targetViewId = R.id.submitted_html_answer_recycler_view
        )
      ).check(matches(hasChildCount(2)))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_wrongAnswer_contentDescriptionIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_recycler_view_container)).check(
        matches(
          withContentDescription(
            context.getString(R.string.incorrect_submitted_answer)
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_correctAnswer_contentDescriptionIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()

      // Drag and drop interaction without grouping.
      // Ninth state: Drag Drop Sort. Correct answer: Move 1st item to 4th position.
      dragAndDropItem(fromPosition = 0, toPosition = 3)
      clickSubmitAnswerButton()
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_recycler_view_container)).check(
        matches(
          withContentDescription(
            context.getString(R.string.correct_submitted_answer)
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_wrongAnswer_retainsLatestState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()

      // Drag and drop interaction without grouping.
      // Ninth state: Drag Drop Sort. Wrong answer: Move 1st item to 2nd position.
      dragAndDropItem(fromPosition = 0, toPosition = 1)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("3/5")))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 1,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("0.35")))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_wrongAnswer_unArrangedRetainState_causeSubmitTimeError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()

      // Drag and drop interaction without grouping.
      // Ninth state: Drag Drop Sort. Wrong answer: Move 1st item to 2nd position.
      dragAndDropItem(fromPosition = 0, toPosition = 1)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("3/5")))
      clickSubmitAnswerButton()

      onView(withId(R.id.drag_drop_interaction_error)).check(
        matches(withText(R.string.drag_and_drop_interaction_empty_input))
      )
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_wrongAnswer_retainsLatestStateCount() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(withId(R.id.drag_drop_interaction_recycler_view)).check(matches(hasChildCount(3)))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(2)))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_wrongAnswer_retainsLatestStateText() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_item_recyclerview,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("a camera at the store")))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_item_recyclerview,
          position = 1,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("I bought")))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeUnlinkFirstTwoItems_wrongAnswer_retainsLatestState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      unlinkDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(withId(R.id.drag_drop_interaction_recycler_view)).check(matches(hasChildCount(4)))
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(1)))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_mergeItems_dragItem_wrongAnswer_retainsLatestState() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      dragAndDropItem(fromPosition = 0, toPosition = 2)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 2,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("a camera at the store")))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeItems_unArrangedRetainState_causeSubmitTimeError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      clickSubmitAnswerButton()

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_item_recyclerview,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("a camera at the store")))
      clickSubmitAnswerButton()

      onView(withId(R.id.drag_drop_interaction_error)).check(
        matches(withText(R.string.drag_and_drop_interaction_empty_input))
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_dragItem_worksCorrectly() {
    // Note to self: current setup allows the user to drag the view without issues (now that
    // event interception isn't a problem), however the view is going partly offscreen which
    // is triggering an infinite animation loop in ItemTouchHelper).
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      dragAndDropItem(fromPosition = 0, toPosition = 2)

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 2,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText("a camera at the store")))
    }
  }

  @Test
  fun testStateFragment_loadDragDropExp_mergeFirstTwoItems_unlinkFirstItem_worksCorrectly() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      mergeDragAndDropItems(position = 0)
      unlinkDragAndDropItems(position = 0)

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_interaction_recycler_view,
          position = 0,
          targetViewId = R.id.drag_drop_item_recyclerview
        )
      ).check(matches(hasChildCount(1)))
    }
  }

  @Test
  fun testStateFragment_loadImageRegion_clickRegion6_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()
      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      rotateToLandscape()
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Saturn"))
        )
      )
    }
  }

  @Test
  fun testStateFragment_loadImageRegion_submitTimeError_retainStateOnConfigurationChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
      clickSubmitAnswerButton()
      rotateToLandscape()
      onView(withId(R.id.image_input_error)).check(
        matches(withText(R.string.image_error_empty_input))
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickRegion6_submitButtonEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickRegion6_clickSubmit_receivesCorrectFeedback() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      clickSubmitAnswerButton()

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Saturn"))
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_submitButtonDisabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      scrollToViewType(SUBMIT_ANSWER_BUTTON)

      onView(withId(R.id.submit_answer_button)).check(matches(not(isEnabled())))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_defaultRegionClick_defRegionClicked_submitButtonDisabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.1f, pointY = 0.5f)

      verifySubmitAnswerButtonIsDisabled()
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickedRegion6_region6Clicked_submitButtonEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickedRegion6_region6Clicked_correctFeedback() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      clickSubmitAnswerButton()

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Saturn"))
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickedRegion6_region6Clicked_correctAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withText("Clicks on Saturn")
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickedRegion6_region6Clicked_continueButtonIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      clickSubmitAnswerButton()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1611): Enable for Robolectric.
  @Ignore("Flaky test") // TODO(#3171): Fix ImageRegion failing test cases.
  fun testStateFragment_loadImageRegion_clickRegion6_clickedRegion5_clickRegion5_correctFeedback() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_13, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      waitForImageViewInteractionToFullyLoad()

      clickImageRegion(pointX = 0.5f, pointY = 0.5f)
      clickImageRegion(pointX = 0.2f, pointY = 0.5f)
      clickSubmitAnswerButton()

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Jupiter"))
        )
      )
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfiguration_firstState_prevAndNextButtonIsNotDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      rotateToLandscape()

      onView(withId(R.id.previous_state_navigation_button)).check(matches(not(isDisplayed())))
      onView(withId(R.id.next_state_navigation_button)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_loadExp_submitAnswer_clickContinueButton_previousButtonIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      clickContinueInteractionButton()

      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfig_submitAnswer_clickContinue_prevButtonIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()

      clickContinueInteractionButton()

      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_submitAnswer_clickContinueThenPrevious_onlyNextButtonIsShown() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      clickPreviousNavigationButton()

      // Since we navigated back to the first state, only the next navigation button is visible.
      scrollToViewType(NEXT_NAVIGATION_BUTTON)
      onView(withId(R.id.previous_state_navigation_button)).check(matches(not(isDisplayed())))
      onView(withId(R.id.next_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_changeConfig_submit_clickContinueThenPrev_onlyNextButtonShown() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()

      clickPreviousNavigationButton()

      // Since we navigated back to the first state, only the next navigation button is visible.
      scrollToViewType(NEXT_NAVIGATION_BUTTON)
      onView(withId(R.id.previous_state_navigation_button)).check(matches(not(isDisplayed())))
      onView(withId(R.id.next_state_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_loadExp_submitAnswer_clickContinueThenPrevThenNext_prevAndSubmitShown() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      clickContinueInteractionButton()

      clickPreviousNavigationButton()
      clickNextNavigationButton()

      // Navigating back to the second state should show the previous & submit buttons, but not the
      // next button.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
      onView(withId(R.id.submit_answer_button)).check(matches(isDisplayed()))
      onView(withId(R.id.next_state_navigation_button)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_loadExp_land_submit_clickContinueThenPrevThenNext_prevAndSubmitShown() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      clickContinueInteractionButton()

      clickPreviousNavigationButton()
      clickNextNavigationButton()

      // Navigating back to the second state should show the previous & submit buttons, but not the
      // next button.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.previous_state_navigation_button)).check(matches(isDisplayed()))
      onView(withId(R.id.submit_answer_button)).check(matches(isDisplayed()))
      onView(withId(R.id.next_state_navigation_button)).check(doesNotExist())
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadExp_continueToEndExploration_hasReturnToTopicButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      // Ninth state: end exploration.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadExp_changeConfiguration_continueToEnd_hasReturnToTopicButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()

      playThroughPrototypeExploration()

      // Ninth state: end exploration.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadExp_continueToEndExploration_clickReturnToTopic_destroysActivity() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeExploration()

      clickReturnToTopicButton()

      // Due to the exploration activity finishing, the play button should be visible again.
      onView(withId(R.id.play_test_exploration_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadExp_changeConfig_continueToEnd_clickReturnToTopic_destroysActivity() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      rotateToLandscape()
      playThroughPrototypeExploration()

      clickReturnToTopicButton()

      // Due to the exploration activity finishing, the play button should be visible again.
      onView(withId(R.id.play_test_exploration_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testContentCard_forPrototypeExploration_withCustomOppiaTags_displaysParsedHtml() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      scrollToViewType(CONTENT)

      verifyContentContains("Test exploration with interactions.")
    }
  }

  @Test
  fun testContentCard_forPrototypeExploration_changeConfig_withCustomTags_displaysParsedHtml() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      scrollToViewType(CONTENT)

      verifyContentContains("Test exploration with interactions.")
    }
  }

  @Test
  fun testStateFragment_inputRatio_correctAnswerSubmitted_correctAnswerIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()

      typeRatioExpression("4:5")
      clickSubmitAnswerButton()

      onView(withId(R.id.submitted_answer_text_view))
        .check(matches(withContentDescription("Correct submitted answer: 4 to 5")))
    }
  }

  @Test
  fun testStateFragment_forHintsAndSolution_incorrectInputTwice_hintBulbContainerIsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Entering incorrect answer twice.
      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(FRACTION_INPUT_INTERACTION)
      typeFractionText("1/2")
      clickSubmitAnswerButton()

      onView(withId(R.id.hints_and_solution_fragment_container)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_forHintsAndSolution_activeTextInput_hintTriggered_keyboardRemainsVisible() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Click in the fraction text input field to start entering an answer.
      scrollToViewType(FRACTION_INPUT_INTERACTION)
      onView(withId(R.id.fraction_input_interaction_view)).perform(click(), replaceText("1/2"))

      // Verify that the input field has focus (soft keyboard is shown).
      onView(withId(R.id.fraction_input_interaction_view)).check(matches(hasFocus()))

      // Advance coroutine dispatchers by 60 seconds (the initial hint idle period) to trigger the
      // hint.
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      // Verify that the hint is triggered. Effective visibility is checked because the hint
      // container sits behind the open keyboard and does not satisfy isDisplayed().
      onView(withId(R.id.hints_and_solution_fragment_container))
        .check(matches(withEffectiveVisibility(VISIBLE)))

      // Verify that the input field still has focus (soft keyboard remains visible).
      onView(withId(R.id.fraction_input_interaction_view)).check(matches(hasFocus()))
    }
  }

  @Test
  fun testStateFragment_forMisconception_showsLinkTextForConceptCard() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // This answer is incorrect and a detected misconception.
      typeFractionText("3/2")
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)

      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Take a look at the short refresher lesson"))
        )
      )
    }
  }

  @Test
  fun testStateFragment_landscape_forMisconception_showsLinkTextForConceptCard() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      rotateToLandscape()
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // This answer is incorrect and a detected misconception.
      typeFractionText("3/2")
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)

      onView(withId(R.id.feedback_text_view)).check(
        matches(
          withText(containsString("Take a look at the short refresher lesson"))
        )
      )
    }
  }

  @Test
  fun testStateFragment_forMisconception_clickLinkText_opensConceptCard() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      typeFractionText("3/2") // Misconception.
      clickSubmitAnswerButton()

      onView(withId(R.id.feedback_text_view)).perform(openClickableSpan("refresher lesson"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_heading_text))
        .inRoot(isDialog())
        .check(matches(withText(containsString("Identify the numerator and denominator"))))
    }
  }

  @Test
  fun testStateFragment_landscape_forMisconception_clickLinkText_opensConceptCard() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      rotateToLandscape()
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      typeFractionText("3/2") // Misconception.
      clickSubmitAnswerButton()

      onView(withId(R.id.feedback_text_view)).perform(openClickableSpan("refresher lesson"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_heading_text))
        .inRoot(isDialog())
        .check(matches(withText(containsString("Identify the numerator and denominator"))))
    }
  }

  @Test
  fun testStateFragment_clickLinkText_opensConceptCard_selectNavigationUp_conceptCardCloses() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      typeFractionText("3/2") // Misconception.
      clickSubmitAnswerButton()

      onView(withId(R.id.feedback_text_view)).perform(openClickableSpan("refresher lesson"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_heading_text))
        .inRoot(isDialog())
        .check(matches(withText(containsString("Identify the numerator and denominator"))))

      onView(withContentDescription(R.string.navigate_up)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.concept_card_toolbar)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_landscape_clickLinkText_opensConceptCard_selectNavigationUp_conceptCardCloses() { // ktlint-disable max-line-length
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      rotateToLandscape()
      startPlayingExploration()
      selectMultipleChoiceOption(
        optionPosition = 3,
        expectedOptionText = "No, because, in a fraction, the pieces must be the same size."
      )
      clickSubmitAnswerButton()
      clickContinueNavigationButton()
      typeFractionText("3/2") // Misconception.
      clickSubmitAnswerButton()

      onView(withId(R.id.feedback_text_view)).perform(openClickableSpan("refresher lesson"))
      testCoroutineDispatchers.runCurrent()

      onView(withText("Concept Card")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(R.id.concept_card_heading_text))
        .inRoot(isDialog())
        .check(matches(withText(containsString("Identify the numerator and denominator"))))

      onView(withContentDescription(R.string.navigate_up)).perform(click())

      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.concept_card_toolbar)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_interactions_initialStateIsContinueInteraction() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Verify that the initial state is the continue interaction.
      verifyViewTypeIsPresent(CONTINUE_INTERACTION)
      verifyContentContains("Test exploration with interactions")
    }
  }

  @Test
  fun testStateFragment_interactions_continueInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Continue interaction.
      playThroughPrototypeState1()

      // Verify that the user is now on the second state.
      verifyViewTypeIsPresent(FRACTION_INPUT_INTERACTION)
      verifyContentContains("What fraction represents half of something?")
    }
  }

  @Test
  fun testStateFragment_interactions_fractionInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      // Fraction interaction.
      playThroughPrototypeState2()

      // Verify that the user is now on the third state.
      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      verifyContentContains("Which bird can sustain flight for long periods of time?")
    }
  }

  @Test
  fun testStateFragment_interactions_multipleChoiceInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Multiple choice interaction.
      playThroughPrototypeState3()

      // Verify that the user is now on the fourth state.
      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      verifyContentContains("What color does the 'G' in 'RGB' correspond to?")
    }
  }

  @Test
  fun testStateFragment_interactions_radioItemSelection_hasCorrectAccessibilityAttributes() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Verify that the attributes required for correct accessibility support are present.
      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      verifyAccessibilityForItemSelection(
        position = 0,
        targetViewId = R.id.multiple_choice_radio_button
      )
    }
  }

  @Test
  fun testStateFragment_interactions_radioItemSelection_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()

      // Single selection item selection.
      playThroughPrototypeState4()

      // Verify that the user is now on the fifth state.
      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      verifyContentContains("What are the primary colors of light?")
    }
  }

  @Test
  fun testStateFragment_interactions_checkboxItemSelection_hasCorrectAccessibilityAttributes() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      // Verify that the attributes required for correct accessibility support are present.
      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      verifyAccessibilityForItemSelection(position = 1, targetViewId = R.id.item_selection_checkbox)
    }
  }

  @Test
  fun testStateFragment_interactions_checkboxItemSelection_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      // Multi-selection item selection.
      playThroughPrototypeState5()

      // Verify that the user is now on the sixth state.
      verifyViewTypeIsPresent(NUMERIC_INPUT_INTERACTION)
      verifyContentContains("What is 11 times 11?")
    }
  }

  @Test
  fun testStateFragment_interactions_checkboxItemSelection_selectsOffscreenAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      // Constrain the lesson viewport after reaching the checkbox question.
      scenario.onActivity { activity ->
        val lessonList = activity.findViewById<RecyclerView>(R.id.state_recycler_view)
        lessonList.layoutParams = lessonList.layoutParams.apply {
          height = (120 * lessonList.resources.displayMetrics.density).toInt()
        }
      }
      scrollToViewType(SELECTION_INTERACTION)
      val checkbox = atPositionOnView(
        recyclerViewMatcher = selectionAnswerList(),
        position = 5,
        targetViewId = R.id.item_selection_checkbox
      )
      onView(checkbox).check { view, _ ->
        assertThat(view != null && isDisplayingAtLeast(90).matches(view)).isFalse()
      }

      selectItemSelectionCheckbox(optionPosition = 5, expectedOptionText = "Purple")

      // Selecting an answer can relayout the lesson and move the checkbox outside the viewport.
      scrollToViewType(SELECTION_INTERACTION)
      onView(selectionAnswerList()).perform(scrollToNestedPosition(5, R.id.item_selection_checkbox))
      onView(checkbox).check(matches(isChecked()))
    }
  }

  @Test
  fun testStateFragment_interactions_numericInputInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()

      // Numeric input interaction.
      playThroughPrototypeState6()

      // Verify that the user is now on the seventh state.
      verifyViewTypeIsPresent(RATIO_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("The ratio of the two numbers is:")
    }
  }

  @Test
  fun testStateFragment_interactions_numericInputInteraction_hasCorrectHint() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      // Multi-selection item selection.
      playThroughPrototypeState5()

      // Verify that the user is now on the sixth state.
      verifyViewTypeIsPresent(NUMERIC_INPUT_INTERACTION)
      verifyHint(context.resources.getString(R.string.numeric_input_hint))
    }
  }

  @Test
  fun testStateFragment_interactions_ratioInputInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()

      // Ratio input interaction.
      playThroughPrototypeState7()

      // Verify that the user is now on the eighth state.
      verifyViewTypeIsPresent(TEXT_INPUT_INTERACTION)
      verifyContentContains("In which language does Oppia mean 'to learn'?")
    }
  }

  @Test
  fun testStateFragment_interactions_textInputInteraction_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()

      // Text input interaction.
      playThroughPrototypeState8()

      // Verify that the user is now on the ninth state.
      verifyViewTypeIsPresent(DRAG_DROP_SORT_INTERACTION)
      verifyContentContains("Sort the following in descending order.")
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_interactions_dragAndDropNoGrouping_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()

      // Drag and drop interaction without grouping.
      playThroughPrototypeState9()

      // Verify that the user is now on the tenth state.
      verifyViewTypeIsPresent(DRAG_DROP_SORT_INTERACTION)
      verifyContentContains("putting equal items in the same position")
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_interactions_dragAndDropWithGrouping_canSuccessfullySubmitAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      playThroughPrototypeState9()

      // Drag and drop interaction with grouping.
      playThroughPrototypeState10()

      // Verify that the user is now on the eleventh and final state.
      verifyViewTypeIsPresent(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
    }
  }

  @Test
  fun testStateFragment_fractionInput_textViewHasTextInputType() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()

      // Play to state 2 to access the fraction input interaction.
      playThroughPrototypeState1()

      // Verify that fraction input uses the standard text software keyboard.
      scenario.onActivity { activity ->
        val textView: TextView = activity.findViewById(R.id.fraction_input_interaction_view)
        assertThat(textView.inputType)
          .isEqualTo(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
      }
    }
  }

  @Test
  fun testStateFragment_ratioInput_textViewHasTextInputType() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()

      // Play to state 7 to access the ratio input interaction.
      playThroughPrototypeState6()

      // Verify that ratio input uses the standard text software keyboard.
      scenario.onActivity { activity ->
        val textView: TextView = activity.findViewById(R.id.ratio_input_interaction_view)
        assertThat(textView.inputType)
          .isEqualTo(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
      }
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testStateFragment_loadExp_saveProg_continueToEndExp_clickReturnToTopic_partialProgDeleted() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeExploration()

      clickReturnToTopicButton()
    }
    explorationCheckpointTestHelper.verifyExplorationProgressIsDeleted(
      profileId, TEST_EXPLORATION_ID_2
    )
  }

  // TODO(#503): Add versions of the following multi-language & localization tests for questions.

  /* Multi-language & localization tests. */

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_englishContentLang_content_isInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      verifyContentContains("Test exploration with interactions")
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabicContentLang_content_isInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      verifyContentContains("التفاعلات")
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabicContentLang_thenEnglish_content_isInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // The content should be updated to be back in English after the switch.
      verifyContentContains("Test exploration with interactions")
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_continueInteraction_buttonIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      onView(withId(R.id.continue_interaction_button)).check(matches(withText("Start exploring")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_continueInteraction_buttonIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      // The button label is translated using the exploration's written translations.
      onView(withId(R.id.continue_interaction_button))
        .check(matches(withText("ابدأ الاستكشاف")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_defaultContinueInteraction_buttonShowsDefaultText() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(FRACTIONS_EXPLORATION_ID_0, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // The fractions exploration starts with a Continue interaction that has no custom buttonText
      // (old-style). The button should display the default "Continue" text from app resources.
      scrollToViewType(CONTINUE_INTERACTION)
      onView(withId(R.id.continue_interaction_button))
        .check(matches(withText(R.string.state_continue_button)))
    }
  }

  @Test
  @DefineAppLanguageLocaleContext(
    oppiaLanguageEnumId = ARABIC_VALUE,
    appStringIetfTag = "ar",
    appStringAndroidLanguageId = "ar"
  )
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_arabicAppLang_defaultContinueInteraction_buttonShowsTranslatedDefault() {
    setUpTestWithLanguageSwitchingFeatureOff()
    forceDefaultLocale(
      Locale.Builder()
        .setLanguage("ar")
        .setRegion("EG")
        .build()
    )
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(FRACTIONS_EXPLORATION_ID_0, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // The fractions exploration starts with a Continue interaction that has no custom buttonText.
      // With Arabic app language, the button should display the Arabic translation of the default
      // "Continue" text from the app's string resources.
      scrollToViewType(CONTINUE_INTERACTION)
      onView(withId(R.id.continue_interaction_button))
        .check(matches(withText("استمرار")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_fractionInput_placeholderIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeState1()

      onView(withId(R.id.fraction_input_interaction_view))
        .check(matches(withHint("Input a fraction.")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_fractionInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      typeFractionText("2 1/2")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("2 1/2")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_fractionInput_placeholderIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeState1()

      onView(withId(R.id.fraction_input_interaction_view)).check(matches(withHint("إدخال الكسر.")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_fractionInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      typeFractionText("2 1/2")
      clickSubmitAnswerButton()

      // The answer stays the same--the selected language doesn't change how fractions are
      // represented.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("2 1/2")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_englishContentLang_feedback_isInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)

      onView(withId(R.id.feedback_text_view)).check(matches(withText(containsString("Correct!"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabicContentLang_feedback_isInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)

      // The feedback should be in Arabic since the content language is set to that.
      onView(withId(R.id.feedback_text_view)).check(matches(withText(containsString("صحيح!"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabicContentLang_thenEnglish_feedback_isInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      typeFractionText("1/2")
      clickSubmitAnswerButton()

      updateContentLanguage(profileId, OppiaLanguage.ARABIC)
      scrollToViewType(FEEDBACK)

      // The feedback should be in Arabic since the content language was just changed.
      onView(withId(R.id.feedback_text_view)).check(matches(withText(containsString("صحيح!"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_multipleChoice_optionsAreInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      playThroughPrototypeState2()
      scrollToViewType(SELECTION_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_content_text_view
        )
      ).check(matches(withText(containsString("Eagle"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_multipleChoice_submittedAnswer_answerIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()

      // Verify selected options in Multiple choice submitted answer.
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Eagle",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_multipleChoice_optionsAreInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      playThroughPrototypeState2()
      scrollToViewType(SELECTION_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_content_text_view
        )
      ).check(matches(withText(containsString("النسر"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_multipleChoice_submittedAnswer_answerIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "النسر")
      clickSubmitAnswerButton()

      // Verify selected options in Multiple choice submitted answer.
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "النسر",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_multipleChoice_submittedAnswer_switchToEnglish_answerIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "النسر")
      clickSubmitAnswerButton()

      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // The answer should switch to English.
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Eagle",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_itemSelection_optionsAreInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      scrollToViewType(SELECTION_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.item_selection_contents_text_view
        )
      ).check(matches(withText(containsString("Red"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_itemSelection_submittedAnswer_answerIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      scrollToViewType(SELECTION_INTERACTION)

      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      clickSubmitAnswerButton()

      // Verify selected options in Multiple choice submitted answer.
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Green",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_itemSelection_optionsAreInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      scrollToViewType(SELECTION_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 0,
          targetViewId = R.id.item_selection_contents_text_view
        )
      ).check(matches(withText(containsString("أحمر"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_itemSelection_submittedAnswer_answerIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)
      scrollToViewType(SELECTION_INTERACTION)

      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "أخضر")
      clickSubmitAnswerButton()

      // Verify selected options in Multiple choice submitted answer.
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "أخضر",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_itemSelection_submittedAnswer_switchToEnglish_answerIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)
      scrollToViewType(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "أخضر")
      clickSubmitAnswerButton()

      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // The answer should switch to English.
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Green",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_numericInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      typeNumericInput("121")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("121")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_numericInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      typeNumericInput("121")
      clickSubmitAnswerButton()

      // Arabic doesn't change the display answer for numeric input.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("121")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_ratioInput_placeholderIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      onView(withId(R.id.ratio_input_interaction_view))
        .check(matches(withHint(containsString("Enter in format of"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_ratioInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      typeRatioExpression("4:5")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("4:5")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_ratioInput_placeholderIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      onView(withId(R.id.ratio_input_interaction_view))
        .check(matches(withHint(containsString("بتنسيق"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_ratioInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      typeRatioExpression("4:5")
      clickSubmitAnswerButton()

      // Arabic shouldn't change how ratio answers are displayed.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("4:5")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_textInput_placeholderIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      onView(withId(R.id.text_input_interaction_view))
        .check(matches(withHint(containsString("Enter a language"))))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_textInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      typeTextInput("finnish")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("finnish")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_textInput_placeholderIsInArabic() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      onView(withId(R.id.text_input_interaction_view))
        .check(matches(withHint(containsString("أدخل لغة"))))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_textInput_submitAnswer_answerMatchesSubmission() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)

      typeTextInput("الفنلندية")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("الفنلندية")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_arabic_textInput_submitAnswer_switchToEnglish_answerDoesNotChange() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      updateContentLanguage(profileId, OppiaLanguage.ARABIC)
      typeTextInput("الفنلندية")
      clickSubmitAnswerButton()

      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // Text answers should stay exactly as inputted, even if the content language changes.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("الفنلندية")))
    }
  }

  @Test
  @RunOn(TestPlatform.ROBOLECTRIC) // TODO(#3858): Enable for Espresso.
  fun testStateFragment_english_dragAndDrop_optionsAreInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_item_recyclerview,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText(containsString("0.35"))))
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_english_dragAndDrop_submittedAnswer_answerIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      dragAndDropItem(fromPosition = 0, toPosition = 3)
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.submitted_answer_recycler_view,
          position = 3,
          targetViewId = R.id.submitted_answer_content_text_view
        )
      ).check(matches(withText("0.35")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_portuguese_dragAndDrop_optionsAreInPortuguese() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      updateContentLanguage(profileId, OppiaLanguage.BRAZILIAN_PORTUGUESE)

      scrollToViewType(DRAG_DROP_SORT_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.drag_drop_item_recyclerview,
          position = 0,
          targetViewId = R.id.drag_drop_content_text_view
        )
      ).check(matches(withText(containsString("0,35"))))
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_portuguese_dragAndDrop_submittedAnswer_answerIsInPortuguese() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      updateContentLanguage(profileId, OppiaLanguage.BRAZILIAN_PORTUGUESE)

      dragAndDropItem(fromPosition = 0, toPosition = 3)
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.submitted_answer_recycler_view,
          position = 3,
          targetViewId = R.id.submitted_answer_content_text_view
        )
      ).check(matches(withText("0,35")))
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_portuguese_dragAndDrop_submittedAnswer_switchToEnglish_answerIsInPt() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      playThroughPrototypeState5()
      playThroughPrototypeState6()
      playThroughPrototypeState7()
      playThroughPrototypeState8()
      updateContentLanguage(profileId, OppiaLanguage.BRAZILIAN_PORTUGUESE)
      dragAndDropItem(fromPosition = 0, toPosition = 3)
      clickSubmitAnswerButton()

      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // The answer should stay in Portuguese even after switching to English.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(
        atPositionOnView(
          recyclerViewId = R.id.submitted_answer_recycler_view,
          position = 3,
          targetViewId = R.id.submitted_answer_content_text_view
        )
      ).check(matches(withText("0,35")))
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_playWholeLesson_inArabic_hasReturnToTopicButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      playThroughPrototypeExplorationInArabic()

      // Ninth state: end exploration.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_studyOff_inEnglish_doesNotHaveSwitchToSwahiliButton() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Verify that the "switch to Swahili" button is gone since the study is off.
      onView(withId(R.id.quick_switch_exploration_language_button_container))
        .check(matches(withEffectiveVisibility(GONE)))
    }
  }

  @Test
  fun testStateFragment_studyOn_inEnglish_lessonWithoutSwahili_doesNotHaveSwitchToSwahiliButton() {
    setUpTestWithLanguageSwitchingFeatureOn()
    launchForExploration(FRACTIONS_EXPLORATION_ID_1, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Verify that the "switch to Swahili" button is gone since the loaded exploration doesn't
      // have Swahili translations.
      onView(withId(R.id.quick_switch_exploration_language_button_container))
        .check(matches(withEffectiveVisibility(GONE)))
    }
  }

  @Test
  fun testStateFragment_studyOn_inEnglish_notEnabledForProfile_doesNotHaveSwitchToSwahiliButton() {
    setUpTestWithLanguageSwitchingFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Verify that the "switch to Swahili" button is gone since the profile hasn't been allowed to
      // switch languages quickly in-lesson.
      onView(withId(R.id.quick_switch_exploration_language_button_container))
        .check(matches(withEffectiveVisibility(GONE)))
    }
  }

  @Test
  fun testStateFragment_studyOn_enabledForProfile_inEnglish_hasSwitchToSwahiliButton() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Verify that the "switch to Swahili" button is visible since the study is on & there are
      // Swahili translations in the loaded exploration.
      onView(withId(R.id.quick_switch_exploration_language_button_container))
        .check(matches(isDisplayed()))
      onView(withId(R.id.quick_switch_exploration_language_button))
        .check(matches(withText("Badilisha lugha hadi Kiswahili")))
    }
  }

  @Test
  fun testStateFragment_studyOn_enabledForProfile_inSwahili_hasSwitchToEnglishButton() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    updateContentLanguage(profileId, OppiaLanguage.SWAHILI)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // The button should allow switching back to English if Swahili is already loaded.
      onView(withId(R.id.quick_switch_exploration_language_button_container))
        .check(matches(isDisplayed()))
      onView(withId(R.id.quick_switch_exploration_language_button))
        .check(matches(withText("Switch lesson to English")))
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_inEnglish_clickSwitchToSwahili_contentIsInSwahili() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Switching the language to Swahili should result in both the button & text being updated.
      onView(withId(R.id.quick_switch_exploration_language_button))
        .check(matches(withText("Switch lesson to English")))
      verifyContentContains("Ni sehemu gani inayowakilisha nusu ya kitu?")
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_inSwahili_clickSwitchToEnglish_contentIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    updateContentLanguage(profileId, OppiaLanguage.SWAHILI)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Switching the language to English should result in both the button & text being updated.
      onView(withId(R.id.quick_switch_exploration_language_button))
        .check(matches(withText("Badilisha lugha hadi Kiswahili")))
      verifyContentContains("What fraction represents half of something?")
    }
  }

  // TODO(#1612): Enable for Robolectric.
  @Test
  @RunOn(TestPlatform.ESPRESSO)
  fun testStateFragment_inEnglish_clickSwitchToSwahili_thenBackToEnglish_contentIsInEnglish() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Switch to Swahili, then back to English.
      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()
      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Switching from English to Swahili, then back, should result in content being in English.
      onView(withId(R.id.quick_switch_exploration_language_button))
        .check(matches(withText("Badilisha lugha hadi Kiswahili")))
      verifyContentContains("What fraction represents half of something?")
    }
  }

  @Test
  fun testStateFragment_inEnglish_clickSwitchToSwahili_logsSwitchLanguageEvent() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Switch to Swahili.
      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Verify that the "switch language" event was logged, and with the correct values.
      val event = fakeAnalyticsEventLogger.getMostRecentEvent()
      assertThat(event).hasSwitchInLessonLanguageContextThat {
        hasSwitchFromLanguageThat().isEqualTo(OppiaLanguage.ENGLISH)
        hasSwitchToLanguageThat().isEqualTo(OppiaLanguage.SWAHILI)
      }
    }
  }

  @Test
  fun testStateFragment_inSwahili_clickSwitchToEnglish_logsSwitchLanguageEvent() {
    setUpTestWithLanguageSwitchingFeatureOn()
    enableInLessonLanguageSwitching()
    updateContentLanguage(profileId, OppiaLanguage.SWAHILI)
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Switch to English.
      onView(withId(R.id.quick_switch_exploration_language_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      // Verify that the "switch language" event was logged, and with the correct values.
      val event = fakeAnalyticsEventLogger.getMostRecentEvent()
      assertThat(event).hasSwitchInLessonLanguageContextThat {
        hasSwitchFromLanguageThat().isEqualTo(OppiaLanguage.SWAHILI)
        hasSwitchToLanguageThat().isEqualTo(OppiaLanguage.ENGLISH)
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesExactly_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1+2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the second state.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesExactly_diffOrder_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("2+1")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("no reordering allowed")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesExactly_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1+1+1")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("no reordering allowed")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesExactly_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1+3")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("no reordering allowed")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesUpTo_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("1+2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the third state.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesUpTo_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("2+1")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the third state since reordering is allowed in this
      // interaction.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesUpTo_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("1+1+1")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_matchesUpTo_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("1+3")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_equivalence_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState2()

      typeNumericExpression("1+2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the fourth state.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_equivalence_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState2()

      typeNumericExpression("2+1")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the fourth state since reordering is allowed in this
      // interaction.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_equivalence_diffElems_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState2()

      typeNumericExpression("1+1+1")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the fourth state since equivalence is checked (meaning
      // different expressions will match if they evaluate to the same value).
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_equivalence_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState2()

      typeNumericExpression("1+3")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(NUMERIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_answerWithDivideByZero_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1/0")
      clickSubmitAnswerButton()

      verifyMathInteractionHasError("Dividing by zero is invalid. Please revise your answer.")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_answerWithVariable_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1+x")
      clickSubmitAnswerButton()

      // Numeric expressions cannot contain variables.
      verifyMathInteractionHasError(
        "It looks like you have entered some variables. Please make sure that your answer" +
          " contains numbers only and remove any variables from your answer."
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_validAns_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("2*3/4")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("2 \\times 3 \\div 4")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_validAns_divAsFrac_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()

      typeNumericExpression("2*3/4")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX. Note that this
        // state treats division as a fraction.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("\\frac{2 \\times 3}{4}")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_validAns_english_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("1/2*2")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(withContentDescription("Incorrect submitted answer: 1 divided by 2 times 2"))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_numericExp_validAns_divAsFrac_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      typeNumericExpression("1/2*2")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view))
        .check(matches(withContentDescription("Incorrect submitted answer: one half times 2")))
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_mathInteractions_numericExp_validAns_arabic_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughMathInteractionExplorationState1()

      typeNumericExpression("1/2*2")
      clickSubmitAnswerButton()

      // The raw expression is used as the content description if the current written language is
      // unsupported.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view))
        .check(matches(withContentDescription("Incorrect submitted answer: 1/2*2")))
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesExactly_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the fifth state.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesExactly_diffOrder_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("-2-x+x^2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesExactly_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("(x+1)(x-2)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesExactly_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("represents the product of")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesUpTo_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the sixth state.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesUpTo_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("-2-x+x^2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the sixth state since reordering is allowed in this
      // interaction.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesUpTo_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("(x+1)(x-2)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_matchesUpTo_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      typeAlgebraicExpression("x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the seventh state.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      typeAlgebraicExpression("-2-x+x^2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the seventh state since reordering is allowed in this
      // interaction.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_diffElems_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      typeAlgebraicExpression("(x+1)(x-2)")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the seventh state since equivalence is checked (meaning
      // different expressions will match if they evaluate to the same value).
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_diffElems_andVals_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      typeAlgebraicExpression("(x+1)(x-1)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect due to one of the nested
      // values being different.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_diffOperations_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      // Even polynomial division can result in the correct answer.
      typeAlgebraicExpression("(x^3+2x^2-5x-6)/(x+3)")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the seventh state since equivalence is checked (meaning
      // different expressions will match if they evaluate to the same value).
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_equivalence_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState5()

      typeAlgebraicExpression("-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_answerWithVariablePower_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("2^x")
      clickSubmitAnswerButton()

      // Variables cannot be in exponent powers.
      verifyMathInteractionHasError(
        "Sorry, variables in exponents are not supported by the app. Please revise your answer."
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_answerWithUnknownVars_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("a^2-a-2")
      clickSubmitAnswerButton()

      // Only the enabled variables can be used.
      verifyMathInteractionHasError("Please use the variables specified in the question and not a.")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_validAns_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("x ^ {2} - x - 2 \\div x")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_validAns_divAsFrac_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX. Note that this
        // state treats division as a fraction.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("x ^ {2} - x - \\frac{2}{x}")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_validAns_english_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withContentDescription(
            "Incorrect submitted answer: x raised to the power of 2 minus x minus 2 divided by x"
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_algExp_validAns_divAsFrac_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState3()

      typeAlgebraicExpression("x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withContentDescription(
            "Incorrect submitted answer: x raised to the power of 2 minus x minus 2 over x"
          )
        )
      )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_mathInteractions_algExp_validAns_arabic_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState4()

      typeAlgebraicExpression("x^2-x-2/x")
      clickSubmitAnswerButton()

      // The raw expression is used as the content description if the current written language is
      // unsupported.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view))
        .check(matches(withContentDescription("Incorrect submitted answer: x^2-x-2/x")))
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesExactly_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the eighth state.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesExactly_flipped_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("x^2-x-2=2y")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect (order around the '='
      // matters for this interaction).
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesExactly_diffOrder_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=-2-x+x^2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesExactly_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("y+y=(x+1)(x-2)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesExactly_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("algebraic equation represents the quantity")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesUpTo_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("2y=x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the ninth state.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesUpTo_flipped_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("x^2-x-2=2y")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect (order around the '='
      // matters for this interaction).
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesUpTo_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("y*2=-2-x+x^2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the ninth state since reordering is allowed in this
      // interaction.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesUpTo_diffElems_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("y+y=(x+1)(x-2)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_matchesUpTo_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("2y=-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("commutative and associative")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_canSubmitCorrectAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("2y=x^2-x-2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_flipped_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("x^2-x-2=2y")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state since reordering around the '=' is allowed
      // in this interaction.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_diffOrder_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("2y=-2-x+x^2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state since reordering is allowed in this
      // interaction.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_diffElems_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("y+y=(x+1)(x-2)")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state since equivalence is checked (meaning
      // different expressions will match if they evaluate to the same value).
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_diffElems_andVals_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("2y=(x+1)(x-1)")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect due to one of the nested
      // values being different.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_diffOperations_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      // Even polynomial division can result in the correct answer.
      typeMathEquation("(y^3+y^3)/(y*y)=(x^3+2x^2-5x-6)/(x+3)")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state since equivalence is checked (meaning
      // different expressions will match if they evaluate to the same value).
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_rearranged_answerIsCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("2y+2+x=x^2")
      clickSubmitAnswerButton()
      clickContinueNavigationButton()

      // Verify that the user is now on the tenth state since elements can even be rearranged around
      // the '='.
      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(
        matches(withText(R.string.state_end_exploration_button))
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_multiple_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("(4/3)(y+1)=(2x^2-2x)/3")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect (the interaction can't
      // verify that the two sides are multiples of each other).
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_equivalence_diffValue_answerIsWrong() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState8()

      typeMathEquation("2y=-x^2-x-2")
      clickSubmitAnswerButton()

      // Verify that the state hasn't changed since the answer is incorrect.
      verifyViewTypeIsPresent(MATH_EQUATION_INPUT_INTERACTION)
      verifyContentContains("any equivalent expression")
      verifySubmitAnswerButtonIsEnabled() // Wrong answers shouldn't disable submit.
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_answerWithDoubleMult_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=x*/x")
      clickSubmitAnswerButton()

      verifyMathInteractionHasError("* and / should be separated by a number or a variable.")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_missingEquals_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("x^2-x-2")
      clickSubmitAnswerButton()

      // Equations must have '=' defined.
      verifyMathInteractionHasError("Your equation is missing an '=' sign.")
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_answerWithUnknownVars_displaysError() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=a^2-b-2")
      clickSubmitAnswerButton()

      // Only the enabled variables can be used.
      verifyMathInteractionHasError(
        "Please use the variables specified in the question and not a, b."
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_validAns_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("2y=x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("2y = x ^ {2} - x - 2 \\div x")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_validAns_divAsFrac_submissionDisplaysLatex() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      scenario.onActivity { activity ->
        val htmlTextView = activity.findViewById<TextView>(R.id.submitted_answer_text_view)
        assertThat(htmlTextView.getSpans<ImageSpan>()).hasSize(1)

        // Verify that an image drawable was loaded and with the correct LaTeX. Note that this
        // state treats division as a fraction.
        val loadedModels = testGlideImageLoader.getLoadedMathDrawables()
        assertThat(loadedModels.count()).isAtLeast(1)
        assertThat(loadedModels.last().rawLatex).contains("2y = x ^ {2} - x - \\frac{2}{x}")
        assertThat(loadedModels.last().useInlineRendering).isFalse()
      }
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_validAns_english_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("2y=x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(
        matches(
          withContentDescription(
            "Incorrect submitted answer: 2 y equals x raised to the power of 2 minus x minus 2" +
              " divided by x"
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_mathInteractions_mathEq_validAns_divAsFrac_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState6()

      typeMathEquation("2y=x^2-x-2/x")
      clickSubmitAnswerButton()

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view))
        .check(
          matches(
            withContentDescription(
              "Incorrect submitted answer: 2 y equals x raised to the power of 2 minus x minus 2" +
                " over x"
            )
          )
        )
    }
  }

  // TODO(#3858): Enable for Espresso.
  @Test
  @RunOn(TestPlatform.ROBOLECTRIC)
  fun testStateFragment_mathInteractions_mathEq_validAns_arabic_submissionHasA11yAnswer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForExploration(TEST_EXPLORATION_ID_5, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playUpThroughMathInteractionExplorationState7()

      typeMathEquation("2y=x^2-x-2/x")
      clickSubmitAnswerButton()

      // The raw expression is used as the content description if the current written language is
      // unsupported.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view))
        .check(matches(withContentDescription("Incorrect submitted answer: 2y=x^2-x-2/x")))
    }
  }

  // TODO(#3171): Implement image region selection tests for English/Arabic to demonstrate that
  //  answers submit normally & with no special behaviors.

  @Test
  fun testStateFragment_clickContinue_returnToState_doesNotHaveFeedbackBox() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      clickPreviousNavigationButton()

      // The continue interaction should not show feedback.
      scrollToViewType(CONTENT)
      onView(withId(R.id.submitted_answer_text_view)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_clickContinue_finishNextState_returnToContinue_doesNotHaveFeedbackBox() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      // Finish the current state, then return back to the previous one.
      typeFractionText("1/2")
      clickSubmitAnswerButton()
      clickPreviousNavigationButton()

      // The continue interaction should not show feedback.
      scrollToViewType(CONTENT)
      onView(withId(R.id.submitted_answer_text_view)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_interactions_noRadioItemSelected_defaultSelectionTextIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("Please select all correct choices.")))
    }
  }

  @Test
  fun testStateFragment_interactions_oneRadioItemSelected_selectionTextIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")

      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("You may select more choices.")))
    }
  }

  @Test
  fun testStateFragment_interactions_twoRadioItemSelected_selectionTextIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")

      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("You may select more choices.")))
    }
  }

  @Test
  fun testStateFragment_interactions_maxRadioItemSelected_selectionTextIsDisplayed() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")

      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("No more than 3 choices may be selected.")))
    }
  }

  @Test
  fun testStateFragment_interactions_maxRadioItemSelected_nonSelectedCheckboxesAreDisabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 4,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 5,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))
    }
  }

  @Test
  fun testStateFragment_interactions_maxItemSelected_deselectingReturnsYouMaySelectMoreChoices() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")

      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("You may select more choices.")))
    }
  }

  @Test
  fun testStateFragment_interactions_someItemSelected_deselectingReturnsPleaseSelectAllCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")

      onView(withId(R.id.selection_interaction_textview))
        .check(matches(withText("Please select all correct choices.")))
    }
  }

  @Test
  fun testStateFragment_interactions_notSelectingMaxRadioItem_return_allOtherCheckBoxesEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 1,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isEnabled()))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 3,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isEnabled()))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 4,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isEnabled()))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 5,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(isEnabled()))
    }
  }

  @Test
  fun testStateFragment_interactions_SelectingMaxItemAndOneBelow_returnNoOtherCheckBoxesEnabled() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      verifyViewTypeIsPresent(SELECTION_INTERACTION)
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 1, expectedOptionText = "Yellow")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 3,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 4,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 5,
          targetViewId = R.id.item_selection_checkbox
        )
      ).check(matches(not(isEnabled())))
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_lateNight_isPastGracePeriod_minimumAggregateTimeMet_noSurveyPopup() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(LATE_NIGHT_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(LATE_NIGHT_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      // Check that the fragment is removed.
      // In production, the activity is finished and TopicActivity is navigated to, but since this
      // test runs in a test activity, once the test completes, the fragment is removed and the
      // placeholders are displayed instead.
      onView(withId(R.id.play_test_exploration_button)).check(
        matches(
          withEffectiveVisibility(
            VISIBLE
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_earlyMorning_isPastGracePeriod_minimumAggregateTimeMet_noSurveyPopup() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(EARLY_MORNING_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(EARLY_MORNING_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      // Check that the fragment is removed.
      // In production, the activity is finished and TopicActivity is navigated to, but since this
      // test runs in a test activity, once the test completes, the fragment is removed and the
      // placeholders are displayed instead.
      onView(withId(R.id.play_test_exploration_button)).check(
        matches(
          withEffectiveVisibility(
            VISIBLE
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_midMorning_isPastGracePeriod_minimumAggregateTimeMet_surveyPopupShown() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(MID_MORNING_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(MID_MORNING_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      onView(withId(R.id.survey_onboarding_title_text))
        .check(
          matches(
            allOf(
              withText(R.string.survey_onboarding_title_text),
              isDisplayed()
            )
          )
        )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_afternoon_isPastGracePeriod_minimumAggregateTimeMet_surveyPopupShown() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(AFTERNOON_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(AFTERNOON_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      onView(withId(R.id.survey_onboarding_title_text))
        .check(
          matches(
            allOf(
              withText(R.string.survey_onboarding_title_text),
              isDisplayed()
            )
          )
        )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_evening_isPastGracePeriod_minimumAggregateTimeMet_surveyPopupShown() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(EVENING_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(EVENING_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      onView(withId(R.id.survey_onboarding_title_text))
        .check(
          matches(
            allOf(
              withText(R.string.survey_onboarding_title_text),
              isDisplayed()
            )
          )
        )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_allGatingConditionsMet_surveyDismissed_popupDoesNotShowAgain() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(EVENING_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(EVENING_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      onView(withId(R.id.maybe_later_button))
        .perform(click())
      testCoroutineDispatchers.runCurrent()

      // Check that the fragment is removed.
      // When the survey popup is shown, the lastShownDateProvider is updated with current time,
      // consequently updating the combined gating data provider. Recomputation of the gating result
      // should not re-trigger the survey.
      onView(withId(R.id.play_test_exploration_button)).check(
        matches(
          withEffectiveVisibility(
            VISIBLE
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_surveyFeatureOff_allGatingConditionsMet_noSurveyPopup() {
    // Survey Gating conditions are: isPastGracePeriod, has achieved minimum aggregate exploration
    // time of 5min in a topic, and is within the hours of 9am and 10pm in the user's local time.

    // The default surveyLastShownTimestamp is set to the beginning of epoch which will always be
    // more than the grace period days in the past, so no need to explicitly define
    // surveyLastShownTimestamp for computing the grace period.

    setUpTestWithSurveyFeatureOff()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(AFTERNOON_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(EVENING_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      // Check that the fragment is removed.
      // In production, the activity is finished and TopicActivity is navigated to, but since this
      // test runs in a test activity, once the test completes, the fragment is removed and the
      // placeholders are displayed instead.
      onView(withId(R.id.play_test_exploration_button)).check(
        matches(
          withEffectiveVisibility(
            VISIBLE
          )
        )
      )
    }
  }

  @Test
  @RunOn(TestPlatform.ESPRESSO) // TODO(#1612): Enable for Robolectric.
  fun testFinishChapter_updateGatingProvider_surveyGatingCriteriaMetEarlier_doesntUpdateUI() {
    setUpTestWithSurveyFeatureOn()
    oppiaClock.setFakeTimeMode(FakeOppiaClock.FakeTimeMode.MODE_FIXED_FAKE_TIME)
    oppiaClock.setCurrentTimeMs(AFTERNOON_UTC_TIMESTAMP_MILLIS)

    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use {
      startPlayingExploration()

      playThroughPrototypeExploration()

      oppiaClock.setCurrentTimeMs(AFTERNOON_UTC_TIMESTAMP_MILLIS + SESSION_LENGTH_LONG)

      clickReturnToTopicButton()

      onView(withText(R.string.survey_onboarding_title_text))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withText(R.string.survey_onboarding_message_text))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))

      // Update the SurveyLastShownTimestamp to trigger an update in the data provider and notify
      // subscribers of an update.
      profileManagementController.updateSurveyLastShownTimestamp(
        profileId.toProfileIdPreservingZero()
      )
      testCoroutineDispatchers.runCurrent()

      onView(withText(R.string.survey_onboarding_title_text))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
      onView(withText(R.string.survey_onboarding_message_text))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_contentDescription_replaceUnderscoresWithBlank() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(RATIOS_EXPLORATION_ID_0, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      playThroughRatioExplorationState1()
      playThroughRatioExplorationState2()
      playThroughRatioExplorationState3()
      playThroughRatioExplorationState4()
      playThroughRatioExplorationState5()
      playThroughRatioExplorationState6()
      playThroughRatioExplorationState7()
      playThroughRatioExplorationState8()
      playThroughRatioExplorationState9()
      playThroughRatioExplorationState10()
      playThroughRatioExplorationState11()
      playThroughRatioExplorationState12()
      playThroughRatioExplorationState13()
      playThroughRatioExplorationState14()

      val expectedDescription = "James turned the page, and saw a recipe for banana smoothie. " +
        "Yummy!\nImage illustrating 2 cups of milk and 1 cup of banana puree\n“I can make this," +
        "” he said. “We’ll need to mix milk and banana puree in the ratio Blank.”\nCan you " +
        "complete James’s sentence? What is the ratio of milk to banana puree?”"

      onView(withId(R.id.content_text_view))
        .check(matches(withContentDescription(expectedDescription)))
    }
  }

  @Test
  fun testStateFragment_contentDescription_itemSelectionInteraction() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()
      verifyViewTypeIsPresent(SELECTION_INTERACTION)

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.item_selection_contents_text_view
        )
      ).check(matches(withContentDescription("Green")))

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 3,
          targetViewId = R.id.item_selection_contents_text_view
        )
      ).check(matches(withContentDescription("Blue")))
    }
  }

  @Test
  fun testStateFragment_contentDescription_multipleChoiceInteraction() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(RATIOS_EXPLORATION_ID_0, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      playThroughRatioExplorationState1()
      playThroughRatioExplorationState2()
      playThroughRatioExplorationState3()
      playThroughRatioExplorationState4()
      playThroughRatioExplorationState5()
      playThroughRatioExplorationState6()
      playThroughRatioExplorationState7()
      playThroughRatioExplorationState8()
      playThroughRatioExplorationState9()
      playThroughRatioExplorationState10()
      playThroughRatioExplorationState11()
      playThroughRatioExplorationState12()
      playThroughRatioExplorationState13()
      playThroughRatioExplorationState14()
      playThroughRatioExplorationState15()

      val expectedDescription = "Image illustrating On the left, there is 1-unit wide glass " +
        "filled with apple puree. On the right, there is 2-unit wide glass filled with milk."

      onView(
        atPositionOnView(
          recyclerViewId = R.id.selection_interaction_recyclerview,
          position = 2,
          targetViewId = R.id.multiple_choice_content_text_view
        )
      ).check(matches(withContentDescription(expectedDescription)))
    }
  }

  @Test
  fun testFragment_argumentsAreCorrect() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(
      FRACTIONS_EXPLORATION_ID_1,
      shouldSavePartialProgress = false
    ).use { scenario ->
      startPlayingExploration()

      scenario.onActivity { activity ->
        val stateFragment = activity.supportFragmentManager
          .findFragmentById(R.id.state_fragment_placeholder) as StateFragment

        val args =
          stateFragment.arguments?.getProto(
            StateFragment.STATE_FRAGMENT_ARGUMENTS_KEY,
            StateFragmentArguments.getDefaultInstance()
          )

        val receivedInternalProfileId = args?.internalProfileId ?: -1
        val receivedTopicId = args?.topicId!!
        val receivedStoryId = args.storyId!!
        val reveivedExplorationId = args.explorationId!!

        assertThat(receivedInternalProfileId).isEqualTo(profileId.internalId)
        assertThat(receivedTopicId).isEqualTo(TEST_TOPIC_ID_0)
        assertThat(receivedStoryId).isEqualTo(TEST_STORY_ID_0)
        assertThat(reveivedExplorationId).isEqualTo(FRACTIONS_EXPLORATION_ID_1)
      }
    }
  }

  @Test
  fun testStateFragment_inputRatio_wrongAnswerSubmitted_ratioInputInteractionVisible() {
    setUpTestWithFlashbackFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify ratio expression input interaction is being displayed.
      scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
      onView(withId(R.id.ratio_input_interaction_view)).check(matches(isDisplayed()))

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
    }
  }

  @Test
  fun testFlashback_onSubmitWrongRatioAnswer_flashbackButtonIsVisible() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
      // Verify flashback button is visible.
      scrollToViewType(FLASHBACK_BUTTON)
      onView(withId(R.id.flashback_button)).check(
        matches(withText(R.string.state_flashback_button))
      )
    }
  }

  @Test
  fun testFlashback_onSubmitTwoWrongRatioAnswer_flashbackButtonIsNotOffered() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit first wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify flashback button is visible.
      scrollToViewType(FLASHBACK_BUTTON)
      onView(withId(R.id.flashback_button)).check(
        matches(withText(R.string.state_flashback_button))
      )

      // Submit second wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify default feedback is visible.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(matches(withText(containsString("Not correct"))))

      // Verify ratio expression input interaction is being displayed.
      scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
      onView(withId(R.id.ratio_input_interaction_view)).check(matches(isDisplayed()))

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )

      // Verify flashback button is not visible.
      onView(withId(R.id.flashback_button)).check(doesNotExist())
    }
  }

  @Test
  fun testFragment_flashbackFeatureOff_onSubmitWrongRatioAnswer_flashbackButtonIsNotVisible() {
    setUpTestWithFlashbackFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify flashback button is not visible.
      onView(withId(R.id.flashback_button)).check(doesNotExist())
    }
  }

  @Test
  fun testFlashback_featureFlagOff_thenFeatureFlagOn_nextWrongAnswerShowsButton() {
    setUpTestWithFlashbackFeatureOff()
    saveWrongRatioAnswer {
      verifyFlashbackButtonAbsent()
    }

    recreateApplication { TestPlatformParameterModule.forceEnableFlashbackSupport(true) }
    resumeAtWrongRatioAnswer {
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()
      verifyFlashbackButtonVisible()
    }
  }

  @Test
  fun testFlashback_featureFlagOn_thenFeatureFlagOff_resumeHidesButton() {
    setUpTestWithFlashbackFeatureOn()
    saveWrongRatioAnswer {
      verifyFlashbackButtonVisible()
    }

    recreateApplication { TestPlatformParameterModule.forceEnableFlashbackSupport(false) }
    resumeAtWrongRatioAnswer {
      verifyFlashbackButtonAbsent()
    }
  }

  @Test
  fun testFlashback_featureFlagStaysOn_resumeStillShowsButton() {
    setUpTestWithFlashbackFeatureOn()
    saveWrongRatioAnswer {
      verifyFlashbackButtonVisible()
    }

    recreateApplication()
    resumeAtWrongRatioAnswer {
      verifyFlashbackButtonVisible()
    }
  }

  @Test
  fun testFlashback_onSubmitWrongRatioAnswer_retainStateOnConfigurationChange() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      rotateToLandscape()

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
      // Verify flashback button is visible.
      scrollToViewType(FLASHBACK_BUTTON)
      onView(withId(R.id.flashback_button)).check(
        matches(withText(R.string.state_flashback_button))
      )
    }
  }

  @Test
  fun testFlashback_submittedWrongRatioAnswer_moveToFlashbackState_verifyFlashbackState() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      moveToFlashbackState()

      // Verify feedback is visible.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(
          matches(
            withText(
              containsString(
                context.getString(R.string.flashback_state_feedback_text)
              )
            )
          )
        )

      // Verify content is visible.
      scrollToViewType(CONTENT)
      onView(withId(R.id.content_text_view))
        .check(matches(withText(containsString("What fraction represents half of something?"))))

      // Verify user's submitted answer is visible.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/2")))

      // Verify solution is visible.
      scrollToViewType(FLASHBACK_SOLUTION)
      onView(withId(R.id.solution_title)).check(matches(withEffectiveVisibility(GONE)))
      onView(withId(R.id.solution_summary_label)).check(matches(withText("Explanation:")))

      val expectedSolutionSummary = "Half of something has one part in the numerator for" +
        " every two parts in the denominator.\n\n"
      onView(withId(R.id.solution_summary))
        .check(matches(withText(containsString(expectedSolutionSummary))))

      onView(withId(R.id.solution_summary))
        .perform(openClickableSpan("test_skill_id_1 concept card"))

      // Verify Return to question button is visible.
      scrollToViewType(RETURN_TO_QUESTION_BUTTON)
      onView(withId(R.id.return_to_question_button)).check(
        matches(withText(R.string.state_return_to_question_button))
      )
    }
  }

  @Test
  fun testFlashback_submittedWrongRatioAnswer_moveToFlashbackState_retainStateOnConfigurationChange() { // ktlint-disable max-line-length
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      moveToFlashbackState()

      rotateToLandscape()

      // Verify feedback is visible.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(
          matches(
            withText(
              containsString(
                context.getString(R.string.flashback_state_feedback_text)
              )
            )
          )
        )

      // Verify content is visible.
      scrollToViewType(CONTENT)
      onView(withId(R.id.content_text_view))
        .check(matches(withText(containsString("What fraction represents half of something?"))))

      // Verify user's submitted answer is visible.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/2")))

      // Verify solution is visible.
      scrollToViewType(FLASHBACK_SOLUTION)
      onView(withId(R.id.solution_title)).check(matches(withEffectiveVisibility(GONE)))
      onView(withId(R.id.solution_summary_label)).check(matches(withText("Explanation:")))

      val expectedSolutionSummary = "Half of something has one part in the numerator for" +
        " every two parts in the denominator.\n\n"
      onView(withId(R.id.solution_summary))
        .check(matches(withText(containsString(expectedSolutionSummary))))

      onView(withId(R.id.solution_summary))
        .perform(openClickableSpan("test_skill_id_1 concept card"))

      // Verify Return to question button is visible.
      scrollToViewType(RETURN_TO_QUESTION_BUTTON)
      onView(withId(R.id.return_to_question_button)).check(
        matches(withText(R.string.state_return_to_question_button))
      )
    }
  }

  @Test
  fun testFlashback_clickOnReturnToQuestionButton_returnsToLatestPendingState() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      moveToFlashbackState()

      // Click Return to question button.
      clickReturnToQuestionButton()

      // Verify learner returns to the latest pending state.
      val expectedText = "Two numbers are respectively 20% and 50% more than a third number." +
        " The ratio of the two numbers is:"
      verifyContentContains(expectedText)

      // Verify Previous Responses Header text.
      scrollToViewType(PREVIOUS_RESPONSES_HEADER)
      onView(withId(R.id.previous_responses_header_text))
        .check(matches(withText(containsString("PREVIOUS RESPONSES (1)"))))

      // Verify feedback is visible.
      val expectedFeedback = "Now that you’ve seen an example, let’s try again."
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(matches(withText(containsString(expectedFeedback))))

      // Verify ratio expression input interaction is being displayed.
      scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
      onView(withId(R.id.ratio_input_interaction_view)).check(matches(isDisplayed()))

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
    }
  }

  @Test
  fun testFlashback_viewFlashback_submitWrongAnsAgain_verifyFlashbackButtonIsNotOffered() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      moveToFlashbackState()

      // Click Return to question button.
      clickReturnToQuestionButton()

      // Submit wrong answer.
      typeRatioExpression("4:8")
      clickSubmitAnswerButton()

      // Verify flashback button is not visible.
      onView(withId(R.id.flashback_button)).check(doesNotExist())

      // Verify ratio expression input interaction is being displayed.
      scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
      onView(withId(R.id.ratio_input_interaction_view)).check(matches(isDisplayed()))

      // Verify submit button is visible.
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(
        matches(withText(R.string.state_submit_button))
      )
    }
  }

  @Test
  fun testFlashback_viewFlashback_submitCorrectAnswer_canSuccessfullyMoveToNextState() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      moveToFlashbackState()

      // Click Return to question button.
      clickReturnToQuestionButton()

      // Submit correct answer.
      typeRatioExpression("4:5")
      clickSubmitAnswerButton()

      // Click continue navigation button.
      clickContinueNavigationButton()

      // Verify that the user is now on the eighth state.
      verifyContentContains("In which language does Oppia mean 'to learn'?")
      verifyViewTypeIsPresent(TEXT_INPUT_INTERACTION)
    }
  }

  @Test
  fun testFlashback_onSubmitOneWrongRatioAnswer_previousResponseHeaderIsNotShown() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      navigateToPrototypeRatioInputState()

      // Submit wrong answer.
      typeRatioExpression("4:7")
      clickSubmitAnswerButton()

      // Verify previous response header is not visible.
      onView(withId(R.id.previous_response_header)).check(doesNotExist())

      // Verify flashback button is visible.
      scrollToViewType(FLASHBACK_BUTTON)
      onView(withId(R.id.flashback_button)).check(
        matches(withText(R.string.state_flashback_button))
      )
    }
  }

  @Test
  fun testStateFragment_submitItemSelectionAnswer_verifyItemSelectionSubmittedAnswer() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()
      playThroughPrototypeState4()

      // Fifth state: Item selection (checkboxes). Correct answer: {Red, Green, Blue}.
      selectItemSelectionCheckbox(optionPosition = 0, expectedOptionText = "Red")
      selectItemSelectionCheckbox(optionPosition = 2, expectedOptionText = "Green")
      selectItemSelectionCheckbox(optionPosition = 3, expectedOptionText = "Blue")
      clickSubmitAnswerButton()

      // Verify selected options in Item selection submitted answer.
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 0,
        expectedOptionText = "Red",
        labelTextId = R.string.submitted_answer_label_text
      )
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Green",
        labelTextId = R.string.submitted_answer_label_text
      )
      verifyItemSelectionSubmittedAnswer(
        optionPosition = 3,
        expectedOptionText = "Blue",
        labelTextId = R.string.submitted_answer_label_text
      )

      // Verify unselected options in Item selection submitted answer.
      verifyUnselectedOptionInItemSelectionSubmittedAnswer(
        optionPosition = 1,
        expectedOptionText = "Yellow"
      )
      verifyUnselectedOptionInItemSelectionSubmittedAnswer(
        optionPosition = 4,
        expectedOptionText = "Orange"
      )
      verifyUnselectedOptionInItemSelectionSubmittedAnswer(
        optionPosition = 5,
        expectedOptionText = "Purple"
      )
    }
  }

  @Test
  fun testStateFragment_submitMultipleChoiceAnswer_verifyMultipleChoiceSubmittedAnswer() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Submit Multiple choice answer.
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()

      // Verify selected options in Multiple choice submitted answer.
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Eagle",
        labelTextId = R.string.submitted_answer_label_text
      )

      // Verify unselected options in Multiple choice submitted answer.
      verifyUnselectedOptionInMultipleChoiceSubmittedAnswer(
        optionPosition = 0,
        expectedOptionText = "Penguin"
      )
      verifyUnselectedOptionInMultipleChoiceSubmittedAnswer(
        optionPosition = 1,
        expectedOptionText = "Chicken"
      )
    }
  }

  @Test
  fun testFlashback_moveToFlashbackState_verifyMutipleChoiceSubmittedAnswerOnFlashabackScreen() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()

      // Submit incorrect multiple-choice answer.
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Red")
      clickSubmitAnswerButton()

      // Click on flashback button.
      clickFlashbackButton()

      // Verify feedback is visible.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(
          matches(
            withText(
              containsString(
                context.getString(R.string.flashback_state_feedback_text)
              )
            )
          )
        )

      // Verify selected options in Multiple choice submitted answer.
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Eagle",
        labelTextId = R.string.flashback_submitted_answer_label_text
      )

      // Verify unselected options in Multiple choice submitted answer.
      verifyUnselectedOptionInMultipleChoiceSubmittedAnswer(
        optionPosition = 0,
        expectedOptionText = "Penguin"
      )
      verifyUnselectedOptionInMultipleChoiceSubmittedAnswer(
        optionPosition = 1,
        expectedOptionText = "Chicken"
      )
    }
  }

  @Test
  fun testFlashback_moveToFlashbackState_verifyExplainationBoxIsNotVisibleOnFlashbackScreen() {
    setUpTestWithFlashbackFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      playThroughPrototypeState3()

      // Submit incorrect multiple-choice answer.
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Red")
      clickSubmitAnswerButton()

      // Click on flashback button.
      clickFlashbackButton()

      // Verify feedback is visible.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(
          matches(
            withText(
              containsString(
                context.getString(R.string.flashback_state_feedback_text)
              )
            )
          )
        )

      // Verify Explaination box is not visible.
      onView(withId(R.id.solution_summary_container)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_moveFromState2ToState3_submittedAnswerShowsState3Answer() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      // State 2: submit "1/2" (fraction answer).
      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/2")))
      clickContinueNavigationButton()

      // State 3: RecyclerView recycles State 2's submitted answer view.
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()

      // Regression test for #5935: submitted answer must show State 3's answer, not "1/2" from
      // State 2's recycled view.
      scrollToViewType(SUBMITTED_ANSWER)
      verifyMultipleChoiceSubmittedAnswer(
        optionPosition = 2,
        expectedOptionText = "Eagle",
        labelTextId = R.string.submitted_answer_label_text
      )
    }
  }

  @Test
  fun testStateFragment_submitFractionAnswerInState2_moveToState3_feedbackShowsState3Feedback() {
    setUpTestWithLanguageSwitchingFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()
      playThroughPrototypeState1()

      // State 2: submit "1/2" and verify feedback is shown.
      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(matches(isDisplayed()))
      clickContinueNavigationButton()

      // State 3: RecyclerView recycles State 2's feedback view.
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()

      // Regression test for #5935: feedback must be visible and correspond to State 3, not carry
      // over stale content from State 2's recycled feedback view.
      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_firstCheckpoint_indicatorShowsFirstOfFiveCheckpoints() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // The initial card is the first of the exploration's five checkpoints, so the indicator is
      // shown and announces "1 of 5" for TalkBack.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      onView(withId(R.id.lesson_progress_indicator)).check(matches(isDisplayed()))
      onView(withId(R.id.lesson_progress_indicator)).check(
        matches(
          withContentDescription(
            context.getString(R.string.lesson_progress_indicator_content_description, 1, 5)
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_initialCard_progressRestsAtFirstCheckpoint() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()

      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 0f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_autoNavigatingCheckpoint_animatesOnNextCard() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()

      // The Continue card is the initial checkpoint. Advancing reaches Fractions, which is not a
      // checkpoint, so progress stays halfway between the first and second checkpoint circles.
      playThroughPrototypeState1()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressWasAnimated(
        scenario,
        expectedTargetPosition = 0.5f
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_reachCheckpoint_progressAnimatesIntoFilledCircle() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()

      // Fractions routes to MultipleChoice, the second checkpoint. Reaching that card fills its
      // circle and ends the connector at the circle rather than passing it, animating the connector
      // over the half-step it had been resting at instead of jumping into the new circle.
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1f,
        expectedLastUpdateWasAnimated = true
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_answerNonCheckpoint_progressDoesNotAnimate() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()

      // Display and consume the animation caused by completing the auto-navigating initial
      // checkpoint. Answering the following non-checkpoint card must not create another one.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      verifyLessonProgressWasAnimated(
        scenario,
        expectedTargetPosition = 0.5f
      )
      shadowOf(Looper.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS)
      typeFractionText("1/2")
      clickSubmitAnswerButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 0.5f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_wrongCheckpointAnswer_progressDoesNotMove() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Display and consume the animation caused by reaching the second checkpoint before
      // answering, so that a wrong answer is the only thing that could move the connector.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      shadowOf(Looper.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS)
      selectMultipleChoiceOption(optionPosition = 1, expectedOptionText = "Chicken")
      clickSubmitAnswerButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_answerCheckpoint_animatesHalfwayExactlyOnce() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Correctly answering MultipleChoice completes the second checkpoint card. The connector
      // should animate from that filled circle to the midpoint toward checkpoint three.
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1.5f,
        expectedLastUpdateWasAnimated = true
      )

      // Rebinding the same RecyclerView item must consume rather than replay the animation.
      shadowOf(Looper.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS)
      scenario.onActivity { activity ->
        activity.findViewById<RecyclerView>(R.id.state_recycler_view)
          .adapter
          ?.notifyDataSetChanged()
      }
      testCoroutineDispatchers.runCurrent()
      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1.5f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_rotateAtCheckpoint_answerAnimatesHalfway() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      rotateToLandscape()

      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1.5f,
        expectedLastUpdateWasAnimated = true
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_recreateAfterAnimationStarts_animationDoesNotReplay() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()
      selectMultipleChoiceOption(optionPosition = 2, expectedOptionText = "Eagle")
      clickSubmitAnswerButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1.5f,
        expectedLastUpdateWasAnimated = true
      )
      shadowOf(Looper.getMainLooper()).idleFor(700, TimeUnit.MILLISECONDS)

      scenario.recreate()
      testCoroutineDispatchers.runCurrent()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 1.5f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_navigateBack_animationDoesNotReplay() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      // Navigate back from the second checkpoint to the completed non-checkpoint Fractions card.
      clickPreviousNavigationButton()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      verifyLessonProgressState(
        scenario,
        expectedTargetPosition = 0.5f,
        expectedLastUpdateWasAnimated = false
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_advancePastCheckpoint_progressCountIncrements() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Initially the learner is on the first of five checkpoints.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      onView(withId(R.id.lesson_progress_indicator)).check(
        matches(
          withContentDescription(
            context.getString(R.string.lesson_progress_indicator_content_description, 1, 5)
          )
        )
      )

      // Advance to the multiple choice card, the exploration's second checkpoint, so the count
      // increments to "2 of 5".
      playThroughPrototypeState1()
      playThroughPrototypeState2()

      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      onView(withId(R.id.lesson_progress_indicator)).check(
        matches(
          withContentDescription(
            context.getString(R.string.lesson_progress_indicator_content_description, 2, 5)
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_noCheckpointExploration_indicatorIsNotShown() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_4, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // TEST_EXPLORATION_ID_4 contains no checkpoints, so the domain attaches no checkpoint progress
      // and the indicator is never assembled even with the feature enabled. Scrolling to the bottom
      // of the player and checking the indicator is absent from the view tree proves it isn't shown.
      scrollToEndOfRecyclerView(R.id.state_recycler_view)
      onView(withId(R.id.lesson_progress_indicator)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_lessonProgressOff_indicatorIsNotShown() {
    setUpTestWithLessonProgressFeatureOff()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // With the feature flag off the indicator is never assembled, even for an exploration that
      // does have checkpoints. Scrolling to the bottom of the player and checking the indicator is
      // absent from the view tree proves it isn't shown.
      scrollToEndOfRecyclerView(R.id.state_recycler_view)
      onView(withId(R.id.lesson_progress_indicator)).check(doesNotExist())
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_continueInteractionCard_indicatorIsAboveContinueButton() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // The first card uses an auto-navigating Continue interaction that renders its own inline
      // button, so the indicator is inserted directly above that button instead of above a separate
      // navigation button. This is the specially-handled placement case.
      scrollToViewType(CONTINUE_INTERACTION)
      verifyIndicatorIsDirectlyAbove(CONTINUE_INTERACTION)
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_answeredCard_indicatorIsAboveContinueNavButton() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // Advance to the fraction-input card and submit a correct answer so a standalone Continue
      // navigation button appears. The indicator is added before the navigation buttons, so it sits
      // directly above that Continue button -- the placement case for non-auto-navigating cards.
      playThroughPrototypeState1()
      typeFractionText("1/2")
      clickSubmitAnswerButton()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      verifyIndicatorIsDirectlyAbove(CONTINUE_NAVIGATION_BUTTON)
    }
  }

  @Config(qualifiers = "sw600dp-port")
  @Test
  fun testStateFragment_lessonProgressOn_tabletPortrait_indicatorShowsFirstOfFive() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // On a tablet in portrait the indicator is unchanged: the first card is the first of five
      // checkpoints, so it's shown and announces "1 of 5" for TalkBack.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      onView(withId(R.id.lesson_progress_indicator)).check(matches(isDisplayed()))
      onView(withId(R.id.lesson_progress_indicator)).check(
        matches(
          withContentDescription(
            context.getString(R.string.lesson_progress_indicator_content_description, 1, 5)
          )
        )
      )
    }
  }

  @Config(qualifiers = "sw600dp-land")
  @Test
  fun testStateFragment_lessonProgressOn_tabletLandscape_indicatorShowsFirstOfFive() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use {
      startPlayingExploration()

      // On a tablet in landscape the indicator is unchanged: the first card is the first of five
      // checkpoints, so it's shown and announces "1 of 5" for TalkBack.
      scrollToViewType(LESSON_PROGRESS_INDICATOR)
      onView(withId(R.id.lesson_progress_indicator)).check(matches(isDisplayed()))
      onView(withId(R.id.lesson_progress_indicator)).check(
        matches(
          withContentDescription(
            context.getString(R.string.lesson_progress_indicator_content_description, 1, 5)
          )
        )
      )
    }
  }

  @Test
  fun testStateFragment_lessonProgressOn_rtlLayout_indicatorIsLaidOutRightToLeft() {
    setUpTestWithLessonProgressFeatureOn()
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = false).use { scenario ->
      startPlayingExploration()
      scrollToViewType(LESSON_PROGRESS_INDICATOR)

      scenario.onActivity { activity ->
        activity.window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
      }
      testCoroutineDispatchers.runCurrent()

      // The custom view mirrors its drawing so progress fills from the right when its layout
      // direction resolves to RTL (see LessonProgressIndicatorView.onDraw). Verify the indicator
      // adopts the RTL layout direction it inherits -- the condition that mirror keys off.
      scenario.onActivity { activity ->
        val indicator = activity.findViewById<View>(R.id.lesson_progress_indicator)
        assertThat(indicator.layoutDirection).isEqualTo(View.LAYOUT_DIRECTION_RTL)
      }
    }
  }

  private fun saveWrongRatioAnswer(verifyButton: () -> Unit) {
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use { scenario ->
      startPlayingExploration()
      navigateToPrototypeRatioInputState()
      typeRatioExpression("4:8")
      clickSubmitAnswerButton()
      verifyButton()
      scenario.onActivity { it.stopExploration(isCompletion = false) }
      testCoroutineDispatchers.runCurrent()
    }
  }

  private fun resumeAtWrongRatioAnswer(block: () -> Unit) {
    val checkpoint = monitorFactory.waitForNextSuccessfulResult(
      explorationCheckpointController.retrieveExplorationCheckpoint(
        profileId.toProfileIdPreservingZero(), TEST_EXPLORATION_ID_2
      )
    )
    launchForExploration(TEST_EXPLORATION_ID_2, shouldSavePartialProgress = true).use { scenario ->
      scenario.onActivity { activity ->
        activity.stateFragmentTestActivityPresenter.startPlayingExploration(checkpoint)
      }
      testCoroutineDispatchers.runCurrent()
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("4:8")))
      block()
    }
  }

  private fun verifyFlashbackButtonVisible() {
    scrollToViewType(FLASHBACK_BUTTON)
    onView(withId(R.id.flashback_button)).check(
      matches(allOf(isDisplayed(), withText(R.string.state_flashback_button)))
    )
  }

  private fun verifyFlashbackButtonAbsent() {
    // Check all rows, including those currently off screen.
    onView(withId(R.id.state_recycler_view)).check { view, exception ->
      if (exception != null) throw exception
      val adapter = checkNotNull((view as RecyclerView).adapter)
      assertThat((0 until adapter.itemCount).map(adapter::getItemViewType))
        .doesNotContain(FLASHBACK_BUTTON.ordinal)
    }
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

  private fun navigateToPrototypeRatioInputState() {
    playThroughPrototypeState1()
    playThroughPrototypeState2()
    playThroughPrototypeState3()
    playThroughPrototypeState4()
    playThroughPrototypeState5()
    playThroughPrototypeState6()
  }

  private fun playThroughRatioExplorationState1() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState2() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState3() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState4() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState5() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState6() {
    typeTextInput("2 to 5")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState7() {
    typeTextInput("3 to 1")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState8() {
    typeTextInput("2:3")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState9() {
    typeTextInput("5:2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState10() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState11() {
    selectMultipleChoiceOption(
      2,
      "The relative relationship between the amounts of different things."
    )
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState12() {
    clickContinueInteractionButton()
  }

  private fun playThroughRatioExplorationState13() {
    typeTextInput("1:4")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState14() {
    typeTextInput("1:4")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughRatioExplorationState15() {
    typeTextInput("2:1")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun submitIncorrectAnswerToTriggerFlashbackButton() {
    // Select an incorrect answer in a multiple-choice interaction and submit.
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = 1,
        targetViewId = R.id.multiple_choice_content_text_view
      )
    ).perform(click())
    clickSubmitAnswerButton()
  }

  private fun verifyUnselectedOptionInMultipleChoiceSubmittedAnswer(
    optionPosition: Int,
    expectedOptionText: String
  ) {
    scrollToViewType(SUBMITTED_ANSWER)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_radio_icon
      )
    ).check(matches(withDrawable(R.drawable.radio_unchecked_grey)))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_radio_icon
      )
    ).check(
      matches(
        withContentDescription(
          context.getString(R.string.unselected_option_icon_content_description)
        )
      )
    )

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_content_text_view
      )
    ).check(matches(withText(containsString(expectedOptionText))))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.submitted_answer_label_text_view
      )
    ).check(matches(withEffectiveVisibility(GONE)))
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyUnselectedOptionInItemSelectionSubmittedAnswer(
    optionPosition: Int,
    expectedOptionText: String
  ) {
    scrollToViewType(SUBMITTED_ANSWER)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_checkbox_icon
      )
    ).check(matches(withDrawable(R.drawable.rect_checkbox_unchecked)))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_checkbox_icon
      )
    ).check(
      matches(
        withContentDescription(
          context.getString(R.string.unselected_option_icon_content_description)
        )
      )
    )

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_content_text_view
      )
    ).check(matches(withText(containsString(expectedOptionText))))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.submitted_answer_label_text_view
      )
    ).check(matches(withEffectiveVisibility(GONE)))
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyMultipleChoiceSubmittedAnswer(
    optionPosition: Int,
    expectedOptionText: String,
    @StringRes labelTextId: Int
  ) {
    scrollToViewType(SUBMITTED_ANSWER)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_radio_icon
      )
    ).check(matches(withDrawable(R.drawable.radio_checked_grey)))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_radio_icon
      )
    ).check(
      matches(
        withContentDescription(
          context.getString(R.string.selected_option_icon_content_description)
        )
      )
    )

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_content_text_view
      )
    ).check(matches(withText(containsString(expectedOptionText))))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.submitted_answer_label_text_view
      )
    ).check(matches(withText(context.getString(labelTextId))))
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyItemSelectionSubmittedAnswer(
    optionPosition: Int,
    expectedOptionText: String,
    @StringRes labelTextId: Int
  ) {
    scrollToViewType(SUBMITTED_ANSWER)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_checkbox_icon
      )
    ).check(matches(withDrawable(R.drawable.rect_checkbox_checked)))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_checkbox_icon
      )
    ).check(
      matches(
        withContentDescription(
          context.getString(R.string.selected_option_icon_content_description)
        )
      )
    )

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.item_selection_content_text_view
      )
    ).check(matches(withText(containsString(expectedOptionText))))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_submitted_answer_recycler_view,
        position = optionPosition,
        targetViewId = R.id.submitted_answer_label_text_view
      )
    ).check(matches(withText(context.getString(labelTextId))))
    testCoroutineDispatchers.runCurrent()
  }

  private fun addShadowMediaPlayerException(dataSource: Any, exception: Exception) {
    val classLoader = StateFragmentTest::class.java.classLoader!!
    val shadowMediaPlayerClass = classLoader.loadClass("org.robolectric.shadows.ShadowMediaPlayer")
    val addException =
      shadowMediaPlayerClass.getDeclaredMethod(
        "addException", dataSource.javaClass, IOException::class.java
      )
    addException.invoke(/* obj= */ null, dataSource, exception)
  }

  private fun createAudioDataSource(explorationId: String, audioFileName: String): Any? {
    val audioUrl = createAudioUrl(explorationId, audioFileName)
    val classLoader = StateFragmentTest::class.java.classLoader!!
    val dataSourceClass = classLoader.loadClass("org.robolectric.shadows.util.DataSource")
    val toDataSource =
      dataSourceClass.getDeclaredMethod(
        "toDataSource", String::class.java, Map::class.java
      )
    return toDataSource.invoke(/* obj= */ null, audioUrl, /* headers= */ null)
  }

  private fun createAudioUrl(explorationId: String, audioFileName: String): String {
    return "https://storage.googleapis.com/oppiaserver-resources/" +
      "exploration/$explorationId/assets/audio/$audioFileName"
  }

  private fun launchForExploration(
    explorationId: String,
    shouldSavePartialProgress: Boolean
  ): ActivityScenario<StateFragmentTestActivity> {
    return launch(
      StateFragmentTestActivity.createTestActivityIntent(
        context,
        profileId.internalId,
        TEST_CLASSROOM_ID_0,
        TEST_TOPIC_ID_0,
        TEST_STORY_ID_0,
        explorationId,
        shouldSavePartialProgress
      )
    )
  }

  private fun startPlayingExploration() {
    onView(withId(R.id.play_test_exploration_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun playThroughPrototypeState1() {
    // First state: Continue interaction.
    clickContinueInteractionButton()
  }

  private fun playThroughPrototypeState2() {
    // Second state: Fraction input. Correct answer: 1/2.
    typeFractionText("1/2")
    clickSubmitAnswerButton()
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

  private fun playThroughPrototypeState7() {
    // Seventh state: Ratio input. Correct answer: 4:5.
    typeRatioExpression("4:5")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState8() {
    // Eighth state: Text input. Correct answer: finnish.
    typeTextInput("finnish")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState8InArabic() {
    // Eighth state: Text input. Correct answer: finnish.
    typeTextInput("الفنلندية")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState9() {
    // Ninth state: Drag Drop Sort. Correct answer: Move 1st item to 4th position.
    dragAndDropItem(fromPosition = 0, toPosition = 3)
    clickSubmitAnswerButton()
    onView(
      atPositionOnView(
        recyclerViewId = R.id.submitted_answer_recycler_view,
        position = 0,
        targetViewId = R.id.submitted_answer_content_text_view
      )
    ).check(matches(withText("3/5")))
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeState10() {
    // Tenth state: Drag Drop Sort with grouping. Correct answer: Merge First Two and after merging
    // move 2nd item to 3rd position.
    mergeDragAndDropItems(position = 1)
    unlinkDragAndDropItems(position = 1)
    mergeDragAndDropItems(position = 0)
    dragAndDropItem(fromPosition = 1, toPosition = 2)
    clickSubmitAnswerButton()
    onView(
      atPositionOnView(
        recyclerViewId = R.id.submitted_answer_recycler_view,
        position = 0,
        targetViewId = R.id.submitted_answer_content_text_view
      )
    ).check(matches(withText("0.6")))
    clickContinueNavigationButton()
  }

  private fun playThroughPrototypeExploration() {
    playThroughPrototypeState1()
    playThroughPrototypeState2()
    playThroughPrototypeState3()
    playThroughPrototypeState4()
    playThroughPrototypeState5()
    playThroughPrototypeState6()
    playThroughPrototypeState7()
    playThroughPrototypeState8()
    playThroughPrototypeState9()
    playThroughPrototypeState10()
  }

  private fun playThroughPrototypeExplorationInArabic() {
    playThroughPrototypeState1()
    playThroughPrototypeState2()
    playThroughPrototypeState3()
    playThroughPrototypeState4()
    playThroughPrototypeState5()
    playThroughPrototypeState6()
    playThroughPrototypeState7()
    playThroughPrototypeState8InArabic()
    playThroughPrototypeState9()
    playThroughPrototypeState10()
  }

  private fun playThroughMathInteractionExplorationState1() {
    // First state: NumericExpressionInput.MatchesExactlyWith.
    typeNumericExpression("1+2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState2() {
    // Second state: NumericExpressionInput.MatchesUpToTrivialManipulations.
    typeNumericExpression("1+2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState3() {
    // Third state: NumericExpressionInput.IsEquivalentTo.
    typeNumericExpression("1+2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState4() {
    // Fourth state: AlgebraicExpressionInput.MatchesExactlyWith.
    typeAlgebraicExpression("x^2-x-2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState5() {
    // Fifth state: AlgebraicExpressionInput.MatchesUpToTrivialManipulations.
    typeAlgebraicExpression("x^2-x-2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState6() {
    // Sixth state: AlgebraicExpressionInput.IsEquivalentTo.
    typeAlgebraicExpression("x^2-x-2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState7() {
    // Seventh state: MathEquationInput.MatchesExactlyWith.
    typeMathEquation("2y=x^2-x-2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playThroughMathInteractionExplorationState8() {
    // Eighth state: MathEquationInput.MatchesUpToTrivialManipulations.
    typeMathEquation("2y=x^2-x-2")
    clickSubmitAnswerButton()
    clickContinueNavigationButton()
  }

  private fun playUpThroughMathInteractionExplorationState2() {
    playThroughMathInteractionExplorationState1()
    playThroughMathInteractionExplorationState2()
  }

  private fun playUpThroughMathInteractionExplorationState3() {
    playUpThroughMathInteractionExplorationState2()
    playThroughMathInteractionExplorationState3()
  }

  private fun playUpThroughMathInteractionExplorationState4() {
    playUpThroughMathInteractionExplorationState3()
    playThroughMathInteractionExplorationState4()
  }

  private fun playUpThroughMathInteractionExplorationState5() {
    playUpThroughMathInteractionExplorationState4()
    playThroughMathInteractionExplorationState5()
  }

  private fun playUpThroughMathInteractionExplorationState6() {
    playUpThroughMathInteractionExplorationState5()
    playThroughMathInteractionExplorationState6()
  }

  private fun playUpThroughMathInteractionExplorationState7() {
    playUpThroughMathInteractionExplorationState6()
    playThroughMathInteractionExplorationState7()
  }

  private fun playUpThroughMathInteractionExplorationState8() {
    playUpThroughMathInteractionExplorationState7()
    playThroughMathInteractionExplorationState8()
  }

  private fun rotateToLandscape() {
    onView(isRoot()).perform(orientationLandscape())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickContinueInteractionButton() {
    scrollToViewType(CONTINUE_INTERACTION)
    onView(withId(R.id.continue_interaction_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun typeFractionText(text: String) {
    scrollToViewType(FRACTION_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.fraction_input_interaction_view)
  }

  private fun typeNumericInput(text: String) {
    scrollToViewType(NUMERIC_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.numeric_input_interaction_view)
  }

  private fun typeTextInput(text: String) {
    scrollToViewType(TEXT_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.text_input_interaction_view)
  }

  private fun typeRatioExpression(text: String) {
    scrollToViewType(RATIO_EXPRESSION_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.ratio_input_interaction_view)
  }

  private fun selectMultipleChoiceOption(optionPosition: Int, expectedOptionText: String) {
    clickSelection(
      optionPosition,
      targetClickViewId = R.id.multiple_choice_radio_button,
      expectedText = expectedOptionText,
      targetTextViewId = R.id.multiple_choice_content_text_view
    )
  }

  private fun selectItemSelectionCheckbox(optionPosition: Int, expectedOptionText: String) {
    clickSelection(
      optionPosition,
      targetClickViewId = R.id.item_selection_checkbox,
      expectedText = expectedOptionText,
      targetTextViewId = R.id.item_selection_contents_text_view
    )
  }

  private fun dragAndDropItem(fromPosition: Int, toPosition: Int) {
    scrollToViewType(DRAG_DROP_SORT_INTERACTION)
    onView(withId(R.id.drag_drop_interaction_recycler_view)).perform(
      DragViewAction(
        RecyclerViewCoordinatesProvider(
          fromPosition,
          ChildViewCoordinatesProvider(
            R.id.drag_drop_item_container,
            GeneralLocation.CENTER
          )
        ),
        RecyclerViewCoordinatesProvider(toPosition, CustomGeneralLocation.UNDER_RIGHT),
        Press.FINGER
      )
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun mergeDragAndDropItems(position: Int) {
    clickDragAndDropOption(position, targetViewId = R.id.drag_drop_content_group_item)
  }

  private fun unlinkDragAndDropItems(position: Int) {
    clickDragAndDropOption(position, targetViewId = R.id.drag_drop_content_unlink_items)
  }

  private fun clickImageRegion(pointX: Float, pointY: Float) {
    onView(withId(R.id.image_click_interaction_image_view)).perform(
      clickPoint(pointX, pointY)
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun typeNumericExpression(expression: String) {
    scrollToViewType(NUMERIC_EXPRESSION_INPUT_INTERACTION)
    typeTextIntoInteraction(
      expression, interactionViewId = R.id.math_expression_input_interaction_view
    )
  }

  private fun typeAlgebraicExpression(expression: String) {
    scrollToViewType(ALGEBRAIC_EXPRESSION_INPUT_INTERACTION)
    typeTextIntoInteraction(
      expression, interactionViewId = R.id.math_expression_input_interaction_view
    )
  }

  private fun typeMathEquation(equation: String) {
    scrollToViewType(MATH_EQUATION_INPUT_INTERACTION)
    typeTextIntoInteraction(
      equation, interactionViewId = R.id.math_expression_input_interaction_view
    )
  }

  private fun clickSubmitAnswerButton() {
    scrollToViewType(SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickContinueNavigationButton() {
    scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
    onView(withId(R.id.continue_navigation_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickReturnToTopicButton() {
    scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
    onView(withId(R.id.return_to_topic_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickPreviousNavigationButton() {
    onView(withId(R.id.previous_state_navigation_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickNextNavigationButton() {
    scrollToViewType(NEXT_NAVIGATION_BUTTON)
    onView(withId(R.id.next_state_navigation_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickFlashbackButton() {
    scrollToViewType(FLASHBACK_BUTTON)
    onView(withId(R.id.flashback_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickReturnToQuestionButton() {
    scrollToViewType(RETURN_TO_QUESTION_BUTTON)
    onView(withId(R.id.return_to_question_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun waitForImageViewInteractionToFullyLoad() {
    // TODO(#1523): Remove explicit delay - https://github.com/oppia/oppia-android/issues/1523
    onView(isRoot()).perform(
      waitForMatch(
        allOf(
          withId(R.id.image_click_interaction_image_view),
          WithNonZeroDimensionsMatcher()
        ),
        30000L
      )
    )
  }

  private fun typeTextIntoInteraction(text: String, interactionViewId: Int) {
    onView(withId(interactionViewId)).perform(
      replaceText(text),
      closeSoftKeyboard()
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickSelection(
    optionPosition: Int,
    targetClickViewId: Int,
    expectedText: String,
    targetTextViewId: Int
  ) {
    scrollToViewType(SELECTION_INTERACTION)
    val answerList = selectionAnswerList()
    onView(answerList).perform(scrollToNestedPosition(optionPosition, targetClickViewId))
    // First, check that the option matches what's expected by the test.
    onView(
      atPositionOnView(
        recyclerViewMatcher = answerList,
        position = optionPosition,
        targetViewId = targetTextViewId
      )
    ).check(matches(withText(containsString(expectedText))))
    // Then, click on it.
    onView(
      atPositionOnView(
        recyclerViewMatcher = answerList,
        position = optionPosition,
        targetViewId = targetClickViewId
      )
    ).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun selectionAnswerList(): Matcher<View> {
    val questionRow = object : TypeSafeMatcher<View>() {
      override fun describeTo(description: Description) {
        description.appendText("selection question in the state RecyclerView")
      }

      override fun matchesSafely(view: View): Boolean {
        val parent = view.parent as? RecyclerView ?: return false
        return parent.id == R.id.state_recycler_view &&
          parent.getChildViewHolder(view).itemViewType == SELECTION_INTERACTION.ordinal
      }
    }
    return allOf(withId(R.id.selection_interaction_recyclerview), isDescendantOfA(questionRow))
  }

  private fun clickDragAndDropOption(position: Int, targetViewId: Int) {
    scrollToViewType(DRAG_DROP_SORT_INTERACTION)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.drag_drop_interaction_recycler_view,
        position = position,
        targetViewId = targetViewId
      )
    ).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun scrollToViewType(viewType: StateItemViewModel.ViewType) {
    onView(withId(R.id.state_recycler_view)).perform(
      scrollToHolder(StateViewHolderTypeMatcher(viewType))
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun scrollToEndOfRecyclerView(recyclerViewId: Int) {
    onView(withId(recyclerViewId)).perform(
      object : ViewAction {
        override fun getConstraints(): Matcher<View> = isDisplayed()

        override fun getDescription(): String = "scroll to the last item of the RecyclerView"

        override fun perform(uiController: UiController, view: View) {
          val recyclerView = view as RecyclerView
          val itemCount = recyclerView.adapter?.itemCount ?: 0
          if (itemCount > 0) recyclerView.scrollToPosition(itemCount - 1)
          uiController.loopMainThreadUntilIdle()
        }
      }
    )
    testCoroutineDispatchers.runCurrent()
  }

  /**
   * Asserts that the lesson progress indicator is present in the state RecyclerView and occupies the
   * adapter position immediately above [belowViewType] (e.g. a continue button), which is where the
   * assembler places it.
   */
  private fun verifyIndicatorIsDirectlyAbove(belowViewType: StateItemViewModel.ViewType) {
    val positions = intArrayOf(-1, -1)
    val topMargins = intArrayOf(-1, -1)
    onView(withId(R.id.state_recycler_view)).perform(
      object : ViewAction {
        override fun getConstraints(): Matcher<View> = isDisplayed()

        override fun getDescription(): String =
          "find adapter positions of the lesson progress indicator and $belowViewType"

        override fun perform(uiController: UiController, view: View) {
          val recyclerView = view as RecyclerView
          val adapter = checkNotNull(recyclerView.adapter)
          val viewTypes = (0 until adapter.itemCount).map(adapter::getItemViewType)
          positions[0] = viewTypes.indexOf(LESSON_PROGRESS_INDICATOR.ordinal)
          positions[1] = viewTypes.indexOf(belowViewType.ordinal)
          topMargins[0] = (
            recyclerView.layoutManager
              ?.findViewByPosition(positions[0])
              ?.layoutParams as? MarginLayoutParams
            )?.topMargin ?: -1
          topMargins[1] = (
            recyclerView.layoutManager
              ?.findViewByPosition(positions[1])
              ?.layoutParams as? MarginLayoutParams
            )?.topMargin ?: -1
        }
      }
    )
    testCoroutineDispatchers.runCurrent()
    // The indicator must be present and sit immediately above the trailing button.
    assertThat(positions[0]).isAtLeast(0)
    assertThat(positions[1]).isEqualTo(positions[0] + 1)
    // Equal margins above the indicator and above the button place the indicator's center exactly
    // midway between the preceding content/feedback/interaction item and the button bar.
    assertThat(topMargins[0]).isGreaterThan(0)
    assertThat(topMargins[1]).isEqualTo(topMargins[0])
  }

  private fun verifyLessonProgressState(
    scenario: ActivityScenario<StateFragmentTestActivity>,
    expectedTargetPosition: Float,
    expectedLastUpdateWasAnimated: Boolean
  ) {
    scenario.onActivity { activity ->
      val indicator =
        activity.findViewById<LessonProgressIndicatorView>(R.id.lesson_progress_indicator)
      assertThat(indicator.getTargetProgressPosition())
        .isWithin(0.001f)
        .of(expectedTargetPosition)
      assertThat(indicator.getLastProgressUpdateWasAnimated())
        .isEqualTo(expectedLastUpdateWasAnimated)
    }
  }

  private fun verifyLessonProgressWasAnimated(
    scenario: ActivityScenario<StateFragmentTestActivity>,
    expectedTargetPosition: Float
  ) {
    scenario.onActivity { activity ->
      val indicator =
        activity.findViewById<LessonProgressIndicatorView>(R.id.lesson_progress_indicator)
      assertThat(indicator.getTargetProgressPosition())
        .isWithin(0.001f)
        .of(expectedTargetPosition)
      assertThat(indicator.getProgressAnimationStartCount()).isAtLeast(1)
    }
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

  private fun enableInLessonLanguageSwitching() {
    val updateProvider = profileManagementController.updateEnableInLessonQuickLanguageSwitching(
      profileId.toProfileIdPreservingZero(), allowInLessonQuickLanguageSwitching = true
    )
    monitorFactory.ensureDataProviderExecutes(updateProvider)
  }

  private fun forceDefaultLocale(locale: Locale) {
    context.applicationContext.resources.configuration.setLocale(locale)
    Locale.setDefault(locale)
  }

  private fun verifyContentContains(expectedHtml: String) {
    scrollToViewType(CONTENT)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.state_recycler_view,
        position = 0,
        targetViewId = R.id.content_text_view
      )
    ).check(matches(withText(containsString(expectedHtml))))
  }

  private fun verifyHint(hint: String) {
    scrollToViewType(NUMERIC_INPUT_INTERACTION)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.state_recycler_view,
        position = 1,
        targetViewId = R.id.numeric_input_interaction_view
      )
    ).check(matches(withHint(containsString(hint))))
  }

  private fun verifySubmitAnswerButtonIsDisabled() {
    scrollToViewType(SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).check(matches(not(isEnabled())))
  }

  private fun verifySubmitAnswerButtonIsEnabled() {
    scrollToViewType(SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
  }

  private fun verifyViewTypeIsPresent(viewType: StateItemViewModel.ViewType) {
    // Attempting to scroll to the specified view type is sufficient to verify that it's present.
    scrollToViewType(viewType)
  }

  private fun verifyAccessibilityForItemSelection(position: Int, targetViewId: Int) {
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = position,
        targetViewId = targetViewId
      )
    ).check(matches(not(isClickable())))

    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = position,
        targetViewId = targetViewId
      )
    ).check(matches(not(isFocusable())))
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyMathInteractionHasError(errorMessage: String) {
    onView(withId(R.id.math_expression_input_error)).check(matches(isDisplayed()))
    onView(withId(R.id.math_expression_input_error)).check(matches(withText(errorMessage)))

    // The submission button should now be disabled.
    verifySubmitAnswerButtonIsDisabled()
  }

  private fun setUpTestWithLanguageSwitchingFeatureOn() {
    TestPlatformParameterModule.forceLoadLessonProtosFromAssets(true)
    TestPlatformParameterModule.forceEnableFastLanguageSwitchingInLesson(true)
    setUpTest()
  }

  private fun setUpTestWithLanguageSwitchingFeatureOff() {
    TestPlatformParameterModule.forceEnableFastLanguageSwitchingInLesson(false)
    setUpTest()
  }

  private fun setUpTestWithSurveyFeatureOn() {
    TestPlatformParameterModule.forceEnableNpsSurvey(true)
    setUpTest()
  }

  private fun setUpTestWithSurveyFeatureOff() {
    TestPlatformParameterModule.forceEnableNpsSurvey(false)
    setUpTest()
  }

  private fun setUpTestWithFlashbackFeatureOn() {
    TestPlatformParameterModule.forceEnableFlashbackSupport(true)
    setUpTest()
  }
  private fun setUpTestWithFlashbackFeatureOff() {
    TestPlatformParameterModule.forceEnableFlashbackSupport(false)
    setUpTest()
  }

  private fun setUpTestWithLessonProgressFeatureOn() {
    TestPlatformParameterModule.forceEnableLessonProgressVisualization(true)
    setUpTest()
  }

  private fun setUpTestWithLessonProgressFeatureOff() {
    TestPlatformParameterModule.forceEnableLessonProgressVisualization(false)
    setUpTest()
  }

  /**
   * Simulates a restart after closing the previous activity. Espresso launches activities through
   * the instrumented application, so replace its component to reload flags and saved progress.
   */
  private fun recreateApplication(configureFlags: (() -> Unit)? = null) {
    testCoroutineDispatchers.unregisterIdlingResource()
    Intents.release()
    if (configureFlags != null) {
      TestPlatformParameterModule.reset()
      configureFlags()
    }
    ApplicationProvider.getApplicationContext<TestApplication>().recreateDaggerGraph()
    setUpTest(initializeProfiles = false)
  }

  private fun setUpTest(initializeProfiles: Boolean = true) {
    Intents.init()
    setUpTestApplicationComponent()
    testCoroutineDispatchers.registerIdlingResource()
    if (initializeProfiles) profileTestHelper.initializeProfiles()

    // Initialize Glide such that all of its executors use the same shared dispatcher pool as the
    // rest of Oppia so that thread execution can be synchronized via Oppia's test coroutine
    // dispatchers.
    val executorService = MockGlideExecutor.newTestExecutor(
      CoroutineExecutorService(backgroundDispatcher)
    )
    Glide.init(
      context,
      GlideBuilder().setDiskCacheExecutor(executorService)
        .setAnimationExecutor(executorService)
        .setSourceExecutor(executorService)
    )

    // Only initialize the Robolectric shadows when running on Robolectric (and use reflection since
    // Espresso can't load Robolectric into its classpath).
    if (isOnRobolectric()) {
      val dataSource = checkNotNull(
        createAudioDataSource(
          explorationId = FRACTIONS_EXPLORATION_ID_1, audioFileName = "content-en-ouqm7j21vt8.mp3"
        )
      ) { "Failed to create audio data source." }
      val dataSource2 = checkNotNull(
        createAudioDataSource(
          explorationId = RATIOS_EXPLORATION_ID_0, audioFileName = "content-en-057j51i2es.mp3"
        )
      ) { "Failed to create audio data source." }
      val dataSource3 = checkNotNull(
        createAudioDataSource(
          explorationId = FRACTIONS_EXPLORATION_ID_0, audioFileName = "content-en-nb3k4zuyir.mp3"
        )
      ) { "Failed to create audio data source." }
      addShadowMediaPlayerException(dataSource, IOException("Test does not have networking"))
      addShadowMediaPlayerException(dataSource2, IOException("Test does not have networking"))
      addShadowMediaPlayerException(dataSource3, IOException("Test does not have networking"))
    }
    setUpShadowMediaPlayerProvider()
  }

  private fun setUpShadowMediaPlayerProvider() {
    if (!isOnRobolectric()) return
    val classLoader = StateFragmentTest::class.java.classLoader!!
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

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun isOnRobolectric(): Boolean {
    return ApplicationProvider.getApplicationContext<TestApplication>().isOnRobolectric()
  }

  /**
   * Perform action of waiting for a specific matcher to finish. Adapted from:
   * https://stackoverflow.com/a/22563297/3689782.
   */
  private fun waitForMatch(viewMatcher: Matcher<View>, millis: Long): ViewAction {
    return object : ViewAction {
      override fun getDescription(): String {
        return "wait for a specific view with matcher <$viewMatcher> during $millis millis."
      }

      override fun getConstraints(): Matcher<View> {
        return isRoot()
      }

      override fun perform(uiController: UiController?, view: View?) {
        checkNotNull(uiController)
        uiController.loopMainThreadUntilIdle()
        val startTime = System.currentTimeMillis()
        val endTime = startTime + millis

        do {
          if (TreeIterables.breadthFirstViewTraversal(view).any { viewMatcher.matches(it) }) {
            return
          }
          uiController.loopMainThreadForAtLeast(50)
        } while (System.currentTimeMillis() < endTime)

        // Couldn't match in time.
        throw PerformException.Builder()
          .withActionDescription(description)
          .withViewDescription(HumanReadables.describe(view))
          .withCause(TimeoutException())
          .build()
      }
    }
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

  /** Returns a matcher that matches view based on non-zero width and height. */
  private class WithNonZeroDimensionsMatcher : TypeSafeMatcher<View>() {

    override fun matchesSafely(target: View): Boolean {
      val targetWidth = target.width
      val targetHeight = target.height
      return targetWidth > 0 && targetHeight > 0
    }

    override fun describeTo(description: Description) {
      description.appendText("with non-zero width and height")
    }
  }

  /**
   * Returns an action that finds a TextView containing the specific text, finds a ClickableSpan
   * within that text view that contains the specified text, then clicks it. The need for this was
   * inspired by https://stackoverflow.com/q/38314077.
   */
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

  /**
   * Returns a matcher that matches against text views with clickable spans that contain the
   * specified text.
   */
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

  private fun TextView.getClickableSpans(): List<Pair<String, ClickableSpan>> {
    val viewText = text as Spanned
    return getSpans<ClickableSpan>().map {
      viewText.subSequence(viewText.getSpanStart(it), viewText.getSpanEnd(it)).toString() to it
    }
  }

  private inline fun <reified T : Any> TextView.getSpans(): List<T> = (text as Spanned).getSpans()

  private inline fun <reified T : Any> Spanned.getSpans(): List<T> =
    getSpans(/* start= */ 0, /* end= */ length, T::class.java).toList()

  private fun List<Pair<String, ClickableSpan>>.findMatchingTextOrNull(
    text: String
  ): ClickableSpan? {
    return find { text in it.first }?.second
  }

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
      HintsAndSolutionConfigFastShowTestModule::class,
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
      TestImageLoaderModule::class,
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
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder

      fun build(): TestApplicationComponent
    }

    fun inject(stateFragmentTest: StateFragmentTest)

    @IsOnRobolectric
    fun isOnRobolectric(): Boolean
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private var component = createTestApplicationComponent()

    fun recreateDaggerGraph() {
      component = createTestApplicationComponent()
    }

    private fun createTestApplicationComponent(): TestApplicationComponent {
      return DaggerStateFragmentTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build()
    }

    fun inject(stateFragmentTest: StateFragmentTest) = component.inject(stateFragmentTest)

    fun isOnRobolectric(): Boolean = component.isOnRobolectric()

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }

  private companion object {
    // Date & time: Wed Apr 24 2019 08:22:03 GMT.
    private const val EARLY_MORNING_UTC_TIMESTAMP_MILLIS = 1556094123000

    // Date & time: Wed Apr 24 2019 10:30:12 GMT.
    private const val MID_MORNING_UTC_TIMESTAMP_MILLIS = 1556101812000

    // Date & time: Tue Apr 23 2019 14:22:00 GMT.
    private const val AFTERNOON_UTC_TIMESTAMP_MILLIS = 1556029320000

    // Date & time: Tue Apr 23 2019 21:26:12 GMT.
    private const val EVENING_UTC_TIMESTAMP_MILLIS = 1556054772000

    // Date & time: Tue Apr 23 2019 23:22:00 GMT.
    private const val LATE_NIGHT_UTC_TIMESTAMP_MILLIS = 1556061720000

    // Exploration play through time less than the required 5 min
    private const val SESSION_LENGTH_SHORT = 120000L

    // Exploration play through time greater than the required 5 min
    private const val SESSION_LENGTH_LONG = 360000L
  }
}
