package org.oppia.android.app.topic.questionplayer

import android.app.Application
import android.content.Context
import android.content.Intent
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.scrollToHolder
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.load.engine.executor.MockGlideExecutor
import com.google.common.truth.Truth.assertThat
import dagger.Component
import dagger.Module
import dagger.Provides
import kotlinx.coroutines.CoroutineDispatcher
import org.hamcrest.BaseMatcher
import org.hamcrest.CoreMatchers.containsString
import org.hamcrest.CoreMatchers.not
import org.hamcrest.Description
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
import org.oppia.android.app.model.HelpIndex
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.OppiaLanguage
import org.oppia.android.app.model.ReadingTextSize
import org.oppia.android.app.model.WrittenTranslationLanguageSelection
import org.oppia.android.app.player.state.itemviewmodel.SplitScreenInteractionModule
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTENT
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.CONTINUE_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.FEEDBACK
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.NUMERIC_INPUT_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.REPLAY_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.RETURN_TO_TOPIC_NAVIGATION_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SELECTION_INTERACTION
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMITTED_ANSWER
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.ViewType.TEXT_INPUT_INTERACTION
import org.oppia.android.app.player.state.listener.RouteToHintsAndSolutionListener
import org.oppia.android.app.player.state.listener.StateKeyboardButtonListener
import org.oppia.android.app.player.stopplaying.RestartPlayingSessionListener
import org.oppia.android.app.player.stopplaying.StopStatePlayingSessionListener
import org.oppia.android.app.recyclerview.RecyclerViewMatcher.Companion.atPositionOnView
import org.oppia.android.app.shim.ViewBindingShimModule
import org.oppia.android.app.test.R
import org.oppia.android.app.testing.activity.TestActivity
import org.oppia.android.app.translation.testing.ActivityRecreatorTestModule
import org.oppia.android.app.utility.ProgressMatcher.Companion.withProgress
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
import org.oppia.android.domain.topic.FRACTIONS_SKILL_ID_0
import org.oppia.android.domain.topic.TEST_SKILL_ID_2
import org.oppia.android.domain.translation.TranslationController
import org.oppia.android.domain.workmanager.WorkManagerConfigurationModule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.data.DataProviderTestMonitor
import org.oppia.android.testing.espresso.EditTextInputAction.appendText
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.profile.ProfileTestHelper
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.CoroutineExecutorService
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
import org.oppia.android.util.profile.toProfileIdPreservingZero
import org.oppia.android.util.threading.BackgroundDispatcher
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

// With the seed below, this skill's session is: a multiple choice question (option 2 is correct),
// then a text input question (correct answer "1/4"), then a text input question (correct "3/4").
private val FRACTIONS_SKILL_ID_LIST = listOf(FRACTIONS_SKILL_ID_0)
private const val CORRECT_OPTION_TEXT = "Amir needs to divide the picture"
private const val WRONG_OPTION_TEXT = "two of them are white"

// With the seed below, this skill's session starts with a numeric input question (correct
// answer: 3).
private val NUMERIC_SKILL_ID_LIST = listOf(TEST_SKILL_ID_2)

/**
 * Tests for [QuestionPlayerFragment]: answering questions, feedback, navigation through a practice
 * session, and content localization. Hint and solution timing is covered in
 * QuestionPlayerFragmentLocalTest since it needs fine-grained control over the clock.
 */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = QuestionPlayerFragmentTest.TestApplication::class, qualifiers = "port-xxhdpi")
class QuestionPlayerFragmentTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()

  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers
  @Inject lateinit var profileTestHelper: ProfileTestHelper
  @Inject lateinit var context: Context
  @Inject lateinit var translationController: TranslationController
  @Inject lateinit var monitorFactory: DataProviderTestMonitor.Factory
  @Inject lateinit var questionTrainingController: QuestionTrainingController
  @field:[Inject BackgroundDispatcher]
  lateinit var backgroundCoroutineDispatcher: CoroutineDispatcher

  private val profileId = LegacyProfileId.newBuilder().apply { internalId = 1 }.build()

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    testCoroutineDispatchers.registerIdlingResource()
    profileTestHelper.initializeProfiles()
    // Initialize Glide such that all of its executors use the same shared dispatcher pool as the
    // rest of Oppia so that thread execution can be synchronized via Oppia's test coroutine
    // dispatchers.
    val executorService = MockGlideExecutor.newTestExecutor(
      CoroutineExecutorService(backgroundCoroutineDispatcher)
    )
    Glide.init(
      context,
      GlideBuilder().setDiskCacheExecutor(executorService)
        .setAnimationExecutor(executorService)
        .setSourceExecutor(executorService)
    )
  }

  @After
  fun tearDown() {
    TestPlatformParameterModule.reset()
    testCoroutineDispatchers.unregisterIdlingResource()
  }

  /* Session progress. */

  @Test
  fun testQuestionPlayer_firstQuestion_progressTextIsQuestionOneOfThree() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      onView(withId(R.id.question_progress_text)).check(matches(withText("Question 1 of 3")))
    }
  }

  @Test
  fun testQuestionPlayer_firstQuestion_progressBarIsAtOneThird() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      onView(withId(R.id.question_progress_bar)).check(matches(withProgress(33)))
    }
  }

  @Test
  fun testQuestionPlayer_answerFirstQuestion_clickContinue_progressTextIsQuestionTwoOfThree() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)
      clickContinueNavigationButton()

      onView(withId(R.id.question_progress_text)).check(matches(withText("Question 2 of 3")))
    }
  }

  @Test
  fun testQuestionPlayer_answerFirstQuestion_clickContinue_progressBarIsAtTwoThirds() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)
      clickContinueNavigationButton()

      onView(withId(R.id.question_progress_bar)).check(matches(withProgress(66)))
    }
  }

  @Test
  fun testQuestionPlayer_answerFirstQuestion_beforeContinue_progressTextIsUnchanged() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)

      onView(withId(R.id.question_progress_text)).check(matches(withText("Question 1 of 3")))
    }
  }

  @Test
  fun testQuestionPlayer_firstQuestion_endSessionHeaderIsNotDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      onView(withId(R.id.end_session_header_text_view)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_firstQuestion_endSessionBodyIsNotDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      onView(withId(R.id.end_session_body_text_view)).check(matches(not(isDisplayed())))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_progressTextIsComplete() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFractionsSession()

      onView(withId(R.id.question_progress_text)).check(matches(withText("Complete")))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_endSessionHeaderIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFractionsSession()

      onView(withId(R.id.end_session_header_text_view)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_endSessionBodyIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFractionsSession()

      onView(withId(R.id.end_session_body_text_view)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_replayButtonIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFractionsSession()

      scrollToViewType(REPLAY_NAVIGATION_BUTTON)
      onView(withId(R.id.replay_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_returnToTopicButtonIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFractionsSession()

      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_clickReplay_asksActivityToRestartSession() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use { scenario ->
      playThroughFractionsSession()

      scrollToViewType(REPLAY_NAVIGATION_BUTTON)
      onView(withId(R.id.replay_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      scenario.onActivity { activity -> assertThat(activity.wasSessionRestarted).isTrue() }
    }
  }

  @Test
  fun testQuestionPlayer_finishSession_clickReturnToTopic_asksActivityToStopSession() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use { scenario ->
      playThroughFractionsSession()

      scrollToViewType(RETURN_TO_TOPIC_NAVIGATION_BUTTON)
      onView(withId(R.id.return_to_topic_button)).perform(click())
      testCoroutineDispatchers.runCurrent()

      scenario.onActivity { activity -> assertThat(activity.wasSessionStopped).isTrue() }
    }
  }

  /* Answer submission & feedback. */

  @Test
  fun testQuestionPlayer_selectionInteraction_submitWithoutAnswer_showsEmptyInputError() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      clickSubmitAnswerButton()

      scrollToViewType(SELECTION_INTERACTION)
      onView(withId(R.id.selection_input_error))
        .check(matches(withText(R.string.selection_error_empty_input)))
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitCorrectAnswer_continueButtonIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitCorrectAnswer_feedbackIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(withText(containsString("Amir can divide the picture into 4 equal triangles")))
      )
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitCorrectAnswer_submitButtonIsRemoved() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(doesNotExist())
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitWrongAnswer_feedbackIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 1, expectedOptionText = WRONG_OPTION_TEXT)

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view)).check(
        matches(withText(containsString("Amir is trying to write down the fraction")))
      )
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitWrongAnswer_continueButtonIsNotDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 1, expectedOptionText = WRONG_OPTION_TEXT)

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(doesNotExist())
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitWrongAnswer_submitButtonIsEnabled() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 1, expectedOptionText = WRONG_OPTION_TEXT)

      // As in explorations, the learner can retry right away (submitting nothing shows an error).
      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testQuestionPlayer_selectionInteraction_submitWrongThenCorrectAnswer_continueIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      submitMultipleChoiceAnswer(optionPosition = 1, expectedOptionText = WRONG_OPTION_TEXT)

      submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_submitCorrectAnswer_continueButtonIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/4")

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_submitAnswer_submittedAnswerIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/4")

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/4")))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_submitWrongAnswer_feedbackIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/5")

      scrollToViewType(FEEDBACK)
      onView(withId(R.id.feedback_text_view))
        .check(matches(withText(containsString("No, that's not correct."))))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_submitWrongAnswer_submitButtonIsEnabled() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/5")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.submit_answer_button)).check(matches(isEnabled()))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_submitWrongThenCorrectAnswer_continueButtonIsDisplayed() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()
      submitTextInputAnswer("1/5")

      submitTextInputAnswer("1/4")

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_textInput_pressKeyboardDone_submitsAnswer() {
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use { scenario ->
      playThroughFirstFractionsQuestion()
      typeTextInput("1/4")

      scenario.onActivity { activity ->
        activity.findViewById<TextView>(R.id.text_input_interaction_view)
          .onEditorAction(EditorInfo.IME_ACTION_DONE)
      }
      testCoroutineDispatchers.runCurrent()

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_numericInput_submitCorrectAnswer_continueButtonIsDisplayed() {
    launchForSkillList(NUMERIC_SKILL_ID_LIST).use {
      submitNumericInputAnswer("3")

      scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(matches(isDisplayed()))
    }
  }

  @Test
  fun testQuestionPlayer_numericInput_submitAnswer_submittedAnswerIsDisplayed() {
    launchForSkillList(NUMERIC_SKILL_ID_LIST).use {
      submitNumericInputAnswer("3")

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("3")))
    }
  }

  @Test
  fun testQuestionPlayer_numericInput_submitWrongAnswer_continueButtonIsNotDisplayed() {
    launchForSkillList(NUMERIC_SKILL_ID_LIST).use {
      submitNumericInputAnswer("4")

      scrollToViewType(SUBMIT_ANSWER_BUTTON)
      onView(withId(R.id.continue_navigation_button)).check(doesNotExist())
    }
  }

  /* Multi-language & localization tests. */

  @Test
  fun testQuestionPlayer_arabicContentLang_thenEnglish_contentIsInEnglish() {
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      verifyContentContains("Amir says the shaded black part")
    }
  }

  @Test
  fun testQuestionPlayer_english_textInput_submitAnswer_answerMatchesSubmission() {
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/5")

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/5")))
    }
  }

  @Test
  fun testQuestionPlayer_arabic_textInput_submitAnswer_answerMatchesSubmission() {
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()

      submitTextInputAnswer("1/5")

      // Arabic shouldn't change how text answers are displayed.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/5")))
    }
  }

  @Test
  fun testQuestionPlayer_arabic_textInput_submitAnswer_switchToEnglish_answerDoesNotChange() {
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForSkillList(FRACTIONS_SKILL_ID_LIST).use {
      playThroughFirstFractionsQuestion()
      submitTextInputAnswer("1/5")

      updateContentLanguage(profileId, OppiaLanguage.ENGLISH)

      // Text answers are never translated, so switching languages shouldn't change the answer.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("1/5")))
    }
  }

  @Test
  fun testQuestionPlayer_english_numericInput_submitAnswer_answerMatchesSubmission() {
    updateContentLanguage(profileId, OppiaLanguage.ENGLISH)
    launchForSkillList(NUMERIC_SKILL_ID_LIST).use {
      submitNumericInputAnswer("4")

      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("4")))
    }
  }

  @Test
  fun testQuestionPlayer_arabic_numericInput_submitAnswer_answerMatchesSubmission() {
    updateContentLanguage(profileId, OppiaLanguage.ARABIC)
    launchForSkillList(NUMERIC_SKILL_ID_LIST).use {
      submitNumericInputAnswer("4")

      // Arabic shouldn't change how numeric answers are displayed.
      scrollToViewType(SUBMITTED_ANSWER)
      onView(withId(R.id.submitted_answer_text_view)).check(matches(withText("4")))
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
      activity.supportFragmentManager.beginTransaction().add(
        R.id.test_fragment_placeholder,
        QuestionPlayerFragment.newInstance(profileId, ReadingTextSize.MEDIUM_TEXT_SIZE),
        TAG_QUESTION_PLAYER_FRAGMENT
      ).commitNow()
    }
    testCoroutineDispatchers.runCurrent()
    onView(withId(R.id.question_recycler_view)).check(matches(isDisplayed()))
    return scenario
  }

  private fun playThroughFirstFractionsQuestion() {
    submitMultipleChoiceAnswer(optionPosition = 2, expectedOptionText = CORRECT_OPTION_TEXT)
    clickContinueNavigationButton()
  }

  private fun playThroughFractionsSession() {
    playThroughFirstFractionsQuestion()
    submitTextInputAnswer("1/4")
    clickContinueNavigationButton()
    submitTextInputAnswer("3/4")
    clickContinueNavigationButton()
  }

  private fun clickContinueNavigationButton() {
    scrollToViewType(CONTINUE_NAVIGATION_BUTTON)
    onView(withId(R.id.continue_navigation_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun clickSubmitAnswerButton() {
    scrollToViewType(SUBMIT_ANSWER_BUTTON)
    onView(withId(R.id.submit_answer_button)).perform(click())
    testCoroutineDispatchers.runCurrent()
  }

  private fun submitTextInputAnswer(text: String) {
    typeTextInput(text)
    clickSubmitAnswerButton()
  }

  private fun typeTextInput(text: String) {
    scrollToViewType(TEXT_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.text_input_interaction_view)
  }

  private fun submitNumericInputAnswer(text: String) {
    scrollToViewType(NUMERIC_INPUT_INTERACTION)
    typeTextIntoInteraction(text, interactionViewId = R.id.numeric_input_interaction_view)
    clickSubmitAnswerButton()
  }

  private fun typeTextIntoInteraction(text: String, interactionViewId: Int) {
    onView(withId(interactionViewId)).perform(
      // Replace rather than append so that a retry after a wrong answer starts from empty input.
      clearText(),
      appendText(text),
      closeSoftKeyboard()
    )
    testCoroutineDispatchers.runCurrent()
  }

  private fun submitMultipleChoiceAnswer(optionPosition: Int, expectedOptionText: String) {
    scrollToViewType(SELECTION_INTERACTION)
    // First, check that the option matches what's expected by the test.
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_content_text_view
      )
    ).check(matches(withText(containsString(expectedOptionText))))
    // Then, click on it and submit.
    onView(
      atPositionOnView(
        recyclerViewId = R.id.selection_interaction_recyclerview,
        position = optionPosition,
        targetViewId = R.id.multiple_choice_radio_button
      )
    ).perform(click())
    testCoroutineDispatchers.runCurrent()
    clickSubmitAnswerButton()
  }

  private fun updateContentLanguage(profileId: LegacyProfileId, language: OppiaLanguage) {
    val updateProvider = translationController.updateWrittenTranslationContentLanguage(
      profileId.toProfileIdPreservingZero(),
      WrittenTranslationLanguageSelection.newBuilder().apply {
        selectedLanguage = language
      }.build()
    )
    monitorFactory.waitForNextSuccessfulResult(updateProvider)
    testCoroutineDispatchers.runCurrent()
  }

  private fun verifyContentContains(expectedHtml: String) {
    scrollToViewType(CONTENT)
    onView(
      atPositionOnView(
        recyclerViewId = R.id.question_recycler_view,
        position = 0,
        targetViewId = R.id.content_text_view
      )
    ).check(matches(withText(containsString(expectedHtml))))
  }

  private fun scrollToViewType(viewType: StateItemViewModel.ViewType) {
    onView(withId(R.id.question_recycler_view)).perform(
      scrollToHolder(StateViewHolderTypeMatcher(viewType))
    )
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
   * Hosts [QuestionPlayerFragment] in place of [QuestionPlayerActivity], recording the session
   * requests that the fragment makes to its activity.
   */
  class QuestionPlayerFragmentTestActivity :
    TestActivity(),
    RouteToHintsAndSolutionListener,
    RestartPlayingSessionListener,
    StopStatePlayingSessionListener,
    StateKeyboardButtonListener {
    var wasSessionRestarted = false
    var wasSessionStopped = false

    override fun routeToHintsAndSolution(id: String, helpIndex: HelpIndex) {}

    override fun restartSession() {
      wasSessionRestarted = true
    }

    override fun stopSession() {
      wasSessionStopped = true
    }

    override fun onEditorAction(actionCode: Int) {
      if (actionCode == EditorInfo.IME_ACTION_DONE) {
        val fragment = supportFragmentManager.findFragmentByTag(TAG_QUESTION_PLAYER_FRAGMENT)
        (fragment as QuestionPlayerFragment).handleKeyboardAction()
      }
    }
  }

  @Module
  class TestModule {
    @Provides
    @QuestionCountPerTrainingSession
    fun provideQuestionCountPerTrainingSession(): Int = 3

    // Ensure that the question seed is consistent for all runs of the tests to keep question order
    // predictable.
    @Provides
    @QuestionTrainingSeed
    fun provideQuestionTrainingSeed(): Long = 3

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
      RatioInputModule::class,
      RetrofitModule::class,
      RetrofitServiceModule::class,
      RobolectricModule::class,
      SplitScreenInteractionModule::class,
      SyncStatusModule::class,
      TestAuthenticationModule::class,
      TestDispatcherModule::class,
      TestLogReportingModule::class,
      TestModule::class,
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

    fun inject(questionPlayerFragmentTest: QuestionPlayerFragmentTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerQuestionPlayerFragmentTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(questionPlayerFragmentTest: QuestionPlayerFragmentTest) {
      component.inject(questionPlayerFragmentTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
