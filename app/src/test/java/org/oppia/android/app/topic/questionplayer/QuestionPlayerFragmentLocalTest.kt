package org.oppia.android.app.topic.questionplayer

import android.app.Application
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToHolder
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToPosition
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
import dagger.Module
import dagger.Provides
import org.hamcrest.BaseMatcher
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.not
import org.hamcrest.Description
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
import org.oppia.android.app.hintsandsolution.HintsAndSolutionDialogFragment
import org.oppia.android.app.hintsandsolution.HintsAndSolutionListener
import org.oppia.android.app.hintsandsolution.RevealHintListener
import org.oppia.android.app.hintsandsolution.RevealSolutionInterface
import org.oppia.android.app.hintsandsolution.TAG_REVEAL_SOLUTION_DIALOG
import org.oppia.android.app.model.HelpIndex
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.ReadingTextSize
import org.oppia.android.app.model.State
import org.oppia.android.app.model.WrittenTranslationContext
import org.oppia.android.app.player.exploration.TAG_HINTS_AND_SOLUTION_DIALOG
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTINUE_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.TEXT_INPUT_INTERACTION
import org.oppia.android.app.player.state.listener.RouteToHintsAndSolutionListener
import org.oppia.android.app.player.state.listener.StateKeyboardButtonListener
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.testing.activity.TestActivity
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
import org.oppia.android.domain.question.InternalMasteryMultiplyFactor
import org.oppia.android.domain.question.InternalScoreMultiplyFactor
import org.oppia.android.domain.question.MaxMasteryGainPerQuestion
import org.oppia.android.domain.question.MaxMasteryLossPerQuestion
import org.oppia.android.domain.question.MaxScorePerQuestion
import org.oppia.android.domain.question.QuestionCountPerTrainingSession
import org.oppia.android.domain.question.QuestionTrainingController
import org.oppia.android.domain.question.QuestionTrainingSeed
import org.oppia.android.domain.question.ViewHintMasteryPenalty
import org.oppia.android.domain.question.ViewHintScorePenalty
import org.oppia.android.domain.question.WrongAnswerMasteryPenalty
import org.oppia.android.domain.question.WrongAnswerScorePenalty
import org.oppia.android.domain.topic.TEST_SKILL_ID_0
import org.oppia.android.domain.topic.TEST_SKILL_ID_1
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.data.DataProviderTestMonitor
import org.oppia.android.testing.espresso.EditTextInputAction.appendText
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.profile.ProfileTestHelper
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.html.HtmlParserEntityTypeModule
import org.oppia.android.util.parser.image.GlideImageLoaderModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

// With the seed below, this skill's session starts with a text input question that has one hint
// and a solution (correct answer: "1/2"), followed by a second text input question.
private val SOLUTION_SKILL_ID_LIST = listOf(TEST_SKILL_ID_1)

// With the seed below, this skill's session starts with a multiple choice question that has two
// hints and no solution.
private val TWO_HINTS_SKILL_ID_LIST = listOf(TEST_SKILL_ID_0, TEST_SKILL_ID_1)

// Positions in the hints & solution dialog. The solution (if any) comes right after the hints, and
// the list always ends with a "return to lesson" item.
private const val SOLUTION_POSITION = 1
private const val SECOND_HINT_POSITION = 1
private const val TWO_HINTS_LAST_POSITION = 2

/**
 * Tests for [QuestionPlayerFragment] that can only be run locally, e.g. using Robolectric, and not
 * on an emulator. These cover hint & solution timing, which needs precise control of the clock.
 */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(
  application = QuestionPlayerFragmentLocalTest.TestApplication::class,
  qualifiers = "port-xxhdpi"
)
class QuestionPlayerFragmentLocalTest {
  @get:Rule
  val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()

  @Inject
  lateinit var profileTestHelper: ProfileTestHelper

  @Inject
  lateinit var testCoroutineDispatchers: TestCoroutineDispatchers

  @Inject
  lateinit var context: Context

  @Inject
  lateinit var questionTrainingController: QuestionTrainingController

  @Inject
  lateinit var monitorFactory: DataProviderTestMonitor.Factory

  private val profileId = LegacyProfileId.newBuilder().apply { internalId = 1 }.build()

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    profileTestHelper.initializeProfiles()
  }

  @Test
  fun testQuestionPlayer_loadQuestion_hintBulbIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      onView(withId(R.id.hint_bulb)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_wait30seconds_hintBulbIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))

      onView(withId(R.id.hint_bulb)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_wait60seconds_hintBulbIsDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      onView(withId(R.id.hint_bulb)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_wait60seconds_newHintDotIsDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      onView(withId(R.id.dot_hint)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_wait60seconds_canViewOneHint() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      openHintsAndSolutionsDialog()

      onView(withText("Hint 1")).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_submitOneWrongAnswer_wait10seconds_hintBulbIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      submitWrongTextInputAnswer()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(10))

      onView(withId(R.id.hint_bulb)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_submitTwoWrongAnswers_hintBulbIsDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      submitWrongTextInputAnswer()
      submitWrongTextInputAnswer()

      onView(withId(R.id.hint_bulb)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_submitTwoWrongAnswers_canViewOneHint() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      submitWrongTextInputAnswer()
      submitWrongTextInputAnswer()

      openHintsAndSolutionsDialog()

      onView(withText("Hint 1")).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_newHintDotIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      onView(withId(R.id.dot_hint)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_hintBulbIsStillDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      onView(withId(R.id.hint_bulb)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_wait10seconds_solutionIsNotAvailable() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(10))
      openHintsAndSolutionsDialog()

      scrollToSolution()
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(doesNotExist())
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_wait30seconds_canViewSolution() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()

      scrollToSolution()
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_wait30seconds_newHintDotIsDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))

      onView(withId(R.id.dot_hint)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_submitWrongAnswer_wait10seconds_canViewSolution() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()

      submitWrongTextInputAnswer()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(10))
      openHintsAndSolutionsDialog()

      scrollToSolution()
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_dialogKeptOpen_wait30seconds_solutionIsNotAvailable() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)

      // The hint timer is paused while the hints & solution dialog is open.
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      closeHintsAndSolutionsDialog()
      openHintsAndSolutionsDialog()

      scrollToSolution()
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(doesNotExist())
    }
  }

  @Test
  fun testQuestionPlayer_viewHint_dialogKeptOpen_closeDialog_wait30seconds_canViewSolution() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      closeHintsAndSolutionsDialog()

      // The paused timer resumes once the dialog is closed.
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()

      scrollToSolution()
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_solutionAvailable_clickShowSolution_showsConfirmationDialog() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      produceAndViewFirstHint()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()

      showRevealSolutionDialog()

      onView(withText("This will show the solution. Are you sure?"))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_revealSolutionDialog_clickReveal_solutionIsRevealed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use { scenario ->
      produceAndViewFirstHint()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()
      showRevealSolutionDialog()

      clickConfirmRevealSolutionButton(scenario)

      onView(withSubstring("A half is 1/2 of something"))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_revealSolutionDialog_clickReveal_showSolutionButtonIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use { scenario ->
      produceAndViewFirstHint()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()
      showRevealSolutionDialog()

      clickConfirmRevealSolutionButton(scenario)

      onView(withId(R.id.show_solution_button))
        .inRoot(isDialog())
        .check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_revealSolutionDialog_clickCancel_solutionIsNotRevealed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use { scenario ->
      produceAndViewFirstHint()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()
      showRevealSolutionDialog()

      clickCancelInRevealSolutionDialog(scenario)

      onView(withId(R.id.show_solution_button))
        .inRoot(isDialog())
        .check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_revealSolution_closeDialog_newHintDotIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use { scenario ->
      produceAndViewFirstHint()
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()
      showRevealSolutionDialog()
      clickConfirmRevealSolutionButton(scenario)

      closeHintsAndSolutionsDialog()

      onView(withId(R.id.dot_hint)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_hintAvailable_submitCorrectAnswer_hintBulbIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      submitTextInputAnswer("1/2")

      onView(withId(R.id.hint_bulb)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_hintAvailable_moveToNextQuestion_hintBulbIsNotDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
      submitTextInputAnswer("1/2")

      clickContinueNavigationButton()

      onView(withId(R.id.hint_bulb)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_moveToNextQuestion_wait60seconds_hintBulbIsDisplayed() {
    launchForSkillList(SOLUTION_SKILL_ID_LIST).use {
      submitTextInputAnswer("1/2")
      clickContinueNavigationButton()

      // Each question starts its own hint timer.
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      onView(withId(R.id.hint_bulb)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_questionWithTwoHints_viewFirstHint_wait30seconds_canViewSecondHint() {
    launchForSkillList(TWO_HINTS_SKILL_ID_LIST).use {
      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
      openHintsAndSolutionsDialog()
      pressRevealHintButton(hintPosition = 0)
      closeHintsAndSolutionsDialog()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
      openHintsAndSolutionsDialog()

      scrollToHintsDialogPosition(SECOND_HINT_POSITION)
      onView(withText("Hint 2")).inRoot(isDialog()).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_questionWithoutSolution_viewAllHints_wait60seconds_newHintDotIsNotShown() {
    launchForSkillList(TWO_HINTS_SKILL_ID_LIST).use {
      viewBothHintsOfTwoHintQuestion()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))

      // Everything is revealed, so there's nothing new to show.
      onView(withId(R.id.dot_hint)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_questionWithoutSolution_viewAllHints_wait60seconds_noSolutionIsShown() {
    launchForSkillList(TWO_HINTS_SKILL_ID_LIST).use {
      viewBothHintsOfTwoHintQuestion()

      testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
      openHintsAndSolutionsDialog()

      scrollToHintsDialogPosition(TWO_HINTS_LAST_POSITION)
      onView(withId(R.id.show_solution_button)).inRoot(isDialog()).check(doesNotExist())
    }
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun launchForSkillList(
    skillIdList: List<String>
  ): ActivityScenario<QuestionPlayerFragmentTestActivity> {
    // The session is started here since starting it is the hosting activity's job.
    monitorFactory.waitForNextSuccessfulResult(
      questionTrainingController.startQuestionTrainingSession(profileId, skillIdList)
    )
    TestActivity.registerWithPackageManager<QuestionPlayerFragmentTestActivity>(context)
    val scenario = ActivityScenario.launch<QuestionPlayerFragmentTestActivity>(
      Intent(context, QuestionPlayerFragmentTestActivity::class.java)
    )
    scenario.onActivity { activity ->
      activity.supportFragmentManager.beginTransaction()
        .add(
          R.id.test_fragment_placeholder,
          QuestionPlayerFragment.newInstance(profileId, ReadingTextSize.MEDIUM_TEXT_SIZE),
          TAG_QUESTION_PLAYER_FRAGMENT
        )
        // Loads each question's state for the hints & solution dialog.
        .add(R.id.test_fragment_placeholder, HintsAndSolutionQuestionManagerFragment())
        .commitNow()
    }
    testCoroutineDispatchers.runCurrent()
    onView(withId(R.id.question_recycler_view)).check(matches(isDisplayed()))
    return scenario
  }

  /** Makes the first hint available by waiting, then reveals it and closes the dialog. */
  private fun produceAndViewFirstHint() {
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
    openHintsAndSolutionsDialog()
    pressRevealHintButton(hintPosition = 0)
    closeHintsAndSolutionsDialog()
  }

  /** Views both hints of the first [TWO_HINTS_SKILL_ID_LIST] question, then closes the dialog. */
  private fun viewBothHintsOfTwoHintQuestion() {
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(60))
    openHintsAndSolutionsDialog()
    pressRevealHintButton(hintPosition = 0)
    closeHintsAndSolutionsDialog()
    testCoroutineDispatchers.advanceTimeBy(TimeUnit.SECONDS.toMillis(30))
    openHintsAndSolutionsDialog()
    pressRevealHintButton(hintPosition = SECOND_HINT_POSITION)
    closeHintsAndSolutionsDialog()
  }

  private fun submitWrongTextInputAnswer() = submitTextInputAnswer("1")

  private fun submitTextInputAnswer(text: String) {
    typeTextInput(text)
    clickSubmitAnswerButton()
  }

  private fun typeTextInput(text: String) {
    scrollToViewType(TEXT_INPUT_INTERACTION)
    onView(withId(R.id.text_input_interaction_view))
      .perform(clearText(), appendText(text), closeSoftKeyboard())
    testCoroutineDispatchers.runCurrent()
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

  private fun openHintsAndSolutionsDialog() {
    onView(withId(R.id.hints_and_solution_fragment_container)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun closeHintsAndSolutionsDialog() {
    pressBack()
    testCoroutineDispatchers.runCurrent()
  }

  private fun pressRevealHintButton(hintPosition: Int) {
    scrollToHintsDialogPosition(hintPosition)
    onView(allOf(withId(R.id.reveal_hint_button), isDisplayed()))
      .inRoot(isDialog())
      .perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun scrollToSolution() = scrollToHintsDialogPosition(SOLUTION_POSITION)

  private fun scrollToHintsDialogPosition(position: Int) {
    onView(withId(R.id.hints_and_solution_recycler_view))
      .inRoot(isDialog())
      .perform(scrollToPosition<RecyclerView.ViewHolder>(position))
    testCoroutineDispatchers.runCurrent()
  }

  private fun showRevealSolutionDialog() {
    scrollToSolution()
    onView(allOf(withId(R.id.show_solution_button), isDisplayed()))
      .inRoot(isDialog())
      .perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickConfirmRevealSolutionButton(
    scenario: ActivityScenario<QuestionPlayerFragmentTestActivity>
  ) = clickRevealSolutionDialogButton(scenario, android.R.id.button1)

  private fun clickCancelInRevealSolutionDialog(
    scenario: ActivityScenario<QuestionPlayerFragmentTestActivity>
  ) = clickRevealSolutionDialogButton(scenario, android.R.id.button2)

  private fun clickRevealSolutionDialogButton(
    scenario: ActivityScenario<QuestionPlayerFragmentTestActivity>,
    buttonId: Int
  ) {
    // See https://github.com/robolectric/robolectric/issues/5158 for context: Espresso clicks on
    // alert dialog buttons don't reach their click listeners in Robolectric, so click directly.
    scenario.onActivity { activity ->
      val hintsAndSolutionDialogFragment =
        activity.supportFragmentManager.findFragmentByTag(TAG_HINTS_AND_SOLUTION_DIALOG)
      val revealSolutionDialogFragment =
        hintsAndSolutionDialogFragment?.childFragmentManager?.findFragmentByTag(
          TAG_REVEAL_SOLUTION_DIALOG
        ) as? DialogFragment
      val button = revealSolutionDialogFragment?.dialog?.findViewById<View>(buttonId)
      assertThat(button).isNotNull()
      assertThat(button?.performClick()).isTrue()
    }
    testCoroutineDispatchers.runCurrent()
  }

  private fun scrollToViewType(viewType: StateItemViewModel.ViewType) {
    onView(withId(R.id.question_recycler_view))
      .perform(scrollToHolder(StateViewHolderTypeMatcher(viewType)))
    testCoroutineDispatchers.runCurrent()
  }

  /**
   * [BaseMatcher] that matches against the first occurrence of the specified view holder type in
   * the question player's RecyclerView.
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

  /**
   * Hosts [QuestionPlayerFragment] in place of [QuestionPlayerActivity], with the same hints &
   * solution dialog wiring.
   */
  class QuestionPlayerFragmentTestActivity :
    TestActivity(),
    RouteToHintsAndSolutionListener,
    HintsAndSolutionQuestionManagerListener,
    HintsAndSolutionListener,
    RevealHintListener,
    RevealSolutionInterface,
    StateKeyboardButtonListener {
    private lateinit var state: State
    private lateinit var writtenTranslationContext: WrittenTranslationContext

    override fun onQuestionStateLoaded(
      state: State,
      writtenTranslationContext: WrittenTranslationContext
    ) {
      this.state = state
      this.writtenTranslationContext = writtenTranslationContext
    }

    override fun routeToHintsAndSolution(id: String, helpIndex: HelpIndex) {
      if (getHintsAndSolutionDialog() == null) {
        HintsAndSolutionDialogFragment.newInstance(id, state, helpIndex, writtenTranslationContext)
          .showNow(supportFragmentManager, TAG_HINTS_AND_SOLUTION_DIALOG)
      }
    }

    override fun dismiss() {
      getHintsAndSolutionDialog()?.dismiss()
    }

    override fun pauseHints() = getQuestionPlayerFragment().pauseHints()

    override fun resumeHints() = getQuestionPlayerFragment().resumeHints()

    override fun revealHint(hintIndex: Int) = getQuestionPlayerFragment().revealHint(hintIndex)

    override fun revealSolution() = getQuestionPlayerFragment().revealSolution()

    override fun onEditorAction(actionCode: Int) {}

    private fun getQuestionPlayerFragment() =
      supportFragmentManager.findFragmentByTag(TAG_QUESTION_PLAYER_FRAGMENT)
        as QuestionPlayerFragment

    private fun getHintsAndSolutionDialog() =
      supportFragmentManager.findFragmentByTag(TAG_HINTS_AND_SOLUTION_DIALOG)
        as? HintsAndSolutionDialogFragment
  }

  @Module
  class QuestionPlayerFragmentLocalTestModule {
    @Provides
    @QuestionCountPerTrainingSession
    fun provideQuestionCountPerTrainingSession(): Int = 3

    // Ensure that the question seed is consistent for all runs of the tests to keep question order
    // predictable.
    @Provides
    @QuestionTrainingSeed
    fun provideQuestionTrainingSeed(): Long = 1

    @Provides
    @ViewHintScorePenalty
    fun provideViewHintScorePenalty(): Int = 1

    @Provides
    @WrongAnswerScorePenalty
    fun provideWrongAnswerScorePenalty(): Int = 1

    @Provides
    @MaxScorePerQuestion
    fun provideMaxScorePerQuestion(): Int = 10

    @Provides
    @InternalScoreMultiplyFactor
    fun provideInternalScoreMultiplyFactor(): Int = 10

    @Provides
    @MaxMasteryGainPerQuestion
    fun provideMaxMasteryGainPerQuestion(): Int = 10

    @Provides
    @MaxMasteryLossPerQuestion
    fun provideMaxMasteryLossPerQuestion(): Int = -10

    @Provides
    @ViewHintMasteryPenalty
    fun provideViewHintMasteryPenalty(): Int = 2

    @Provides
    @WrongAnswerMasteryPenalty
    fun provideWrongAnswerMasteryPenalty(): Int = 5

    @Provides
    @InternalMasteryMultiplyFactor
    fun provideInternalMasteryMultiplyFactor(): Int = 100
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
      QuestionPlayerFragmentLocalTestModule::class,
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

    fun inject(questionPlayerFragmentLocalTest: QuestionPlayerFragmentLocalTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerQuestionPlayerFragmentLocalTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(questionPlayerFragmentLocalTest: QuestionPlayerFragmentLocalTest) {
      component.inject(questionPlayerFragmentLocalTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
