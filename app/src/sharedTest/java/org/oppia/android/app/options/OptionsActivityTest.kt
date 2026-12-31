package org.oppia.android.app.options

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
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
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.OptionsActivityParams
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
import org.oppia.android.testing.RunOn
import org.oppia.android.testing.TestLogReportingModule
import org.oppia.android.testing.TestPlatform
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
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** An upper bound on how long the navigation drawer takes to slide open or closed. */
private const val MAX_DRAWER_ANIMATION_DURATION_MILLIS = 1_000L

/** Tests for [OptionsActivity]. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = OptionsActivityTest.TestApplication::class, qualifiers = "port-xxhdpi")
class OptionsActivityTest {
  @get:Rule val initializeDefaultLocaleRule = InitializeDefaultLocaleRule()
  @get:Rule val oppiaTestRule = OppiaTestRule()

  @Inject lateinit var context: Context
  @Inject lateinit var profileTestHelper: ProfileTestHelper
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
  }

  @Test
  fun testActivity_createIntent_verifyScreenNameInIntent() {
    val intent = OptionsActivity.createOptionsActivity(
      context,
      profileId = LegacyProfileId.newBuilder().setInternalId(0).build(),
      isFromNavigationDrawer = false
    )

    val screenName = intent.extractCurrentAppScreenName()
    assertThat(screenName).isEqualTo(ScreenName.OPTIONS_ACTIVITY)
  }

  @Test
  fun testOptionsActivity_hasCorrectActivityLabel() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val title = activity.title

        // Verify that the activity label is correct as a proxy to verify TalkBack will announce the
        // correct string when it's read out.
        assertThat(title).isEqualTo(context.getString(R.string.options_activity_title))
      }
    }
  }

  @Test
  fun testActivity_createIntent_withoutOpenDrawerOnStart_doesNotOpenDrawerOnStart() {
    val intent = OptionsActivity.createOptionsActivity(
      context,
      profileId = LegacyProfileId.newBuilder().setInternalId(0).build(),
      isFromNavigationDrawer = true
    )

    val params = intent.getProtoExtra(
      OptionsActivity.OPTIONS_ACTIVITY_PARAMS_KEY, OptionsActivityParams.getDefaultInstance()
    )
    assertThat(params.openDrawerOnStart).isFalse()
  }

  @Test
  fun testOptionsActivity_fromNavDrawer_withoutOpenDrawerOnStart_navDrawerIsClosed() {
    launchOptionsActivityFromNavDrawer(openDrawerOnStart = false).use { scenario ->
      testCoroutineDispatchers.runCurrent()

      scenario.onActivity { activity ->
        assertThat(activity.getNavigationDrawerLayout().isDrawerVisible(GravityCompat.START))
          .isFalse()
      }
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // On Espresso, the drawer may have already slid closed.
  @Test
  fun testOptionsActivity_fromNavDrawer_openDrawerOnStart_navDrawerIsOpenAfterFirstFrame() {
    launchOptionsActivityFromNavDrawer(openDrawerOnStart = true).use { scenario ->
      testCoroutineDispatchers.runCurrent()

      scenario.onActivity { activity ->
        assertThat(activity.getNavigationDrawerLayout().isDrawerOpen(GravityCompat.START)).isTrue()
      }
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // The drawer's animation can only be driven on Robolectric.
  @Test
  fun testOptionsActivity_fromNavDrawer_openDrawerOnStart_navDrawerSlidesClosed() {
    launchOptionsActivityFromNavDrawer(openDrawerOnStart = true).use { scenario ->
      testCoroutineDispatchers.runCurrent()

      scenario.finishNavigationDrawerAnimation()

      scenario.onActivity { activity ->
        assertThat(activity.getNavigationDrawerLayout().isDrawerVisible(GravityCompat.START))
          .isFalse()
      }
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // The drawer's animation can only be driven on Robolectric.
  @Test
  fun testOptionsActivity_fromNavDrawer_openDrawerOnStart_recreate_navDrawerStaysClosed() {
    launchOptionsActivityFromNavDrawer(openDrawerOnStart = true).use { scenario ->
      testCoroutineDispatchers.runCurrent()
      scenario.finishNavigationDrawerAnimation()

      scenario.recreate()
      testCoroutineDispatchers.runCurrent()

      // The drawer opens and closes only when the activity is first created.
      scenario.onActivity { activity ->
        assertThat(activity.getNavigationDrawerLayout().isDrawerVisible(GravityCompat.START))
          .isFalse()
      }
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // The system language can only be changed on Robolectric.
  @Test
  @Config(qualifiers = "sw600dp")
  fun testOptionsActivity_tablet_appLanguage_changeSystemLanguage_titleIsTranslated() {
    profileTestHelper.initializeProfiles()
    runWithLaunchedActivity {
      onView(withText("App Language")).perform(click())
      testCoroutineDispatchers.runCurrent()

      changeSystemLanguageToPortuguese()

      onView(withId(R.id.options_activity_selected_options_title))
        .check(matches(withText("Idioma do Aplicativo")))
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // The system language can only be changed on Robolectric.
  @Test
  @Config(qualifiers = "sw600dp")
  fun testOptionsActivity_tablet_audioLanguage_changeSystemLanguage_titleIsTranslated() {
    profileTestHelper.initializeProfiles()
    runWithLaunchedActivity {
      onView(withText("Preferred Audio Language")).perform(click())
      testCoroutineDispatchers.runCurrent()

      changeSystemLanguageToPortuguese()

      onView(withId(R.id.options_activity_selected_options_title))
        .check(matches(withText("Idioma de áudio preferido")))
    }
  }

  @RunOn(TestPlatform.ROBOLECTRIC) // The system language can only be changed on Robolectric.
  @Test
  @Config(qualifiers = "sw600dp")
  fun testOptionsActivity_tablet_readingTextSize_changeSystemLanguage_titleIsTranslated() {
    profileTestHelper.initializeProfiles()
    runWithLaunchedActivity {
      changeSystemLanguageToPortuguese()

      onView(withId(R.id.options_activity_selected_options_title))
        .check(matches(withText("Tamanho do Texto de Leitura")))
    }
  }

  private fun ActivityScenario<OptionsActivity>.changeSystemLanguageToPortuguese() {
    val portuguese = Locale.forLanguageTag("pt-BR")
    context.resources.configuration.setLocale(portuguese)
    Locale.setDefault(portuguese)
    // The first recreation notices the new language, and the second one displays it.
    recreate()
    testCoroutineDispatchers.runCurrent()
    recreate()
    testCoroutineDispatchers.runCurrent()
  }

  private fun setUpTestApplicationComponent() {
    ApplicationProvider.getApplicationContext<TestApplication>().inject(this)
  }

  private fun launchOptionsActivityFromNavDrawer(
    openDrawerOnStart: Boolean
  ): ActivityScenario<OptionsActivity> {
    val intent = OptionsActivity.createOptionsActivity(
      context,
      profileId = LegacyProfileId.newBuilder().setInternalId(0).build(),
      isFromNavigationDrawer = true,
      openDrawerOnStart = openDrawerOnStart
    )
    return ActivityScenario.launch(intent)
  }

  private fun ActivityScenario<OptionsActivity>.finishNavigationDrawerAnimation() {
    // Robolectric doesn't run the drawer's animation frames by itself, so move the clock past the
    // end of the animation, and then have the drawer compute its final position.
    testCoroutineDispatchers.advanceTimeBy(MAX_DRAWER_ANIMATION_DURATION_MILLIS)
    onActivity { activity -> activity.getNavigationDrawerLayout().computeScroll() }
    testCoroutineDispatchers.runCurrent()
  }

  private fun OptionsActivity.getNavigationDrawerLayout(): DrawerLayout =
    findViewById(R.id.options_activity_drawer_layout)

  private fun runWithLaunchedActivity(testBlock: ActivityScenario<OptionsActivity>.() -> Unit) {
    val intent = OptionsActivity.createOptionsActivity(
      context,
      profileId = LegacyProfileId.newBuilder().setInternalId(0).build(),
      isFromNavigationDrawer = false
    )
    ActivityScenario.launch<OptionsActivity>(intent).use { scenario ->
      testCoroutineDispatchers.runCurrent()
      scenario.testBlock()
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

    fun inject(optionsActivityTest: OptionsActivityTest)
  }

  class TestApplication : Application(), ActivityComponentFactory, ApplicationInjectorProvider {
    private val component: TestApplicationComponent by lazy {
      DaggerOptionsActivityTest_TestApplicationComponent.builder()
        .setApplication(this)
        .build() as TestApplicationComponent
    }

    fun inject(optionsActivityTest: OptionsActivityTest) {
      component.inject(optionsActivityTest)
    }

    override fun createActivityComponent(activity: AppCompatActivity): ActivityComponent {
      return component.getActivityComponentBuilderProvider().get().setActivity(activity).build()
    }

    override fun getApplicationInjector(): ApplicationInjector = component
  }
}
