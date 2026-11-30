package org.oppia.android.app.testing

import android.app.Application
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Component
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
import org.oppia.android.app.model.InteractionObject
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
import org.oppia.android.testing.DisableAccessibilityChecks
import org.oppia.android.testing.OppiaTestRule
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.espresso.EditTextInputAction
import org.oppia.android.testing.firebase.TestAuthenticationModule
import org.oppia.android.testing.junit.InitializeDefaultLocaleRule
import org.oppia.android.testing.platformparameter.TestPlatformParameterModule
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestCoroutineDispatchersInjector
import org.oppia.android.testing.threading.TestCoroutineDispatchersInjectorProvider
import org.oppia.android.testing.threading.TestDispatcherModule
import org.oppia.android.testing.time.FakeOppiaClockModule
import org.oppia.android.util.accessibility.AccessibilityTestModule
import org.oppia.android.util.caching.AssetModule
import org.oppia.android.util.caching.testing.CachingTestModule
import org.oppia.android.util.gcsresource.GcsResourceModule
import org.oppia.android.util.locale.LocaleProdModule
import org.oppia.android.util.logging.LoggerModule
import org.oppia.android.util.logging.SyncStatusModule
import org.oppia.android.util.logging.firebase.FirebaseLogUploaderModule
import org.oppia.android.util.networking.NetworkConnectionDebugUtilModule
import org.oppia.android.util.networking.NetworkConnectionUtilDebugModule
import org.oppia.android.util.parser.html.HtmlParserEntityTypeModule
import org.oppia.android.util.parser.image.GlideImageLoaderModule
import org.oppia.android.util.parser.image.ImageParsingModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import javax.inject.Inject
import javax.inject.Singleton

/** Tests for [NumberWithUnitsInputInteractionViewTestActivity]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(
  application = NumberWithUnitsInputInteractionViewTestActivityTest.TestApplication::class,
  qualifiers = "port-xxhdpi"
)
class NumberWithUnitsInputInteractionViewTestActivityTest {
  @get:Rule
  val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()

  @Inject
  lateinit var testCoroutineDispatchers: TestCoroutineDispatchers

  @get:Rule
  val oppiaTestRule = OppiaTestRule()

  @Inject
  lateinit var editTextInputAction: EditTextInputAction

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    testCoroutineDispatchers.registerIdlingResource()
  }

  @After
  fun tearDown() {
    testCoroutineDispatchers.unregisterIdlingResource()
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  @Test
  @DisableAccessibilityChecks // Disabled, as NumberWithUnitsInputInteractionViewTestActivity is a
  // test file and will not be used by user
  fun testNumberWithUnitsInput_withNoInput_hasCorrectPendingAnswerType() {
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )
    activityScenario.onActivity { activity ->
      val pendingAnswer = activity.numberWithUnitsInputViewModel.getPendingAnswer()
      assertThat(pendingAnswer.answer).isInstanceOf(InteractionObject::class.java)
      assertThat(pendingAnswer.answer.normalizedString).isEmpty()
    }
  }

  @Test
  @DisableAccessibilityChecks // Disabled, as NumberWithUnitsInputInteractionViewTestActivity is a
  // test file and will not be used by user
  fun testNumberWithUnitsInput_withValue_hasCorrectPendingAnswer() {
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )
    onView(withId(R.id.test_number_with_units_input_interaction_view))
      .perform(editTextInputAction.appendText("42 km"))
    activityScenario.onActivity { activity ->
      val pendingAnswer = activity.numberWithUnitsInputViewModel.getPendingAnswer()
      assertThat(pendingAnswer.answer).isInstanceOf(InteractionObject::class.java)
      assertThat(pendingAnswer.answer.objectTypeCase).isEqualTo(
        InteractionObject.ObjectTypeCase.NUMBER_WITH_UNITS
      )
      assertThat(pendingAnswer.answer.numberWithUnits.real).isEqualTo(42.0)
      assertThat(pendingAnswer.answer.numberWithUnits.unitList.single().unit).isEqualTo("km")
    }
  }

  @Test
  @DisableAccessibilityChecks
  fun testNumberWithUnitsInput_supportedUnits_haveCorrectPendingAnswers() {
    val supportedUnits = listOf(
      "m" to "m", "in" to "in", "ft" to "ft", "yd" to "yd",
      "g" to "g", "gr" to "gr", "oz" to "oz", "m2" to "m2",
      "sqin" to "sqin", "sqft" to "sqft", "sqyd" to "sqyd", "m3" to "m3",
      "L" to "L", "cc" to "cc", "cuin" to "cuin", "cuft" to "cuft",
      "cuyd" to "cuyd", "K" to "K", "degC" to "degC", "rad" to "rad",
      "deg" to "deg", "s" to "s", "min" to "min", "h" to "h",
      "Hz" to "Hz", "mol" to "mol", "cd" to "cd", "N" to "N",
      "J" to "J", "W" to "W", "Pa" to "Pa", "A" to "A", "V" to "V",
      "ohm" to "ohm", "$1" to "$", "1 ¢" to "¢", "1 rupee" to "Rs",
      "1 paisa" to "paisa"
    )
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )

    supportedUnits.forEach { (input, expectedUnit) ->
      onView(withId(R.id.test_number_with_units_input_interaction_view))
        .perform(
          editTextInputAction.replaceText(
            if (input.first().isDigit() || input == "$1") input else "1 $input"
          )
        )
      activityScenario.onActivity { activity ->
        val pendingAnswer = activity.numberWithUnitsInputViewModel.getPendingAnswer()
        assertThat(pendingAnswer.answer.objectTypeCase).named(input).isEqualTo(
          InteractionObject.ObjectTypeCase.NUMBER_WITH_UNITS
        )
        assertThat(pendingAnswer.answer.numberWithUnits.unitList.map { it.unit })
          .named(input).containsExactly(expectedUnit)
      }
    }
    activityScenario.close()
  }

  @Test
  @DisableAccessibilityChecks
  fun testNumberWithUnitsInput_supportedNumberForms_haveCorrectPendingAnswers() {
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )
    val inputView = withId(R.id.test_number_with_units_input_interaction_view)

    onView(inputView).perform(editTextInputAction.replaceText("-3.5 kg"))
    activityScenario.onActivity { activity ->
      val answer = activity.numberWithUnitsInputViewModel.getPendingAnswer().answer.numberWithUnits
      assertThat(answer.real).isEqualTo(-3.5)
      assertThat(answer.unitList.single().unit).isEqualTo("kg")
      assertThat(answer.unitList.single().exponent).isEqualTo(1)
    }

    onView(inputView).perform(editTextInputAction.replaceText("1/2 m^2"))
    activityScenario.onActivity { activity ->
      val answer = activity.numberWithUnitsInputViewModel.getPendingAnswer().answer.numberWithUnits
      assertThat(answer.hasFraction()).isTrue()
      assertThat(answer.fraction.numerator).isEqualTo(1)
      assertThat(answer.fraction.denominator).isEqualTo(2)
      assertThat(answer.unitList.single().unit).isEqualTo("m")
      assertThat(answer.unitList.single().exponent).isEqualTo(2)
    }

    onView(inputView).perform(editTextInputAction.replaceText("5 kg m/(s^2)"))
    activityScenario.onActivity { activity ->
      val units = activity.numberWithUnitsInputViewModel.getPendingAnswer().answer.numberWithUnits
        .unitList
      assertThat(units.map { it.unit }).containsExactly("kg", "m", "s").inOrder()
      assertThat(units.map { it.exponent }).containsExactly(1, 1, -2).inOrder()
    }

    onView(inputView).perform(editTextInputAction.replaceText("$100 Nm"))
    activityScenario.onActivity { activity ->
      val answer = activity.numberWithUnitsInputViewModel.getPendingAnswer().answer.numberWithUnits
      assertThat(answer.real).isEqualTo(100.0)
      assertThat(answer.unitList.map { it.unit }).containsExactly("$", "N", "m").inOrder()
    }
    activityScenario.close()
  }

  @Test
  @DisableAccessibilityChecks
  fun testNumberWithUnitsInput_siPrefixes_haveCorrectPendingAnswers() {
    val prefixedUnits = listOf(
      "dam", "hm", "km", "Mm", "Gm", "Tm", "Pm", "Em", "Zm", "Ym",
      "dm", "cm", "mm", "um", "nm", "pm", "fm", "am", "zm", "ym"
    )
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )

    prefixedUnits.forEach { unit ->
      onView(withId(R.id.test_number_with_units_input_interaction_view))
        .perform(editTextInputAction.replaceText("1 $unit"))
      activityScenario.onActivity { activity ->
        val answer = activity.numberWithUnitsInputViewModel.getPendingAnswer().answer
        assertThat(answer.objectTypeCase).named(unit).isEqualTo(
          InteractionObject.ObjectTypeCase.NUMBER_WITH_UNITS
        )
        assertThat(answer.numberWithUnits.unitList.single().unit).named(unit).isEqualTo(unit)
      }
    }
    activityScenario.close()
  }

  @Test
  @DisableAccessibilityChecks
  fun testNumberWithUnitsInput_invalidExpressions_showExpectedErrors() {
    val invalidInputs = listOf(
      "" to R.string.number_with_units_error_empty_input,
      "xyz" to R.string.number_with_units_error_number_expected,
      "5 xyz" to R.string.number_with_units_error_invalid_unit,
      "5 m/" to R.string.number_with_units_error_unit_expected_after_division,
      "1/ m" to R.string.number_with_units_error_missing_denominator,
      "5 m^" to R.string.number_with_units_error_missing_exponent,
      "5 m/(s" to R.string.number_with_units_error_unbalanced_parentheses,
      "5 kilo" to R.string.number_with_units_error_unit_expected_after_si_prefix,
      "$ kg" to R.string.number_with_units_error_number_expected_after_currency,
      "$5 dollars" to R.string.number_with_units_error_duplicate_currency,
      "5 m @" to R.string.number_with_units_error_invalid_token,
      "5 m 6" to R.string.number_with_units_error_trailing_tokens
    )

    invalidInputs.forEach { (input, expectedError) ->
      ActivityScenario.launch(NumberWithUnitsInputInteractionViewTestActivity::class.java).use {
        onView(withId(R.id.test_number_with_units_input_interaction_view))
          .perform(editTextInputAction.replaceText(input))
        scrollToSubmitButton()
        onView(withId(R.id.submit_button)).perform(click())
        onView(withId(R.id.number_with_units_input_error))
          .check(matches(withText(expectedError)))
      }
    }
  }

  @Test
  @DisableAccessibilityChecks
  fun testNumberWithUnitsInput_invalidExpression_hasNoStructuredAnswer() {
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )
    onView(withId(R.id.test_number_with_units_input_interaction_view))
      .perform(editTextInputAction.replaceText("5 unknown"))
    activityScenario.onActivity { activity ->
      val pendingAnswer = activity.numberWithUnitsInputViewModel.getPendingAnswer()
      assertThat(pendingAnswer.hasAnswer()).isFalse()
      assertThat(pendingAnswer.plainAnswer).isEqualTo("5 unknown")
    }
    activityScenario.close()
  }

  @Test
  fun testNumberWithUnitsInput_withValue_configChange_hasCorrectPendingAnswer() {
    val activityScenario = ActivityScenario.launch(
      NumberWithUnitsInputInteractionViewTestActivity::class.java
    )
    onView(withId(R.id.test_number_with_units_input_interaction_view))
      .perform(editTextInputAction.appendText("5 m"))
    activityScenario.onActivity { activity ->
      activity.requestedOrientation = Configuration.ORIENTATION_LANDSCAPE
    }
    onView(withId(R.id.test_number_with_units_input_interaction_view))
      .check(matches(isDisplayed()))
      .check(matches(withText("5 m")))
  }

  @Test
  @DisableAccessibilityChecks // Disabled, as NumberWithUnitsInputInteractionViewTestActivity is a
  // test file and will not be used by user
  fun testNumberWithUnitsInput_withBlankInput_submit_emptyInputErrorIsDisplayed() {
    ActivityScenario.launch(NumberWithUnitsInputInteractionViewTestActivity::class.java).use {
      scrollToSubmitButton()
      onView(withId(R.id.submit_button)).check(matches(isDisplayed())).perform(click())
      onView(withId(R.id.number_with_units_input_error))
        .check(matches(withText(R.string.text_error_empty_input)))
    }
  }

  private fun scrollToSubmitButton() {
    onView(withId(R.id.submit_button)).perform(scrollTo())
    testCoroutineDispatchers.runCurrent()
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
      CachingTestModule::class,
      ContinueModule::class,
      CpuPerformanceSnapshotterModule::class,
      DeveloperOptionsModule::class,
      DeveloperOptionsStarterModule::class,
      DragDropSortInputModule::class,
      ExpirationMetaDataRetrieverModule::class,
      ExplorationProgressModule::class,
      ExplorationStorageModule::class,
      FakeOppiaClockModule::class,
      FirebaseLogUploaderModule::class,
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
  interface TestApplicationComponent :
    ApplicationComponent,
    TestCoroutineDispatchersInjector {
    @Component.Builder
    interface Builder : ApplicationComponent.Builder

    fun inject(
      numberWithUnitsInputInteractionViewTestActivityTest:
        NumberWithUnitsInputInteractionViewTestActivityTest
    )
  }

  class TestApplication :
    Application(),
    ActivityComponentFactory,
    ApplicationInjectorProvider,
    TestCoroutineDispatchersInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerNumberWithUnitsInputInteractionViewTestActivityTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(
      numberWithUnitsInputInteractionViewTestActivityTest:
        NumberWithUnitsInputInteractionViewTestActivityTest
    ) {
      component.inject(numberWithUnitsInputInteractionViewTestActivityTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component

    override fun getTestCoroutineDispatchersInjector(): TestCoroutineDispatchersInjector = component
  }
}
