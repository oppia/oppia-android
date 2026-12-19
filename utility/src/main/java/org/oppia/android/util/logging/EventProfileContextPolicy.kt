package org.oppia.android.util.logging

import org.oppia.android.app.model.EventLog
import org.oppia.android.app.model.EventLog.Context.ActivityContextCase

/**
 * Determines which events may include profile metadata in product analytics.
 *
 * Content, navigation, and session events may carry an installation-local profile identifier.
 * Content events containing study learner identifiers are excluded when learner study ID logging
 * is enabled. Answers, survey data, diagnostics, and events without an acting profile are excluded.
 * New contexts require an explicit classification here.
 */
object EventProfileContextPolicy {
  /**
   * Returns whether [context] may be associated with the caller's explicitly supplied profile.
   * Contexts containing learner study IDs are eligible only when those sensitive IDs are disabled.
   */
  fun canIncludeProfileContext(
    context: EventLog.Context,
    allowLearnerStudyIds: Boolean = false
  ): Boolean {
    val learnerDetails = with(context) {
      when (activityContextCase) {
        ActivityContextCase.ACTIVITY_CONTEXT_NOT_SET,
        ActivityContextCase.UNRECOGNIZED,
        ActivityContextCase.OPEN_PROFILE_CHOOSER,
        ActivityContextCase.INSTALL_ID_FOR_FAILED_ANALYTICS_LOG,
        ActivityContextCase.SUBMIT_ANSWER_CONTEXT,
        ActivityContextCase.DELETE_PROFILE_CONTEXT,
        ActivityContextCase.SHOW_SURVEY_POPUP,
        ActivityContextCase.BEGIN_SURVEY,
        ActivityContextCase.ABANDON_SURVEY,
        ActivityContextCase.MANDATORY_RESPONSE,
        ActivityContextCase.OPTIONAL_RESPONSE,
        ActivityContextCase.CONSOLE_LOG,
        ActivityContextCase.RETROFIT_CALL_CONTEXT,
        ActivityContextCase.RETROFIT_CALL_FAILED_CONTEXT,
        ActivityContextCase.APP_IN_FOREGROUND_TIME,
        ActivityContextCase.FEATURE_FLAG_LIST_CONTEXT,
        ActivityContextCase.RESUME_LESSON_SUBMIT_CORRECT_ANSWER_CONTEXT,
        ActivityContextCase.RESUME_LESSON_SUBMIT_INCORRECT_ANSWER_CONTEXT,
        ActivityContextCase.START_PROFILE_ONBOARDING_EVENT,
        ActivityContextCase.END_PROFILE_ONBOARDING_EVENT -> null
        ActivityContextCase.OPEN_INFO_TAB,
        ActivityContextCase.OPEN_HOME,
        ActivityContextCase.OPEN_LESSONS_TAB,
        ActivityContextCase.OPEN_PRACTICE_TAB,
        ActivityContextCase.OPEN_REVISION_TAB,
        ActivityContextCase.OPEN_QUESTION_PLAYER,
        ActivityContextCase.OPEN_STORY_ACTIVITY,
        ActivityContextCase.OPEN_CONCEPT_CARD,
        ActivityContextCase.OPEN_REVISION_CARD,
        ActivityContextCase.CLOSE_REVISION_CARD,
        ActivityContextCase.COMPLETE_APP_ONBOARDING ->
          EventLog.LearnerDetailsContext.getDefaultInstance()
        ActivityContextCase.OPEN_EXPLORATION_ACTIVITY ->
          openExplorationActivity.learnerDetails
        ActivityContextCase.START_CARD_CONTEXT ->
          startCardContext.explorationDetails.learnerDetails
        ActivityContextCase.END_CARD_CONTEXT ->
          endCardContext.explorationDetails.learnerDetails
        ActivityContextCase.HINT_UNLOCKED_CONTEXT ->
          hintUnlockedContext.explorationDetails.learnerDetails
        ActivityContextCase.REVEAL_HINT_CONTEXT ->
          revealHintContext.explorationDetails.learnerDetails
        ActivityContextCase.VIEW_EXISTING_HINT_CONTEXT ->
          viewExistingHintContext.explorationDetails.learnerDetails
        ActivityContextCase.VIEW_EXISTING_SOLUTION_CONTEXT ->
          viewExistingSolutionContext.learnerDetails
        ActivityContextCase.SOLUTION_UNLOCKED_CONTEXT ->
          solutionUnlockedContext.learnerDetails
        ActivityContextCase.REVEAL_SOLUTION_CONTEXT ->
          revealSolutionContext.learnerDetails
        ActivityContextCase.PLAY_VOICE_OVER_CONTEXT ->
          playVoiceOverContext.explorationDetails.learnerDetails
        ActivityContextCase.PAUSE_VOICE_OVER_CONTEXT ->
          pauseVoiceOverContext.explorationDetails.learnerDetails
        ActivityContextCase.APP_IN_BACKGROUND_CONTEXT -> appInBackgroundContext
        ActivityContextCase.APP_IN_FOREGROUND_CONTEXT -> appInForegroundContext
        ActivityContextCase.START_EXPLORATION_CONTEXT ->
          startExplorationContext.learnerDetails
        ActivityContextCase.EXIT_EXPLORATION_CONTEXT ->
          exitExplorationContext.learnerDetails
        ActivityContextCase.FINISH_EXPLORATION_CONTEXT ->
          finishExplorationContext.learnerDetails
        ActivityContextCase.PROGRESS_SAVING_SUCCESS_CONTEXT ->
          progressSavingSuccessContext.learnerDetails
        ActivityContextCase.PROGRESS_SAVING_FAILURE_CONTEXT ->
          progressSavingFailureContext.learnerDetails
        ActivityContextCase.LESSON_SAVED_ADVERTENTLY_CONTEXT ->
          lessonSavedAdvertentlyContext.learnerDetails
        ActivityContextCase.RESUME_EXPLORATION_CONTEXT -> resumeExplorationContext
        ActivityContextCase.START_OVER_EXPLORATION_CONTEXT -> startOverExplorationContext
        ActivityContextCase.REACH_INVESTED_ENGAGEMENT ->
          reachInvestedEngagement.learnerDetails
        ActivityContextCase.SWITCH_IN_LESSON_LANGUAGE ->
          switchInLessonLanguage.explorationDetails.learnerDetails
        ActivityContextCase.FLASHBACK_OFFERED_CONTEXT ->
          flashbackOfferedContext.explorationDetails.learnerDetails
        ActivityContextCase.OPEN_FLASHBACK_EVENT ->
          openFlashbackEvent.explorationDetails.learnerDetails
        ActivityContextCase.CLOSE_FLASHBACK_EVENT ->
          closeFlashbackEvent.explorationDetails.learnerDetails
      }
    }
    // An installation ID is populated for ordinary production sessions, too. Its existing
    // study-only export restriction is enforced by EventBundleCreator, independently of this
    // policy.
    return learnerDetails != null && (!allowLearnerStudyIds || learnerDetails.learnerId.isEmpty())
  }
}
