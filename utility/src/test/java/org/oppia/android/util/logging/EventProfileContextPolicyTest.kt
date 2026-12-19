package org.oppia.android.util.logging

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.oppia.android.app.model.EventLog

/** Tests the complete event classification and protection of study learner identifiers. */
@Suppress("FunctionName")
class EventProfileContextPolicyTest {
  @Test
  fun testPolicy_allCurrentContexts_haveAnExplicitTestClassification() {
    val cases = createContentEvents(EventLog.LearnerDetailsContext.getDefaultInstance()) +
      createNavigationEvents() + createExcludedEvents()

    assertThat(cases.map { it.activityContextCase })
      .containsExactlyElementsIn(
        EventLog.Context.ActivityContextCase.values()
          .filter { it != EventLog.Context.ActivityContextCase.UNRECOGNIZED }
      )
  }

  @Test
  fun testPolicy_contentWithoutStudyDetails_allowsProfileMetadata() {
    val details = EventLog.LearnerDetailsContext.getDefaultInstance()

    createContentEvents(details).forEach { context ->
      assertThat(EventProfileContextPolicy.canIncludeProfileContext(context)).isTrue()
      assertThat(
        EventProfileContextPolicy.canIncludeProfileContext(
          context, allowLearnerStudyIds = true
        )
      ).isTrue()
    }
  }

  @Test
  fun testPolicy_productionInstallationId_allowsProfileMetadata() {
    val details = EventLog.LearnerDetailsContext.newBuilder().setInstallId("installation").build()

    createContentEvents(details).forEach { context ->
      assertThat(EventProfileContextPolicy.canIncludeProfileContext(context)).isTrue()
    }
  }

  @Test
  fun testPolicy_studyLearnerId_withStudyLoggingDisabled_includesProfileMetadata() {
    val details = EventLog.LearnerDetailsContext.newBuilder().setLearnerId("study-learner").build()

    createContentEvents(details).forEach { context ->
      assertThat(
        EventProfileContextPolicy.canIncludeProfileContext(context, allowLearnerStudyIds = false)
      ).isTrue()
    }
  }

  @Test
  fun testPolicy_studyLearnerId_withStudyLoggingEnabled_excludesProfileMetadata() {
    val details = EventLog.LearnerDetailsContext.newBuilder().setLearnerId("study-learner").build()

    createContentEvents(details).forEach { context ->
      assertThat(
        EventProfileContextPolicy.canIncludeProfileContext(context, allowLearnerStudyIds = true)
      ).isFalse()
    }
  }

  @Test
  fun testPolicy_studyLearnerAndInstallationIds_withStudyLoggingEnabled_excludesProfileMetadata() {
    val details = EventLog.LearnerDetailsContext.newBuilder().setLearnerId("study-learner")
      .setInstallId("installation").build()

    createContentEvents(details).forEach { context ->
      assertThat(
        EventProfileContextPolicy.canIncludeProfileContext(context, allowLearnerStudyIds = true)
      ).isFalse()
    }
  }

  @Test
  fun testPolicy_navigationEvents_allowProfileMetadata() {
    createNavigationEvents().forEach { context ->
      assertThat(EventProfileContextPolicy.canIncludeProfileContext(context)).isTrue()
    }
  }

  @Test
  fun testPolicy_sensitiveAndUnattributedEvents_excludeProfileMetadata() {
    createExcludedEvents().forEach { context ->
      assertThat(EventProfileContextPolicy.canIncludeProfileContext(context)).isFalse()
    }
  }

  private fun createContentEvents(details: EventLog.LearnerDetailsContext): List<EventLog.Context> {
    val exploration = EventLog.ExplorationContext.newBuilder().setLearnerDetails(details).build()
    val card = EventLog.CardContext.newBuilder().setExplorationDetails(exploration).build()
    val hint = EventLog.HintContext.newBuilder().setExplorationDetails(exploration).build()
    val voiceover = EventLog.VoiceoverActionContext.newBuilder()
      .setExplorationDetails(exploration).build()
    val flashback = EventLog.FlashbackContext.newBuilder()
      .setExplorationDetails(exploration).build()
    val languageSwitch = EventLog.SwitchInLessonLanguageEventContext.newBuilder()
      .setExplorationDetails(exploration).build()
    return listOf(
      EventLog.Context.newBuilder().setOpenExplorationActivity(exploration).build(),
      EventLog.Context.newBuilder().setStartCardContext(card).build(),
      EventLog.Context.newBuilder().setEndCardContext(card).build(),
      EventLog.Context.newBuilder().setHintUnlockedContext(hint).build(),
      EventLog.Context.newBuilder().setRevealHintContext(hint).build(),
      EventLog.Context.newBuilder().setViewExistingHintContext(hint).build(),
      EventLog.Context.newBuilder().setViewExistingSolutionContext(exploration).build(),
      EventLog.Context.newBuilder().setSolutionUnlockedContext(exploration).build(),
      EventLog.Context.newBuilder().setRevealSolutionContext(exploration).build(),
      EventLog.Context.newBuilder().setPlayVoiceOverContext(voiceover).build(),
      EventLog.Context.newBuilder().setPauseVoiceOverContext(voiceover).build(),
      EventLog.Context.newBuilder().setAppInBackgroundContext(details).build(),
      EventLog.Context.newBuilder().setAppInForegroundContext(details).build(),
      EventLog.Context.newBuilder().setStartExplorationContext(exploration).build(),
      EventLog.Context.newBuilder().setExitExplorationContext(exploration).build(),
      EventLog.Context.newBuilder().setFinishExplorationContext(exploration).build(),
      EventLog.Context.newBuilder().setProgressSavingSuccessContext(exploration).build(),
      EventLog.Context.newBuilder().setProgressSavingFailureContext(exploration).build(),
      EventLog.Context.newBuilder().setLessonSavedAdvertentlyContext(exploration).build(),
      EventLog.Context.newBuilder().setResumeExplorationContext(details).build(),
      EventLog.Context.newBuilder().setStartOverExplorationContext(details).build(),
      EventLog.Context.newBuilder().setReachInvestedEngagement(exploration).build(),
      EventLog.Context.newBuilder().setSwitchInLessonLanguage(languageSwitch).build(),
      EventLog.Context.newBuilder().setFlashbackOfferedContext(flashback).build(),
      EventLog.Context.newBuilder().setOpenFlashbackEvent(flashback).build(),
      EventLog.Context.newBuilder().setCloseFlashbackEvent(card).build(),
    )
  }

  private fun createNavigationEvents(): List<EventLog.Context> = listOf(
    EventLog.Context.newBuilder().setOpenHome(true).build(),
    EventLog.Context.newBuilder()
      .setOpenInfoTab(EventLog.TopicContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenLessonsTab(EventLog.TopicContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenPracticeTab(EventLog.TopicContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenRevisionTab(EventLog.TopicContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenQuestionPlayer(EventLog.QuestionContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenStoryActivity(EventLog.StoryContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenConceptCard(EventLog.ConceptCardContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOpenRevisionCard(EventLog.RevisionCardContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setCloseRevisionCard(EventLog.RevisionCardContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setCompleteAppOnboarding(EventLog.CompleteAppOnboardingContext.getDefaultInstance())
      .build(),
  )

  private fun createExcludedEvents(): List<EventLog.Context> = listOf(
    EventLog.Context.newBuilder().setOpenProfileChooser(true).build(),
    EventLog.Context.newBuilder().setInstallIdForFailedAnalyticsLog("installation").build(),
    EventLog.Context.newBuilder()
      .setSubmitAnswerContext(EventLog.SubmitAnswerContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setResumeLessonSubmitCorrectAnswerContext(EventLog.ExplorationContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setResumeLessonSubmitIncorrectAnswerContext(EventLog.ExplorationContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setDeleteProfileContext(EventLog.LearnerDetailsContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setShowSurveyPopup(EventLog.SurveyContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setBeginSurvey(EventLog.SurveyContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setAbandonSurvey(EventLog.AbandonSurveyContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setMandatoryResponse(EventLog.MandatorySurveyResponseContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setOptionalResponse(EventLog.OptionalSurveyResponseContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setConsoleLog(EventLog.ConsoleLoggerContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setRetrofitCallContext(EventLog.RetrofitCallContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setRetrofitCallFailedContext(EventLog.RetrofitCallFailedContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setAppInForegroundTime(EventLog.AppInForegroundTimeContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setFeatureFlagListContext(EventLog.FeatureFlagListContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setStartProfileOnboardingEvent(EventLog.ProfileOnboardingContext.getDefaultInstance())
      .build(),
    EventLog.Context.newBuilder()
      .setEndProfileOnboardingEvent(EventLog.ProfileOnboardingContext.getDefaultInstance())
      .build(),
    EventLog.Context.getDefaultInstance()
  )
}
