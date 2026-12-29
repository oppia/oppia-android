package org.oppia.android.app.player.state

import android.app.Application
import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.core.content.ContextCompat.getColor
import androidx.databinding.ObservableBoolean
import androidx.databinding.ObservableField
import androidx.databinding.ObservableList
import androidx.databinding.ViewDataBinding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import kotlinx.coroutines.CoroutineDispatcher
import nl.dionsegijn.konfetti.KonfettiView
import org.oppia.android.app.databinding.databinding.ContentItemBinding
import org.oppia.android.app.databinding.databinding.ContinueInteractionItemBinding
import org.oppia.android.app.databinding.databinding.ContinueNavigationButtonItemBinding
import org.oppia.android.app.databinding.databinding.DragDropInteractionItemBinding
import org.oppia.android.app.databinding.databinding.FeedbackItemBinding
import org.oppia.android.app.databinding.databinding.FlashbackButtonItemBinding
import org.oppia.android.app.databinding.databinding.FractionInteractionItemBinding
import org.oppia.android.app.databinding.databinding.ImageRegionSelectionInteractionItemBinding
import org.oppia.android.app.databinding.databinding.ItemSelectionSubmittedAnswerItemsBinding
import org.oppia.android.app.databinding.databinding.LessonProgressIndicatorItemBinding
import org.oppia.android.app.databinding.databinding.MathExpressionInteractionsItemBinding
import org.oppia.android.app.databinding.databinding.MultipleChoiceSubmittedAnswerItemsBinding
import org.oppia.android.app.databinding.databinding.NextButtonItemBinding
import org.oppia.android.app.databinding.databinding.NumberWithUnitsInputInteractionItemBinding
import org.oppia.android.app.databinding.databinding.NumericInputInteractionItemBinding
import org.oppia.android.app.databinding.databinding.PreviousButtonItemBinding
import org.oppia.android.app.databinding.databinding.PreviousResponsesHeaderItemBinding
import org.oppia.android.app.databinding.databinding.RatioInputInteractionItemBinding
import org.oppia.android.app.databinding.databinding.ReplayButtonItemBinding
import org.oppia.android.app.databinding.databinding.ReturnToQuestionButtonItemBinding
import org.oppia.android.app.databinding.databinding.ReturnToTopicButtonItemBinding
import org.oppia.android.app.databinding.databinding.SelectionInteractionItemBinding
import org.oppia.android.app.databinding.databinding.SolutionSummaryBinding
import org.oppia.android.app.databinding.databinding.SubmitButtonItemBinding
import org.oppia.android.app.databinding.databinding.SubmittedAnswerItemBinding
import org.oppia.android.app.databinding.databinding.SubmittedAnswerListItemBinding
import org.oppia.android.app.databinding.databinding.SubmittedHtmlAnswerItemBinding
import org.oppia.android.app.databinding.databinding.TextInputInteractionItemBinding
import org.oppia.android.app.hintsandsolution.SolutionViewModel
import org.oppia.android.app.model.AnswerAndResponse
import org.oppia.android.app.model.EphemeralState
import org.oppia.android.app.model.EphemeralState.StateTypeCase
import org.oppia.android.app.model.HelpIndex
import org.oppia.android.app.model.Interaction
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.StatePlayerRecyclerViewAssemblerState
import org.oppia.android.app.model.StringList
import org.oppia.android.app.model.SubtitledHtml
import org.oppia.android.app.model.UserAnswer
import org.oppia.android.app.model.UserAnswerState
import org.oppia.android.app.model.WrittenTranslationContext
import org.oppia.android.app.player.audio.AudioUiManager
import org.oppia.android.app.player.state.StatePlayerRecyclerViewAssembler.Builder.Factory
import org.oppia.android.app.player.state.answerhandling.InteractionAnswerErrorOrAvailabilityCheckReceiver
import org.oppia.android.app.player.state.answerhandling.InteractionAnswerHandler
import org.oppia.android.app.player.state.answerhandling.InteractionAnswerReceiver
import org.oppia.android.app.player.state.itemviewmodel.ContentViewModel
import org.oppia.android.app.player.state.itemviewmodel.ContinueInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.ContinueNavigationButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.DragAndDropSortInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.FeedbackViewModel
import org.oppia.android.app.player.state.itemviewmodel.FlashbackButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.FractionInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.ImageRegionSelectionInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.LessonProgressViewModel
import org.oppia.android.app.player.state.itemviewmodel.MathExpressionInteractionsViewModel
import org.oppia.android.app.player.state.itemviewmodel.NextButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.NumberWithUnitsInputViewModel
import org.oppia.android.app.player.state.itemviewmodel.NumericInputViewModel
import org.oppia.android.app.player.state.itemviewmodel.PreviousButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.PreviousResponsesHeaderViewModel
import org.oppia.android.app.player.state.itemviewmodel.RatioExpressionInputInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.ReplayButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.ReturnToQuestionViewModel
import org.oppia.android.app.player.state.itemviewmodel.ReturnToTopicButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.SelectionInteractionViewModel
import org.oppia.android.app.player.state.itemviewmodel.SelectionItemInputType
import org.oppia.android.app.player.state.itemviewmodel.SelectionSubmittedItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel
import org.oppia.android.app.player.state.itemviewmodel.StateItemViewModel.InteractionItemFactory
import org.oppia.android.app.player.state.itemviewmodel.StateSolutionViewModel
import org.oppia.android.app.player.state.itemviewmodel.SubmitButtonViewModel
import org.oppia.android.app.player.state.itemviewmodel.SubmittedAnswerViewModel
import org.oppia.android.app.player.state.itemviewmodel.TextInputViewModel
import org.oppia.android.app.player.state.listener.ContinueNavigationButtonListener
import org.oppia.android.app.player.state.listener.FlashbackButtonListener
import org.oppia.android.app.player.state.listener.NextNavigationButtonListener
import org.oppia.android.app.player.state.listener.PreviousNavigationButtonListener
import org.oppia.android.app.player.state.listener.PreviousResponsesHeaderClickListener
import org.oppia.android.app.player.state.listener.ReplayButtonListener
import org.oppia.android.app.player.state.listener.ReturnToQuestionButtonListener
import org.oppia.android.app.player.state.listener.ReturnToTopicNavigationButtonListener
import org.oppia.android.app.player.state.listener.ShowHintAvailabilityListener
import org.oppia.android.app.player.state.listener.SubmitNavigationButtonListener
import org.oppia.android.app.recyclerview.BindableAdapter
import org.oppia.android.app.topic.conceptcard.ConceptCardFragment
import org.oppia.android.app.translation.AppLanguageResourceHandler
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.lifecycle.LifecycleSafeTimerFactory
import org.oppia.android.domain.translation.TranslationController
import org.oppia.android.util.accessibility.AccessibilityService
import org.oppia.android.util.logging.ConsoleLogger
import org.oppia.android.util.parser.html.CUSTOM_CONCEPT_CARD_TAG
import org.oppia.android.util.parser.html.CUSTOM_CONCEPT_CARD_TEXT_VALUE
import org.oppia.android.util.parser.html.CUSTOM_IMG_TAG
import org.oppia.android.util.parser.html.CUSTOM_LIST_LI_TAG
import org.oppia.android.util.parser.html.CUSTOM_LIST_OL_TAG
import org.oppia.android.util.parser.html.CUSTOM_LIST_UL_TAG
import org.oppia.android.util.parser.html.CUSTOM_MATH_TAG
import org.oppia.android.util.parser.html.ConceptCardTagHandler
import org.oppia.android.util.parser.html.CustomHtmlContentHandler
import org.oppia.android.util.parser.html.HtmlParser
import org.oppia.android.util.parser.html.ImageTagHandler
import org.oppia.android.util.parser.html.LiTagHandler
import org.oppia.android.util.parser.html.MathTagHandler
import org.oppia.android.util.parser.html.getJsonStringValue
import org.oppia.android.util.platformparameter.EnableFlashbackSupport
import org.oppia.android.util.platformparameter.EnableLessonProgressVisualization
import org.oppia.android.util.platformparameter.PlatformParameterValue
import org.oppia.android.util.threading.BackgroundDispatcher
import org.xml.sax.Attributes
import javax.inject.Inject

private typealias AudioUiManagerRetriever = () -> AudioUiManager?

private const val CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS: Long = 600
private const val CONGRATULATIONS_TEXT_VIEW_VISIBLE_MILLIS: Long = 800
private const val HAS_PREVIOUS_RESPONSES_EXPANDED_KEY = "hasPreviousResponsesExpanded"

/**
 * An assembler for generating the list of view models to bind to the state player recycler view.
 * This class also handles some non-recycler view feature management, such as the congratulations
 * message for a correct answer.
 *
 * One instance of this class should exist per fragment hosting the underlying recycler view. It's
 * expected that this class be reconstructed on configuration changes, as it nor its contents are
 * directly parcelable. The state loss from recreating this class will have the expected behavior so
 * long as the next assembler has the same feature set as the one being destroyed.
 *
 * This class should only be interacted on the main thread.
 *
 * Note that the fragment hosting this assembler is expected to implement the following interfaces:
 * - [InteractionAnswerReceiver] if interaction support is enabled
 * - [SubmitNavigationButtonListener] if interaction support is enabled
 * - [PreviousResponsesHeaderClickListener] if previous response collapsing is enabled
 * - [PreviousNavigationButtonListener] if previous state navigation is enabled
 * - [ContinueNavigationButtonListener] if next state navigation is enabled
 * - [NextNavigationButtonListener] if next state navigation is enabled
 * - [ReplayButtonListener] if replay support is enabled
 * - [ReturnToTopicNavigationButtonListener] if the return to topic button is enabled
 */
class StatePlayerRecyclerViewAssembler private constructor(
  private val accessibilityService: AccessibilityService,
  val adapter: BindableAdapter<StateItemViewModel>,
  val rhsAdapter: BindableAdapter<StateItemViewModel>,
  private val playerFeatureSet: PlayerFeatureSet,
  private val fragment: Fragment,
  private val profileId: LegacyProfileId,
  private val context: Context,
  private val congratulationsTextView: TextView?,
  private val congratulationsTextConfettiView: KonfettiView?,
  private val congratulationsTextConfettiConfig: ConfettiConfig?,
  private val fullScreenConfettiView: KonfettiView?,
  private val endOfSessionConfettiConfig: ConfettiConfig?,
  private val canSubmitAnswer: ObservableField<Boolean>?,
  private val audioActivityId: String?,
  private val currentStateName: ObservableField<String>?,
  private val isAudioPlaybackEnabled: ObservableField<Boolean>?,
  private val audioUiManagerRetriever: AudioUiManagerRetriever?,
  private val interactionViewModelFactoryMap: Map<String, InteractionItemFactory>,
  backgroundCoroutineDispatcher: CoroutineDispatcher,
  private val hasConversationView: Boolean,
  private val resourceHandler: AppLanguageResourceHandler,
  private val translationController: TranslationController,
  private var userAnswerState: UserAnswerState,
  private val consoleLogger: ConsoleLogger,
  private val conceptCardTagHandlerFactory: ConceptCardTagHandler.Factory,
  private val solutionViewModelFactory: SolutionViewModel.Factory
) : HtmlParser.CustomOppiaTagActionListener {
  /**
   * A list of view models corresponding to past view models that are hidden by default. These are
   * intentionally not retained upon configuration changes since the user can just re-expand the
   * list. Note that the first element of this list (when initialized), will always be the previous
   * answers header to help locate the items in the recycler view (when present).
   */
  private val previousAnswerViewModels: MutableList<StateItemViewModel> = mutableListOf()

  /**
   * Whether the previously submitted wrong answers should be expanded. This value is intentionally
   * not retained upon configuration changes since the user can just re-expand the list.
   */
  private var hasPreviousResponsesExpanded: Boolean = false

  private val lifecycleSafeTimerFactory = LifecycleSafeTimerFactory(backgroundCoroutineDispatcher)

  /** The most recent content ID read by the audio system. */
  private var audioPlaybackContentId: String? = null

  /** State identity used to recognize a live pending-to-completed transition for progress. */
  private var previousLessonProgressStateName: String? = null
  private var previousLessonProgressStateWasPending: Boolean = false
  private var previousLessonProgressWasFlashback: Boolean = false
  private var previousLessonProgressWasAtCheckpoint: Boolean = false
  private var previousLessonProgressCompletedCheckpointCount: Int = 0

  /**
   * Checkpoint count for a progress animation that has not yet been displayed.
   *
   * Keeping this in the assembler lets the request survive an auto-navigation state update that
   * replaces the completed card before RecyclerView can bind its progress indicator.
   */
  private var pendingLessonProgressAnimationCheckpointCount: Int? = null

  /**
   * An ever-present [PreviousNavigationButtonListener] that can exist even if backward navigation
   * is disabled. This listener no-ops if backward navigation is enabled. This serves to allows the
   * host fragment to not need to implement [PreviousNavigationButtonListener] if backward
   * navigation is disabled.
   */
  private val previousNavigationButtonListener = object : PreviousNavigationButtonListener {
    override fun onPreviousButtonClicked() {
      if (playerFeatureSet.backwardNavigation) {
        (fragment as PreviousNavigationButtonListener).onPreviousButtonClicked()
      }
    }
  }

  private val displayLocale = resourceHandler.getDisplayLocale()
  private val customTagHandlers = mapOf(
    CUSTOM_LIST_LI_TAG to LiTagHandler(context, displayLocale),
    CUSTOM_LIST_UL_TAG to LiTagHandler(context, displayLocale),
    CUSTOM_LIST_OL_TAG to LiTagHandler(context, displayLocale),
    CUSTOM_IMG_TAG to ImageTagHandler(consoleLogger),
    CUSTOM_CONCEPT_CARD_TAG to ConceptCardTagHandler(
      conceptCardTagHandlerFactory.createConceptCardLinkClickListener(),
      consoleLogger
    ),
    // Pick an arbitrary line height since rendering doesn't actually happen.
    CUSTOM_MATH_TAG to MathTagHandler(
      consoleLogger,
      context.assets,
      10.0f,
      false,
      context.applicationContext as Application,
    )
  )
  // For spoken feedback announcements, read the concept card's visible link text (e.g.
  // "refresher lesson") rather than its internal skill ID.
  private val feedbackAnnouncementTagHandlers = customTagHandlers + (
    CUSTOM_CONCEPT_CARD_TAG to object :
      CustomHtmlContentHandler.CustomTagHandler,
      CustomHtmlContentHandler.ContentDescriptionProvider {
      override fun handleTag(
        attributes: Attributes,
        openIndex: Int,
        closeIndex: Int,
        output: Editable,
        imageRetriever: CustomHtmlContentHandler.ImageRetriever?
      ) {}

      override fun getContentDescription(attributes: Attributes): String {
        return attributes.getJsonStringValue(CUSTOM_CONCEPT_CARD_TEXT_VALUE).orEmpty()
      }
    }
    )
  private val isSplitView = ObservableField<Boolean>(false)
  private var currentWrittenTranslationContext: WrittenTranslationContext =
    WrittenTranslationContext.getDefaultInstance()
  private var pendingFeedbackAnnouncement: Runnable? = null

  override fun onConceptCardLinkClicked(view: View, skillId: String) {
    ConceptCardFragment.bringToFrontOrCreateIfNew(skillId, profileId, fragment.childFragmentManager)
  }

  /**
   * Computes a list of view models corresponding to the specified [EphemeralState] and the
   * configuration of this assembler, as well as the GCS entity ID that should be associated with
   * rich-text rendering for this state.
   */
  fun compute(
    ephemeralState: EphemeralState,
    gcsEntityId: String,
    isSplitView: Boolean
  ): Pair<List<StateItemViewModel>, List<StateItemViewModel>> {
    this.isSplitView.set(isSplitView)
    currentWrittenTranslationContext = ephemeralState.writtenTranslationContext
    updatePendingLessonProgressAnimation(ephemeralState)

    val hasPreviousState = ephemeralState.hasPreviousState
    previousAnswerViewModels.clear()
    val conversationPendingItemList = mutableListOf<StateItemViewModel>()
    val extraInteractionPendingItemList = mutableListOf<StateItemViewModel>()
    if (playerFeatureSet.contentSupport && !ephemeralState.flashbackState) {
      addContentItem(conversationPendingItemList, ephemeralState, gcsEntityId)
    }
    val interaction = ephemeralState.state.interaction
    var flashbackStateName: String? = null
    var flashbackViewed = false

    if (ephemeralState.stateTypeCase == StateTypeCase.PENDING_STATE) {
      val latestAnswer = ephemeralState.pendingState.wrongAnswerList.lastOrNull()
      flashbackStateName = latestAnswer?.stateNameToRevisit
      flashbackViewed = latestAnswer?.flashbackViewed == true

      if (playerFeatureSet.hintsAndSolutionsSupport) {
        (fragment as ShowHintAvailabilityListener).onHintAvailable(
          ephemeralState.pendingState.helpIndex,
          isCurrentStatePendingState = true
        )
      }
      addPreviousAnswers(
        conversationPendingItemList,
        extraInteractionPendingItemList,
        ephemeralState.pendingState.wrongAnswerList,
        isLastAnswerCorrect = false,
        gcsEntityId,
        ephemeralState.writtenTranslationContext,
        interaction
      )
      if (playerFeatureSet.interactionSupport) {
        val interactionItemList =
          if (isSplitView) extraInteractionPendingItemList else conversationPendingItemList
        val timeToStartNoticeAnimationMs = if (interaction.id == "Continue") {
          ephemeralState.continueButtonAnimationTimestampMs.takeIf {
            ephemeralState.showContinueButtonAnimation
          }
        } else null
        addInteractionForPendingState(
          interactionItemList,
          interaction,
          hasPreviousState,
          gcsEntityId,
          ephemeralState.writtenTranslationContext,
          timeToStartNoticeAnimationMs,
          ephemeralState.pendingState.wrongAnswerList
        )
      }
    } else if (ephemeralState.stateTypeCase == StateTypeCase.COMPLETED_STATE) {
      // Ensure any lingering hints are properly cleared.
      if (playerFeatureSet.hintsAndSolutionsSupport) {
        (fragment as ShowHintAvailabilityListener).onHintAvailable(
          HelpIndex.getDefaultInstance(),
          isCurrentStatePendingState = false
        )
      }

      if (ephemeralState.flashbackState) {
        addFlashbackFeedbackItem(
          conversationPendingItemList,
          gcsEntityId,
          ephemeralState.writtenTranslationContext
        )
        addContentItem(conversationPendingItemList, ephemeralState, gcsEntityId)
        addFlashbackSubmittedAnswerItem(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          ephemeralState.completedState.answerList,
          gcsEntityId,
          ephemeralState.state.interaction,
          ephemeralState.writtenTranslationContext
        )
        if (playerFeatureSet.flashbackSolutionSummarySupport) {
          addFlashbackSolutionItem(
            conversationPendingItemList,
            gcsEntityId,
            ephemeralState.state.interaction,
            ephemeralState.writtenTranslationContext
          )
        }
        // Keep the indicator visible while reviewing a flashback card; the domain preserves the
        // learner's unchanged pre-flashback checkpoint count for exactly this purpose.
        addLessonProgressItem(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          ephemeralState
        )
        if (playerFeatureSet.flashbackNavigationSupport) {
          addReturnToQuestionButton(
            conversationPendingItemList,
            extraInteractionPendingItemList
          )
        }
      } else {
        // Ensure the answer is marked in situations where that's guaranteed (e.g. completed state)
        // so that the UI always has the correct answer indication, even after configuration changes.
        addPreviousAnswers(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          ephemeralState.completedState.answerList,
          isLastAnswerCorrect = true,
          gcsEntityId,
          ephemeralState.writtenTranslationContext,
          interaction
        )
      }
    }

    val isTerminalState = ephemeralState.stateTypeCase == StateTypeCase.TERMINAL_STATE
    var canContinueToNextState = false
    var hasGeneralContinueButton = false
    if (!isTerminalState) {
      if (ephemeralState.stateTypeCase == StateTypeCase.COMPLETED_STATE &&
        !ephemeralState.hasNextState
      ) {
        hasGeneralContinueButton = true
      } else if (ephemeralState.completedState.answerList.size > 0 && ephemeralState.hasNextState) {
        canContinueToNextState = true
      }
    }

    if (playerFeatureSet.supportAudioVoiceovers) {
      val processedStateName = ephemeralState.state.name
      val audioManager = getAudioUiManager()
      val activityId = checkNotNull(audioActivityId) {
        "Expected the audio activity ID to be set when voiceovers are enabled"
      }
      audioManager?.setStateAndExplorationId(ephemeralState.state, activityId)

      if (currentStateName?.get() != processedStateName) {
        audioPlaybackContentId = null
        currentStateName?.set(processedStateName)
        if (isAudioPlaybackEnabled()) {
          audioManager?.loadMainContentAudio(!canContinueToNextState)
        }
      }
    }

    if (isTerminalState && playerFeatureSet.showCelebrationAtEndOfSession) {
      maybeShowCelebrationForEndOfSession()
    }

    if (!ephemeralState.flashbackState) {
      addLessonProgressItem(
        conversationPendingItemList,
        extraInteractionPendingItemList,
        ephemeralState
      )
      maybeAddNavigationButtons(
        conversationPendingItemList,
        extraInteractionPendingItemList,
        hasPreviousState,
        canContinueToNextState,
        hasGeneralContinueButton,
        isTerminalState,
        shouldAnimateContinueButton = ephemeralState.showContinueButtonAnimation,
        continueButtonAnimationTimestampMs = ephemeralState.continueButtonAnimationTimestampMs,
        flashbackStateName,
        flashbackViewed
      )
    }
    previousLessonProgressStateName = ephemeralState.state.name
    previousLessonProgressStateWasPending =
      ephemeralState.stateTypeCase == StateTypeCase.PENDING_STATE
    previousLessonProgressWasFlashback = ephemeralState.flashbackState
    previousLessonProgressWasAtCheckpoint =
      !ephemeralState.hasPreviousState || ephemeralState.state.isCheckpoint
    previousLessonProgressCompletedCheckpointCount =
      ephemeralState.checkpointProgress.completedCheckpointCount
    return Pair(conversationPendingItemList, extraInteractionPendingItemList)
  }

  private fun addInteractionForPendingState(
    pendingItemList: MutableList<StateItemViewModel>,
    interaction: Interaction,
    hasPreviousButton: Boolean,
    gcsEntityId: String,
    writtenTranslationContext: WrittenTranslationContext,
    timeToStartNoticeAnimationMs: Long?,
    wrongAnswerList: List<AnswerAndResponse>
  ) {
    val interactionViewModelFactory = interactionViewModelFactoryMap.getValue(interaction.id)
    pendingItemList += interactionViewModelFactory.create(
      gcsEntityId,
      hasConversationView,
      interaction,
      fragment as InteractionAnswerReceiver,
      fragment as InteractionAnswerErrorOrAvailabilityCheckReceiver,
      hasPreviousButton,
      isSplitView.get()!!,
      writtenTranslationContext,
      timeToStartNoticeAnimationMs,
      userAnswerState,
      wrongAnswerList
    )
  }

  /** Reset userAnswerState once the user submits an answer. */
  fun resetUserAnswerState() {
    userAnswerState = UserAnswerState.getDefaultInstance()
  }

  private fun addContentItem(
    pendingItemList: MutableList<StateItemViewModel>,
    ephemeralState: EphemeralState,
    gcsEntityId: String
  ) {
    val contentSubtitledHtml =
      translationController.extractString(
        ephemeralState.state.content, ephemeralState.writtenTranslationContext
      )
    if (contentSubtitledHtml.isNotEmpty()) {
      pendingItemList += ContentViewModel(
        contentSubtitledHtml,
        gcsEntityId,
        hasConversationView,
        isSplitView.get()!!,
        playerFeatureSet.conceptCardSupport,
        customTagHandlers
      )
    }
  }

  private fun addPreviousAnswers(
    pendingItemList: MutableList<StateItemViewModel>,
    rightPendingItemList: MutableList<StateItemViewModel>,
    answersAndResponses: List<AnswerAndResponse>,
    isLastAnswerCorrect: Boolean,
    gcsEntityId: String,
    writtenTranslationContext: WrittenTranslationContext,
    interaction: Interaction
  ) {
    // 'flashbackRecentlyViewed' determines whether the flashback was recently viewed by the
    // learner.
    // True if flashback navigation is supported and the latest AnswerAndResponse has a
    // valid stateNameToRevisit with flashbackViewed set to true.
    var flashbackRecentlyViewed = false
    answersAndResponses.lastOrNull()?.let { answerAndResponse ->
      flashbackRecentlyViewed = playerFeatureSet.flashbackNavigationSupport &&
        !answerAndResponse.stateNameToRevisit.isNullOrBlank() &&
        answerAndResponse.flashbackViewed
    }
    val previousAnswerCount = if (flashbackRecentlyViewed)
      answersAndResponses.size else answersAndResponses.size - 1

    if (answersAndResponses.size > 1 || flashbackRecentlyViewed) {
      if (playerFeatureSet.wrongAnswerCollapsing) {
        PreviousResponsesHeaderViewModel(
          previousAnswerCount,
          hasConversationView,
          ObservableBoolean(hasPreviousResponsesExpanded),
          fragment as PreviousResponsesHeaderClickListener,
          isSplitView.get()!!,
          resourceHandler
        ).let { viewModel ->
          pendingItemList += viewModel
          previousAnswerViewModels += viewModel
        }
      }
      // Only add previous answers if current responses are expanded, or if collapsing is disabled.
      val showPreviousAnswers = !playerFeatureSet.wrongAnswerCollapsing ||
        hasPreviousResponsesExpanded
      for (answerAndResponse in answersAndResponses.take(answersAndResponses.size - 1)) {
        if (playerFeatureSet.pastAnswerSupport) {
          // Earlier answers can't be correct (since otherwise new answers wouldn't be able to be
          // submitted), hence the assumption that these aren't.
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            /* isAnswerCorrect= */ false,
            interaction,
            writtenTranslationContext
          )?.let { viewModel ->
            if (showPreviousAnswers) {
              pendingItemList += viewModel
            }
            previousAnswerViewModels += viewModel
          }
        }
        if (playerFeatureSet.feedbackSupport) {
          createFeedbackItem(
            if (answerAndResponse.stateNameToRevisit.isNullOrBlank() ||
              !playerFeatureSet.flashbackNavigationSupport
            )
              answerAndResponse.feedback
            else
              SubtitledHtml.newBuilder()
                .setHtml(
                  resourceHandler.getStringInLocale(R.string.flashback_feedback_prompt)
                )
                .build(),
            gcsEntityId,
            writtenTranslationContext
          )?.let { viewModel ->
            if (showPreviousAnswers) {
              pendingItemList += viewModel
            }
            previousAnswerViewModels += viewModel
          }
        }

        if (
          playerFeatureSet.flashbackNavigationSupport &&
          !answerAndResponse.stateNameToRevisit.isNullOrBlank() &&
          answerAndResponse.flashbackViewed
        ) {
          addFlashbackButton(
            answerAndResponse.stateNameToRevisit
          ).let { viewModel ->
            if (showPreviousAnswers) {
              pendingItemList += viewModel
            }
            previousAnswerViewModels += viewModel
          }

          if (playerFeatureSet.feedbackSupport) {
            createFeedbackItem(
              SubtitledHtml.newBuilder()
                .setHtml(resourceHandler.getStringInLocale(R.string.flashback_viewed_feedback_text))
                .build(),
              gcsEntityId,
              writtenTranslationContext
            )?.let { viewModel ->
              if (showPreviousAnswers) {
                pendingItemList += viewModel
              }
              previousAnswerViewModels += viewModel
            }
          }
        }
      }
    }
    answersAndResponses.lastOrNull()?.let { answerAndResponse ->
      if (flashbackRecentlyViewed) {
        // Only add previous answers if current responses are expanded, or if collapsing is disabled.
        val showPreviousAnswers = !playerFeatureSet.wrongAnswerCollapsing ||
          hasPreviousResponsesExpanded

        if (playerFeatureSet.pastAnswerSupport) {
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            /* isAnswerCorrect= */ false,
            interaction,
            writtenTranslationContext
          )?.let { viewModel ->
            if (showPreviousAnswers) {
              pendingItemList += viewModel
            }
            previousAnswerViewModels += viewModel
          }
        }

        if (playerFeatureSet.feedbackSupport) {
          createFeedbackItem(
            if (answerAndResponse.stateNameToRevisit.isNullOrBlank())
              answerAndResponse.feedback
            else
              SubtitledHtml.newBuilder()
                .setHtml(
                  resourceHandler.getStringInLocale(R.string.flashback_feedback_prompt)
                )
                .build(),
            gcsEntityId,
            writtenTranslationContext
          )?.let { viewModel ->
            if (showPreviousAnswers) {
              pendingItemList += viewModel
            }
            previousAnswerViewModels += viewModel
          }
        }

        addFlashbackButton(
          answerAndResponse.stateNameToRevisit
        ).let { viewModel ->
          if (showPreviousAnswers) {
            pendingItemList += viewModel
          }
          previousAnswerViewModels += viewModel
        }

        if (playerFeatureSet.feedbackSupport) {
          createFeedbackItem(
            SubtitledHtml.newBuilder()
              .setHtml(resourceHandler.getStringInLocale(R.string.flashback_viewed_feedback_text))
              .build(),
            gcsEntityId, writtenTranslationContext
          )?.let(pendingItemList::add)
        }
        return
      }

      if (playerFeatureSet.pastAnswerSupport) {
        if (isLastAnswerCorrect && isSplitView.get()!!) {
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            isAnswerCorrect = true,
            interaction,
            writtenTranslationContext
          )?.let(rightPendingItemList::add)
        } else {
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            isLastAnswerCorrect || answerAndResponse.isCorrectAnswer,
            interaction,
            writtenTranslationContext
          )?.let(pendingItemList::add)
        }
      }
      if (playerFeatureSet.feedbackSupport) {
        createFeedbackItem(
          if (answerAndResponse.stateNameToRevisit.isNullOrBlank() ||
            !playerFeatureSet.flashbackNavigationSupport
          )
            answerAndResponse.feedback
          else
            SubtitledHtml.newBuilder()
              .setHtml(
                resourceHandler.getStringInLocale(R.string.flashback_feedback_prompt)
              )
              .build(),
          gcsEntityId,
          writtenTranslationContext
        )?.let(pendingItemList::add)
      }
    }
  }

  /**
   * Toggles whether the previous answers should be shown based on the current state stored in
   * [PreviousResponsesHeaderViewModel] by transforming the current observable list of view models.
   *
   * This does not notify the underlying recycler view.
   */
  fun togglePreviousAnswers(itemList: ObservableList<StateItemViewModel>) {
    check(playerFeatureSet.wrongAnswerCollapsing) {
      "Cannot toggle previous answers for assembler that doesn't support wrong answer collapsing"
    }
    val headerModel = previousAnswerViewModels.first() as PreviousResponsesHeaderViewModel
    val expandPreviousAnswers = !headerModel.isExpanded.get()
    val headerIndex = itemList.indexOf(headerModel)
    val previousAnswersAndFeedbacks =
      previousAnswerViewModels.takeLast(previousAnswerViewModels.size - 1)
    if (expandPreviousAnswers) {
      // Add the pending view models to the recycler view to expand them.
      itemList.addAll(headerIndex + 1, previousAnswersAndFeedbacks)
    } else {
      // Remove the pending view models to collapse the list.
      itemList.removeAll(previousAnswersAndFeedbacks)
    }
    // Ensure the header matches the updated state.
    headerModel.isExpanded.set(expandPreviousAnswers)
    hasPreviousResponsesExpanded = expandPreviousAnswers
  }

  /**
   * Ensures that the previous responses, if any, are no longer expanded. This does not recompute
   * the recycler view adapter data--that requires another call to [compute]. If this is meant to
   * have an immediate UI effect, [togglePreviousAnswers] should be used, instead.
   */
  fun collapsePreviousResponses() {
    check(playerFeatureSet.wrongAnswerCollapsing) {
      "Cannot collapse previous answers for assembler that doesn't support wrong answer collapsing"
    }
    hasPreviousResponsesExpanded = false
  }

  /**
   * Shows a celebratory animation with a congratulations message and confetti when the learner submits
   * a correct answer.
   *
   * @param feedback Oppia's feedback to the learner's most recent answer. If the feedback is empty,
   *     talkback confirms correct answers by a separate announcement.
   */
  fun showCelebrationOnCorrectAnswer(feedback: SubtitledHtml) {
    check(playerFeatureSet.showCelebrationOnCorrectAnswer) {
      "Cannot show congratulations message for assembler that doesn't support it"
    }
    val textView = checkNotNull(congratulationsTextView) {
      "Expected non-null reference to congratulations text view"
    }
    val confettiView = checkNotNull(congratulationsTextConfettiView) {
      "Expected non-null reference to congratulations text confetti view"
    }
    val confettiConfig = checkNotNull(congratulationsTextConfettiConfig) {
      "Expected non-null reference to confetti animation configuration"
    }
    createBannerConfetti(confettiView, confettiConfig)
    animateCongratulationsTextView(textView)

    if (feedback.html.isBlank()) {
      accessibilityService.announceForAccessibilityForView(
        textView,
        resourceHandler.getStringInLocale(R.string.correct)
      )
    }
  }

  /**
   * Announces the specified answer feedback to screen readers (such as TalkBack) if it contains
   * non-blank text.
   *
   * HTML tags are stripped so the screen reader speaks plain text. The announcement is slightly
   * delayed so it is not interrupted by the RecyclerView focus/content events emitted right after
   * answer submission (such as "Incorrect submitted answer" or "Submit"). Call this immediately
   * after an answer submission so old feedback is not re-announced on scroll or configuration
   * change.
   */
  fun announceAnswerFeedback(feedback: SubtitledHtml) {
    val feedbackHtml =
      translationController.extractString(feedback, currentWrittenTranslationContext)
    if (feedbackHtml.isBlank()) return
    val targetView = congratulationsTextView ?: fragment.view ?: return
    val plainTextFeedback =
      CustomHtmlContentHandler.getContentDescription(
        feedbackHtml,
        feedbackAnnouncementTagHandlers
      ).trim()
    if (plainTextFeedback.isEmpty()) return

    pendingFeedbackAnnouncement?.let(targetView::removeCallbacks)
    val runnable = Runnable {
      pendingFeedbackAnnouncement = null
      if (fragment.isAdded && targetView.isAttachedToWindow) {
        accessibilityService.announceForAccessibilityForView(targetView, plainTextFeedback)
      }
    }
    pendingFeedbackAnnouncement = runnable
    targetView.postDelayed(runnable, FEEDBACK_ANNOUNCEMENT_DELAY_MS)
  }

  /** Shows confetti when the learner reaches the end of an exploration session. */
  private fun maybeShowCelebrationForEndOfSession() {
    check(playerFeatureSet.showCelebrationAtEndOfSession) {
      "Cannot show end of session confetti for assembler that doesn't support it"
    }
    val confettiView = checkNotNull(fullScreenConfettiView) {
      "Expected non-null reference to full screen confetti view"
    }
    val confettiConfig = checkNotNull(endOfSessionConfettiConfig) {
      "Expected non-null reference to confetti animation configuration"
    }
    if (!confettiView.isActive()) {
      // If learners toggle back and forth from the end of the exploration we only show the confetti one
      // instance at a time.
      createEndOfSessionConfetti(confettiView, confettiConfig)
    }
  }

  /**
   * Toggles whether current audio playback is enabled. This should only be called if voiceover
   * support has been enabled.
   */
  fun toggleAudioPlaybackState() {
    if (playerFeatureSet.supportAudioVoiceovers) {
      val audioUiManager = getAudioUiManager()
      if (!isAudioPlaybackEnabled()) {
        audioUiManager?.enableAudioPlayback(audioPlaybackContentId)
      } else {
        audioUiManager?.disableAudioPlayback()
      }
    }
  }

  /**
   * Possibly reads out the specified feedback, interrupting any existing audio that's playing.
   * This should only be called if voiceover support has been enabled.
   */
  fun readOutAnswerFeedback(feedback: SubtitledHtml) {
    if (playerFeatureSet.supportAudioVoiceovers && isAudioPlaybackEnabled()) {
      audioPlaybackContentId = feedback.contentId
      getAudioUiManager()?.loadFeedbackAudio(feedback.contentId, allowAutoPlay = true)
    }
  }

  private fun isAudioPlaybackEnabled(): Boolean {
    return isAudioPlaybackEnabled?.get() == true
  }

  /**
   * Returns the currently [AudioUiManager], if defined. Callers should not cache this value, and
   * are expected to only call this if audio voiceover support is enabled.
   */
  private fun getAudioUiManager(): AudioUiManager? {
    val audioUiManagerRetriever = checkNotNull(this.audioUiManagerRetriever) {
      "Expected audio UI manager retriever to be defined when audio voiceover support is enabled"
    }
    return audioUiManagerRetriever()
  }

  private fun createSubmittedAnswer(
    userAnswer: UserAnswer,
    gcsEntityId: String,
    isAnswerCorrect: Boolean,
    interaction: Interaction,
    writtenTranslationContext: WrittenTranslationContext,
    isFlashback: Boolean = false
  ): SubmittedAnswerViewModel? {
    return userAnswer.takeIf { it.hasAnswerToDisplayToUser() }?.let {
      SubmittedAnswerViewModel(
        userAnswer,
        gcsEntityId,
        hasConversationView,
        isSplitView.get()!!,
        playerFeatureSet.conceptCardSupport,
        resourceHandler,
        interaction,
        writtenTranslationContext,
        translationController,
        consoleLogger,
        isFlashback
      ).also { submittedAnswerViewModel ->
        submittedAnswerViewModel.setIsCorrectAnswer(isAnswerCorrect)
        submittedAnswerViewModel.isExtraInteractionAnswerCorrect.set(isAnswerCorrect)
      }
    }
  }

  private fun createFeedbackItem(
    feedback: SubtitledHtml,
    gcsEntityId: String,
    writtenTranslationContext: WrittenTranslationContext
  ): FeedbackViewModel? {
    // Only show feedback if there's some to show.
    val feedbackHtml = translationController.extractString(feedback, writtenTranslationContext)
    if (feedbackHtml.isNotEmpty()) {
      return FeedbackViewModel(
        feedbackHtml,
        gcsEntityId,
        hasConversationView,
        isSplitView.get()!!,
        playerFeatureSet.conceptCardSupport
      )
    }
    return null
  }

  private fun maybeAddNavigationButtons(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    hasPreviousState: Boolean,
    canContinueToNextState: Boolean,
    hasGeneralContinueButton: Boolean,
    stateIsTerminal: Boolean,
    shouldAnimateContinueButton: Boolean,
    continueButtonAnimationTimestampMs: Long,
    flashbackStateName: String?,
    flashbackViewed: Boolean
  ) {
    val hasPreviousButton = playerFeatureSet.backwardNavigation && hasPreviousState
    when {
      hasGeneralContinueButton && playerFeatureSet.forwardNavigation -> {
        addContinueNavigation(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          hasPreviousButton,
          shouldAnimateContinueButton,
          continueButtonAnimationTimestampMs
        )
      }
      canContinueToNextState && playerFeatureSet.forwardNavigation -> {
        addNextButtonNavigation(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          hasPreviousButton
        )
      }
      stateIsTerminal -> {
        if (playerFeatureSet.replaySupport) {
          addReplyButton(conversationPendingItemList, extraInteractionPendingItemList)
        }
        if (playerFeatureSet.returnToTopicNavigation) {
          addReturnTopTopicNavigation(
            conversationPendingItemList,
            extraInteractionPendingItemList,
            hasPreviousButton
          )
        }
      }
      doesMostRecentInteractionRequireExplicitSubmission(conversationPendingItemList) &&
        playerFeatureSet.interactionSupport -> {
        addSubmitButton(
          conversationPendingItemList,
          extraInteractionPendingItemList,
          hasPreviousButton
        )
      }
      // Otherwise, just show the previous button since the interaction itself will push the answer
      // submission.
      !isMostRecentInteractionAutoNavigating(conversationPendingItemList) -> {
        addPreviousButtonNavigation(hasPreviousButton, conversationPendingItemList)
      }
      // Otherwise, there's no navigation button that should be shown since the current interaction
      // handles this or navigation in this context is disabled.
    }
    if (!flashbackStateName.isNullOrBlank() &&
      !flashbackViewed &&
      playerFeatureSet.flashbackNavigationSupport
    ) {
      addFlashbackButton(flashbackStateName).let { viewModel ->
        if (isSplitView.get() == true) {
          extraInteractionPendingItemList += viewModel
        } else {
          conversationPendingItemList += viewModel
        }
      }
    }
  }

  private fun addLessonProgressItem(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    ephemeralState: EphemeralState
  ) {
    // The indicator is assembled whenever the feature is on and the domain has attached checkpoint
    // progress -- which only happens for explorations that contain checkpoints, never practice
    // questions or checkpoint-free explorations. It's shown on pending, completed, and terminal
    // cards; the caller skips flashback cards entirely.
    if (!playerFeatureSet.lessonProgressSupport || !ephemeralState.hasCheckpointProgress()) return

    val checkpointProgress = ephemeralState.checkpointProgress
    val totalCheckpoints = checkpointProgress.totalCheckpointCount
    if (totalCheckpoints < 1) return

    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    val isBetweenCheckpoints = when (ephemeralState.stateTypeCase) {
      // The terminal card represents reaching the final checkpoint.
      StateTypeCase.TERMINAL_STATE -> false
      // Once a card has been completed, show movement toward the next checkpoint. This also keeps
      // previously completed cards at their historical between-checkpoint position.
      StateTypeCase.COMPLETED_STATE -> true
      // Non-checkpoint cards occur after the latest filled checkpoint, so keep the connector
      // halfway forward until the learner reaches the next checkpoint card.
      StateTypeCase.PENDING_STATE ->
        ephemeralState.hasPreviousState && !ephemeralState.state.isCheckpoint
      else -> false
    }
    val lessonProgressViewModel = LessonProgressViewModel(
      completedCount = checkpointProgress.completedCheckpointCount,
      totalCount = totalCheckpoints,
      isBetweenCheckpoints = isBetweenCheckpoints,
      isSplitView = isSplitView.get()!!,
      progressAnimationRequestConsumer = ::consumeShouldAnimateLessonProgress,
      // The indicator draws no on-screen text, so this string is purely the TalkBack content
      // description. Counts are passed as strings because only %s specifiers are allowed in
      // translatable resources.
      contentDescription = resourceHandler.getStringInLocaleWithWrapping(
        R.string.lesson_progress_indicator_content_description,
        checkpointProgress.completedCheckpointCount.toString(),
        totalCheckpoints.toString()
      )
    )
    // The Continue interaction is auto-navigating: it renders its own forward button inline. When
    // that button is the trailing item, the indicator is inserted just above it so it stays above
    // the primary action on every card, matching how it sits above the nav buttons elsewhere.
    val trailingItemIsAutoNavigating =
      (targetList.lastOrNull() as? InteractionAnswerHandler)?.isAutoNavigating() == true
    if (trailingItemIsAutoNavigating) {
      targetList.add(targetList.lastIndex, lessonProgressViewModel)
    } else {
      targetList += lessonProgressViewModel
    }
  }

  private fun shouldAnimateLessonProgress(ephemeralState: EphemeralState): Boolean {
    val completedCurrentCheckpoint =
      previousLessonProgressStateName == ephemeralState.state.name &&
        (!ephemeralState.hasPreviousState || ephemeralState.state.isCheckpoint) &&
        ephemeralState.stateTypeCase == StateTypeCase.COMPLETED_STATE
    val autoNavigatedFromCheckpoint =
      previousLessonProgressWasAtCheckpoint &&
        previousLessonProgressStateName != ephemeralState.state.name &&
        previousLessonProgressCompletedCheckpointCount ==
        ephemeralState.checkpointProgress.completedCheckpointCount &&
        ephemeralState.stateTypeCase == StateTypeCase.PENDING_STATE
    // Navigating forward onto a card that fills the next checkpoint circle. Unlike the two cases
    // above this one follows a completed card, so it isn't gated on the previous state pending.
    val advancedToNewCheckpoint =
      previousLessonProgressStateName != null &&
        previousLessonProgressStateName != ephemeralState.state.name &&
        ephemeralState.checkpointProgress.completedCheckpointCount >
        previousLessonProgressCompletedCheckpointCount
    return !ephemeralState.flashbackState &&
      !previousLessonProgressWasFlashback &&
      (
        advancedToNewCheckpoint ||
          (
            previousLessonProgressStateWasPending &&
              (completedCurrentCheckpoint || autoNavigatedFromCheckpoint)
            )
        )
  }

  private fun updatePendingLessonProgressAnimation(ephemeralState: EphemeralState) {
    if (!playerFeatureSet.lessonProgressSupport || !ephemeralState.hasCheckpointProgress()) {
      pendingLessonProgressAnimationCheckpointCount = null
      return
    }
    val completedCheckpointCount = ephemeralState.checkpointProgress.completedCheckpointCount
    pendingLessonProgressAnimationCheckpointCount = when {
      shouldAnimateLessonProgress(ephemeralState) -> completedCheckpointCount
      ephemeralState.flashbackState -> null
      pendingLessonProgressAnimationCheckpointCount != completedCheckpointCount -> null
      else -> pendingLessonProgressAnimationCheckpointCount
    }
  }

  private fun consumeShouldAnimateLessonProgress(): Boolean {
    return (pendingLessonProgressAnimationCheckpointCount != null).also {
      pendingLessonProgressAnimationCheckpointCount = null
    }
  }

  private fun addSubmitButton(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    hasPreviousButton: Boolean
  ) {
    val canSubmitAnswer = checkNotNull(this.canSubmitAnswer) {
      "Expected non-null submit answer observable for submit button when interaction support " +
        "is enabled"
    }
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    val hasPrevious = if (isSplitView.get()!!) false else hasPreviousButton
    targetList += SubmitButtonViewModel(
      canSubmitAnswer,
      hasConversationView,
      hasPrevious,
      previousNavigationButtonListener,
      fragment as SubmitNavigationButtonListener,
      isSplitView.get()!!
    )
    if (isSplitView.get()!!) {
      // "previous button" should appear in the conversation recycler view only
      addPreviousButtonNavigation(hasPreviousButton, conversationPendingItemList)
    }
  }

  private fun addReturnTopTopicNavigation(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    hasPreviousButton: Boolean
  ) {
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    val hasPrevious = if (isSplitView.get()!!) false else hasPreviousButton
    targetList += ReturnToTopicButtonViewModel(
      hasPrevious,
      hasConversationView,
      previousNavigationButtonListener,
      fragment as ReturnToTopicNavigationButtonListener,
      isSplitView.get()!!
    )
    if (isSplitView.get()!!) {
      // "previous button" should appear in the conversation recycler view only
      addPreviousButtonNavigation(hasPreviousButton, conversationPendingItemList)
    }
  }

  private fun addReplyButton(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>
  ) {
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    targetList +=
      ReplayButtonViewModel(
        hasConversationView,
        fragment as ReplayButtonListener,
        isSplitView.get()!!
      )
  }

  private fun addNextButtonNavigation(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    hasPreviousButton: Boolean
  ) {
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    val hasPrevious = if (isSplitView.get()!!) false else hasPreviousButton
    targetList += NextButtonViewModel(
      hasPrevious,
      hasConversationView,
      previousNavigationButtonListener,
      fragment as NextNavigationButtonListener,
      isSplitView.get()!!
    )
    if (isSplitView.get()!!) {
      // "previous button" should appear in the conversation recycler view only
      addPreviousButtonNavigation(hasPreviousButton, conversationPendingItemList)
    }
  }

  private fun addContinueNavigation(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>,
    hasPreviousButton: Boolean,
    shouldAnimateContinueButton: Boolean,
    continueButtonAnimationTimestampMs: Long
  ) {
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList
    val hasPrevious = if (isSplitView.get()!!) false else hasPreviousButton
    targetList += ContinueNavigationButtonViewModel(
      hasPrevious,
      hasConversationView,
      previousNavigationButtonListener,
      fragment as ContinueNavigationButtonListener,
      isSplitView.get()!!,
      shouldAnimateContinueButton,
      continueButtonAnimationTimestampMs
    )
    if (isSplitView.get()!!) {
      // "previous button" should appear in the conversation recycler view only
      addPreviousButtonNavigation(hasPreviousButton, conversationPendingItemList)
    }
  }

  private fun addPreviousButtonNavigation(
    hasPreviousButton: Boolean,
    itemList: MutableList<StateItemViewModel>
  ) {
    if (hasPreviousButton) {
      itemList += PreviousButtonViewModel(
        hasConversationView,
        previousNavigationButtonListener,
        isSplitView.get()!!
      )
    }
  }

  private fun addFlashbackButton(
    flashbackStateName: String
  ): FlashbackButtonViewModel {
    return FlashbackButtonViewModel(
      hasConversationView,
      isSplitView.get()!!,
      fragment as FlashbackButtonListener,
      flashbackStateName
    )
  }

  private fun addReturnToQuestionButton(
    conversationPendingItemList: MutableList<StateItemViewModel>,
    extraInteractionPendingItemList: MutableList<StateItemViewModel>
  ) {
    val targetList =
      if (isSplitView.get()!!) extraInteractionPendingItemList else conversationPendingItemList

    targetList += ReturnToQuestionViewModel(
      hasConversationView,
      isSplitView.get()!!,
      fragment as ReturnToQuestionButtonListener
    )
  }

  private fun addFlashbackFeedbackItem(
    pendingItemList: MutableList<StateItemViewModel>,
    gcsEntityId: String,
    writtenTranslationContext: WrittenTranslationContext
  ) {
    if (playerFeatureSet.feedbackSupport) {
      val flashbackFeedbackHtml = SubtitledHtml.newBuilder()
        .setHtml(resourceHandler.getStringInLocale(R.string.flashback_state_feedback_text))
        .build()

      createFeedbackItem(flashbackFeedbackHtml, gcsEntityId, writtenTranslationContext)?.let(
        pendingItemList::add
      )
    }
  }

  private fun addFlashbackSolutionItem(
    pendingItemList: MutableList<StateItemViewModel>,
    gcsEntityId: String,
    interaction: Interaction,
    writtenTranslationContext: WrittenTranslationContext
  ) {
    interaction.solution
      .takeIf { it.hasExplanation() && it.hasCorrectAnswer() }
      ?.let { solution ->

        // Stroke width for the solution box border.
        val solutionBoxStrokeWidth =
          context.resources.getDimensionPixelSize(R.dimen.flashback_explanation_box_stroke_width)

        val coreViewModel = solutionViewModelFactory.create(
          solutionSummary = translationController.extractString(
            solution.explanation,
            writtenTranslationContext
          ),
          isSolutionRevealed = ObservableBoolean(true),
          isSolutionExclusive = solution.answerIsExclusive,
          correctAnswer = solution.correctAnswer,
          interaction = interaction,
          writtenTranslationContext = writtenTranslationContext,
          explorationId = gcsEntityId,
          isFlashback = true,
          solutionBoxStrokeWidth = solutionBoxStrokeWidth
        )
        pendingItemList += solutionViewModelFactory.createStateSolutionViewModel(coreViewModel)
      }
  }

  private fun addFlashbackSubmittedAnswerItem(
    pendingItemList: MutableList<StateItemViewModel>,
    rightPendingItemList: MutableList<StateItemViewModel>,
    answersAndResponses: List<AnswerAndResponse>,
    gcsEntityId: String,
    interaction: Interaction,
    writtenTranslationContext: WrittenTranslationContext
  ) {
    answersAndResponses.lastOrNull()?.let { answerAndResponse ->
      if (playerFeatureSet.pastAnswerSupport) {
        if (isSplitView.get()!!) {
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            isAnswerCorrect = true,
            interaction,
            writtenTranslationContext = writtenTranslationContext,
            true
          )?.let(rightPendingItemList::add)
        } else {
          createSubmittedAnswer(
            answerAndResponse.userAnswer,
            gcsEntityId,
            isAnswerCorrect = true,
            interaction,
            writtenTranslationContext = writtenTranslationContext,
            true
          )?.let(pendingItemList::add)
        }
      }
    }
  }

  private fun createBannerConfetti(confettiView: KonfettiView, config: ConfettiConfig) {
    val width = confettiView.width.toFloat()
    val height = confettiView.height.toFloat()
    // Set confetti lifetime to be the same as the congratulations text view.
    val timeToLiveMs = CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS +
      CONGRATULATIONS_TEXT_VIEW_VISIBLE_MILLIS +
      CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS
    val colorsList = ConfettiConfig.primaryColors.map { getColor(context, it) }

    config.startConfettiBurst(
      confettiView,
      xPosition = width / 3,
      yPosition = height / 2,
      minAngle = 180.0,
      maxAngle = 270.0,
      timeToLiveMs,
      delayMs = 0L,
      colorsList
    )
    config.startConfettiBurst(
      confettiView,
      xPosition = width * 2 / 3,
      yPosition = height / 2,
      minAngle = 270.0,
      maxAngle = 370.0,
      timeToLiveMs,
      delayMs = 0L,
      colorsList
    )
  }

  private fun animateCongratulationsTextView(congratulationsText: TextView) {
    congratulationsText.visibility = View.VISIBLE
    val fullAnimationMs = CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS +
      CONGRATULATIONS_TEXT_VIEW_VISIBLE_MILLIS + CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS

    val fadeIn = AlphaAnimation(0f, 1f)
    fadeIn.interpolator = DecelerateInterpolator()
    fadeIn.duration = CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS

    val fadeOut = AlphaAnimation(1f, 0f)
    fadeOut.interpolator = AccelerateInterpolator()
    fadeOut.startOffset = CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS +
      CONGRATULATIONS_TEXT_VIEW_VISIBLE_MILLIS
    fadeOut.duration = CONGRATULATIONS_TEXT_VIEW_FADE_MILLIS

    val animation = AnimationSet(false)
    animation.addAnimation(fadeIn)
    animation.addAnimation(fadeOut)
    congratulationsText.animation = animation

    lifecycleSafeTimerFactory.createTimer(fullAnimationMs).observe(
      fragment,
      Observer {
        congratulationsText.clearAnimation()
        congratulationsText.visibility = View.INVISIBLE
      }
    )
  }

  private fun createEndOfSessionConfetti(confettiView: KonfettiView, config: ConfettiConfig) {
    val timeToLiveMillis = 4000L
    val delayMillis = 500L
    val colorsList = ConfettiConfig.primaryColors.map { getColor(context, it) }

    config.startConfettiBurst(
      confettiView,
      xPosition = 0f,
      yPosition = 0f,
      minAngle = -90.0,
      maxAngle = 90.0,
      timeToLiveMillis,
      delayMillis,
      colorsList
    )
    config.startConfettiBurst(
      confettiView,
      xPosition = confettiView.width.toFloat(),
      yPosition = 0f,
      minAngle = 90.0,
      maxAngle = 270.0,
      timeToLiveMillis,
      delayMillis,
      colorsList
    )
  }

  /**
   * Returns whether there is currently a pending interaction that requires an additional user
   * action to submit the answer.
   */
  private fun doesMostRecentInteractionRequireExplicitSubmission(
    itemList: List<StateItemViewModel>
  ): Boolean {
    return getPendingAnswerHandler(itemList)?.isExplicitAnswerSubmissionRequired() ?: true
  }

  /**
   * Returns whether there is currently a pending interaction that also acts like a navigation
   * button.
   */
  private fun isMostRecentInteractionAutoNavigating(itemList: List<StateItemViewModel>): Boolean {
    return getPendingAnswerHandler(itemList)?.isAutoNavigating() ?: false
  }

  /**
   * Returns the latest [InteractionAnswerHandler] representing the current pending one, or null if
   * there is none.
   */
  fun getPendingAnswerHandler(itemList: List<StateItemViewModel>): InteractionAnswerHandler? {
    // In the future, it may be ideal to make this more robust by actually tracking the handler
    // corresponding to the pending interaction.
    return itemList.findLast { it is InteractionAnswerHandler } as? InteractionAnswerHandler
  }

  /**
   * Builder to construct new [StatePlayerRecyclerViewAssembler]s in a way that allows granular
   * control over the features enabled by the assembler. Instances of this class should be created
   * using its injectable [Factory].
   */
  class Builder private constructor(
    private var accessibilityService: AccessibilityService,
    private val htmlParserFactory: HtmlParser.Factory,
    private val resourceBucketName: String,
    private val entityType: String,
    private val fragment: Fragment,
    private val profileId: LegacyProfileId,
    private val context: Context,
    private val interactionViewModelFactoryMap: Map<String, InteractionItemFactory>,
    private val backgroundCoroutineDispatcher: CoroutineDispatcher,
    private val resourceHandler: AppLanguageResourceHandler,
    private val translationController: TranslationController,
    private val multiTypeBuilderFactory: BindableAdapter.MultiTypeBuilder.Factory,
    private val singleTypeBuilderFactory: BindableAdapter.SingleTypeBuilder.Factory,
    private val userAnswerState: UserAnswerState,
    private val consoleLogger: ConsoleLogger,
    private val conceptCardTagHandlerFactory: ConceptCardTagHandler.Factory,
    private val solutionViewModelFactory: SolutionViewModel.Factory,
    private val enableFlashbackSupport: PlatformParameterValue<Boolean>,
    private val enableLessonProgressVisualization: PlatformParameterValue<Boolean>
  ) {

    private val adapterBuilder: BindableAdapter.MultiTypeBuilder<StateItemViewModel,
      StateItemViewModel.ViewType> = multiTypeBuilderFactory.create { it.viewType }

    /**
     * Tracks features individually enabled for the assembler. No features are enabled by default.
     */
    private val featureSets = mutableSetOf(PlayerFeatureSet())
    private var congratulationsTextView: TextView? = null
    private var congratulationsTextConfettiView: KonfettiView? = null
    private var congratulationsTextConfettiConfig: ConfettiConfig? = null
    private var fullScreenConfettiView: KonfettiView? = null
    private var endOfSessionConfettiConfig: ConfettiConfig? = null
    private var hasConversationView: Boolean = true
    private var canSubmitAnswer: ObservableField<Boolean>? = null
    private var audioActivityId: String? = null
    private var currentStateName: ObservableField<String>? = null
    private var isAudioPlaybackEnabled: ObservableField<Boolean>? = null
    private var audioUiManagerRetriever: AudioUiManagerRetriever? = null
    private val customTagListener = object : HtmlParser.CustomOppiaTagActionListener {
      var proxyListener: HtmlParser.CustomOppiaTagActionListener? = null

      override fun onConceptCardLinkClicked(view: View, skillId: String) {
        proxyListener?.onConceptCardLinkClicked(view, skillId)
      }
    }

    /** Adds support for displaying state content to the learner. */
    fun addContentSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.CONTENT,
        inflateDataBinding = ContentItemBinding::inflate,
        setViewModel = { binding, viewModel ->
          binding.viewModel = viewModel
          binding.htmlContent =
            htmlParserFactory.create(
              resourceBucketName,
              entityType,
              viewModel.gcsEntityId,
              imageCenterAlign = true,
              customOppiaTagActionListener = customTagListener,
              displayLocale = resourceHandler.getDisplayLocale()
            ).parseOppiaHtml(
              viewModel.htmlContent.toString(),
              binding.contentTextView,
              supportsLinks = true,
              supportsConceptCards = viewModel.supportsConceptCards
            )
        },
        transformViewModel = { it as ContentViewModel }
      )
      featureSets += PlayerFeatureSet(contentSupport = true)
      return this
    }

    /** Adds support for displaying feedback to the user when they submit an answer. */
    fun addFeedbackSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.FEEDBACK,
        inflateDataBinding = FeedbackItemBinding::inflate,
        setViewModel = { binding, viewModel ->
          binding.viewModel = viewModel
          binding.htmlContent =
            htmlParserFactory.create(
              resourceBucketName,
              entityType,
              viewModel.gcsEntityId,
              imageCenterAlign = true,
              customOppiaTagActionListener = customTagListener,
              displayLocale = resourceHandler.getDisplayLocale()
            ).parseOppiaHtml(
              viewModel.htmlContent.toString(),
              binding.feedbackTextView,
              supportsLinks = true,
              supportsConceptCards = viewModel.supportsConceptCards
            )
        },
        transformViewModel = { it as FeedbackViewModel }
      )
      featureSets += PlayerFeatureSet(feedbackSupport = true)
      return this
    }

    /**
     * Adds support for rendering interactions and submitting answers to them. The 'continue'
     * interaction is not included since that's considered a navigation interaction.
     *
     * @param canSubmitAnswer an observable boolean that will control whether the interaction
     *     'submit' button is enabled (which can be controlled by interactions in the event that
     *     there's an error which should prevent answer submission).
     */
    fun addInteractionSupport(canSubmitAnswer: ObservableField<Boolean>): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.SELECTION_INTERACTION,
        inflateDataBinding = SelectionInteractionItemBinding::inflate,
        setViewModel = SelectionInteractionItemBinding::setViewModel,
        transformViewModel = { it as SelectionInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.FRACTION_INPUT_INTERACTION,
        inflateDataBinding = FractionInteractionItemBinding::inflate,
        setViewModel = FractionInteractionItemBinding::setViewModel,
        transformViewModel = { it as FractionInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.DRAG_DROP_SORT_INTERACTION,
        inflateDataBinding = DragDropInteractionItemBinding::inflate,
        setViewModel = DragDropInteractionItemBinding::setViewModel,
        transformViewModel = { it as DragAndDropSortInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.IMAGE_REGION_SELECTION_INTERACTION,
        inflateDataBinding = ImageRegionSelectionInteractionItemBinding::inflate,
        setViewModel = ImageRegionSelectionInteractionItemBinding::setViewModel,
        transformViewModel = { it as ImageRegionSelectionInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.NUMERIC_INPUT_INTERACTION,
        inflateDataBinding = NumericInputInteractionItemBinding::inflate,
        setViewModel = NumericInputInteractionItemBinding::setViewModel,
        transformViewModel = { it as NumericInputViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.TEXT_INPUT_INTERACTION,
        inflateDataBinding = TextInputInteractionItemBinding::inflate,
        setViewModel = TextInputInteractionItemBinding::setViewModel,
        transformViewModel = { it as TextInputViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.NUMBER_WITH_UNITS_INPUT_INTERACTION,
        inflateDataBinding = NumberWithUnitsInputInteractionItemBinding::inflate,
        setViewModel = NumberWithUnitsInputInteractionItemBinding::setViewModel,
        transformViewModel = { it as NumberWithUnitsInputViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.RATIO_EXPRESSION_INPUT_INTERACTION,
        inflateDataBinding = RatioInputInteractionItemBinding::inflate,
        setViewModel = RatioInputInteractionItemBinding::setViewModel,
        transformViewModel = { it as RatioExpressionInputInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.NUMERIC_EXPRESSION_INPUT_INTERACTION,
        inflateDataBinding = MathExpressionInteractionsItemBinding::inflate,
        setViewModel = MathExpressionInteractionsItemBinding::setViewModel,
        transformViewModel = { it as MathExpressionInteractionsViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.ALGEBRAIC_EXPRESSION_INPUT_INTERACTION,
        inflateDataBinding = MathExpressionInteractionsItemBinding::inflate,
        setViewModel = MathExpressionInteractionsItemBinding::setViewModel,
        transformViewModel = { it as MathExpressionInteractionsViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.MATH_EQUATION_INPUT_INTERACTION,
        inflateDataBinding = MathExpressionInteractionsItemBinding::inflate,
        setViewModel = MathExpressionInteractionsItemBinding::setViewModel,
        transformViewModel = { it as MathExpressionInteractionsViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.SUBMIT_ANSWER_BUTTON,
        inflateDataBinding = SubmitButtonItemBinding::inflate,
        setViewModel = SubmitButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as SubmitButtonViewModel }
      )
      this.canSubmitAnswer = canSubmitAnswer
      featureSets += PlayerFeatureSet(interactionSupport = true)
      return this
    }

    /** Adds support for displaying previously submitted answers. */
    fun addPastAnswersSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.SUBMITTED_ANSWER,
        inflateDataBinding = SubmittedAnswerItemBinding::inflate,
        setViewModel = { binding, viewModel ->
          binding.viewModel = viewModel
          val userAnswer = viewModel.submittedUserAnswer
          when (userAnswer.textualAnswerCase) {
            UserAnswer.TextualAnswerCase.ITEM_SELECTION_ANSWER -> {
              showSelectionSubmittedAnswer(binding)
              binding.selectionSubmittedAnswerRecyclerView.adapter =
                createSelectionSubmittedAnswerListAdapter(viewModel.getSelectionItemInputType())
              binding.selectionSubmittedAnswerList = viewModel.choiceItems
            }
            UserAnswer.TextualAnswerCase.HTML_ANSWER -> {
              showSingleAnswer(binding)
              val accessibleAnswer = if (userAnswer.contentDescription.isNotEmpty()) {
                userAnswer.contentDescription
              } else null
              val htmlParser = htmlParserFactory.create(
                resourceBucketName,
                entityType,
                viewModel.gcsEntityId,
                imageCenterAlign = false,
                customOppiaTagActionListener = customTagListener,
                displayLocale = resourceHandler.getDisplayLocale()
              )
              viewModel.setSubmittedAnswer(
                htmlParser.parseOppiaHtml(
                  userAnswer.htmlAnswer,
                  binding.submittedAnswerTextView,
                  supportsConceptCards = viewModel.supportsConceptCards
                ),
                accessibleAnswer
              )
            }
            UserAnswer.TextualAnswerCase.LIST_OF_HTML_ANSWERS -> {
              showListOfAnswers(binding)
              binding.submittedListAnswer = userAnswer.listOfHtmlAnswers
              binding.submittedAnswerRecyclerView.adapter =
                createListAnswerAdapter(
                  viewModel.gcsEntityId,
                  viewModel.supportsConceptCards
                )
            }
            else -> {
              showSingleAnswer(binding)
              viewModel.setSubmittedAnswer(
                userAnswer.plainAnswer, accessibleAnswer = userAnswer.contentDescription
              )
            }
          }
        },
        transformViewModel = { it as SubmittedAnswerViewModel }
      )
      featureSets += PlayerFeatureSet(pastAnswerSupport = true)
      return this
    }

    /** Adds support for navigating to flashback state. */
    fun addRedirectionSupport(): Builder {
      if (enableFlashbackSupport.value) {
        adapterBuilder.registerViewDataBinder(
          viewType = StateItemViewModel.ViewType.FLASHBACK_BUTTON,
          inflateDataBinding = FlashbackButtonItemBinding::inflate,
          setViewModel = FlashbackButtonItemBinding::setButtonViewModel,
          transformViewModel = { it as FlashbackButtonViewModel }
        ).registerViewDataBinder(
          viewType = StateItemViewModel.ViewType.RETURN_TO_QUESTION_BUTTON,
          inflateDataBinding = ReturnToQuestionButtonItemBinding::inflate,
          setViewModel = ReturnToQuestionButtonItemBinding::setButtonViewModel,
          transformViewModel = { it as ReturnToQuestionViewModel }
        )
        featureSets += PlayerFeatureSet(flashbackNavigationSupport = true)
      }
      return this
    }

    /** Adds support for displaying state solution to the learner. */
    fun addFlashbackSolutionSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.FLASHBACK_SOLUTION,
        inflateDataBinding = SolutionSummaryBinding::inflate,
        setViewModel = this::bindSolutionViewModel,
        transformViewModel = { it as StateSolutionViewModel }
      )
      featureSets += PlayerFeatureSet(flashbackSolutionSummarySupport = true)
      return this
    }

    private fun bindSolutionViewModel(
      binding: SolutionSummaryBinding,
      solutionViewModel: StateSolutionViewModel
    ) {
      val coreViewModel = solutionViewModel.coreViewModel
      binding.viewModel = coreViewModel

      binding.solutionSummaryLabel.setTypeface(null, Typeface.BOLD)
      binding.solutionSummary.text =
        htmlParserFactory.create(
          resourceBucketName,
          entityType,
          coreViewModel.explorationId,
          customOppiaTagActionListener = customTagListener,
          imageCenterAlign = true,
          displayLocale = resourceHandler.getDisplayLocale()
        ).parseOppiaHtml(
          coreViewModel.solutionSummary,
          binding.solutionSummary,
          supportsLinks = true,
          supportsConceptCards = true
        )
      binding.isListExpanded = true
    }

    private fun createListAnswerAdapter(
      gcsEntityId: String,
      supportsConceptCards: Boolean
    ): BindableAdapter<StringList> {
      return singleTypeBuilderFactory.create<StringList>()
        .registerViewDataBinderWithSameModelType(
          inflateDataBinding = SubmittedAnswerListItemBinding::inflate,
          setViewModel = { binding, viewModel ->
            binding.answerItem = viewModel
            binding.submittedHtmlAnswerRecyclerView.adapter =
              createNestedAdapter(gcsEntityId, supportsConceptCards)
          }
        )
        .build()
    }

    private fun createNestedAdapter(
      gcsEntityId: String,
      supportsConceptCards: Boolean
    ): BindableAdapter<String> {
      return singleTypeBuilderFactory.create<String>()
        .registerViewDataBinderWithSameModelType(
          inflateDataBinding = SubmittedHtmlAnswerItemBinding::inflate,
          setViewModel = { binding, viewModel ->
            binding.htmlContent =
              htmlParserFactory.create(
                resourceBucketName,
                entityType,
                gcsEntityId,
                imageCenterAlign = false,
                customOppiaTagActionListener = customTagListener,
                displayLocale = resourceHandler.getDisplayLocale()
              ).parseOppiaHtml(
                viewModel,
                binding.submittedAnswerContentTextView,
                supportsConceptCards = supportsConceptCards
              )
          }
        )
        .build()
    }

    private fun createSelectionSubmittedAnswerListAdapter(
      selectionItemInputType: SelectionItemInputType
    ): BindableAdapter<SelectionSubmittedItemViewModel> {
      return when (selectionItemInputType) {
        SelectionItemInputType.CHECKBOXES -> {
          singleTypeBuilderFactory.create<SelectionSubmittedItemViewModel>()
            .registerViewDataBinderWithSameModelType(
              inflateDataBinding = ItemSelectionSubmittedAnswerItemsBinding::inflate,
              setViewModel = { binding, viewModel ->
                binding.htmlContent =
                  htmlParserFactory.create(
                    resourceBucketName,
                    entityType,
                    viewModel.entityId,
                    false,
                    displayLocale = viewModel.resourceHandler.getDisplayLocale()
                  ).parseOppiaHtml(
                    translationController.extractString(
                      viewModel.htmlContent,
                      viewModel.writtenTranslationContext
                    ),
                    binding.itemSelectionContentTextView
                  )
                if (viewModel.isSelected) {
                  binding.itemSelectionContentTextView.setTypeface(null, Typeface.BOLD)
                  binding.submittedAnswerLabelTextView.visibility = View.VISIBLE
                }
                binding.viewModel = viewModel
              }
            )
            .build()
        }

        SelectionItemInputType.RADIO_BUTTONS -> {
          singleTypeBuilderFactory.create<SelectionSubmittedItemViewModel>()
            .registerViewDataBinderWithSameModelType(
              inflateDataBinding = MultipleChoiceSubmittedAnswerItemsBinding::inflate,
              setViewModel = { binding, viewModel ->
                binding.htmlContent =
                  htmlParserFactory.create(
                    resourceBucketName,
                    entityType,
                    viewModel.entityId,
                    /* imageCenterAlign= */ false,
                    displayLocale = viewModel.resourceHandler.getDisplayLocale()
                  ).parseOppiaHtml(
                    translationController.extractString(
                      viewModel.htmlContent,
                      viewModel.writtenTranslationContext
                    ),
                    binding.multipleChoiceContentTextView
                  )
                if (viewModel.isSelected) {
                  binding.multipleChoiceContentTextView.setTypeface(null, Typeface.BOLD)
                  binding.submittedAnswerLabelTextView.visibility = View.VISIBLE
                }
                binding.viewModel = viewModel
              }
            )
            .build()
        }
      }
    }

    private fun showSingleAnswer(binding: ViewDataBinding) {
      when (binding) {
        is SubmittedAnswerItemBinding -> {
          binding.selectionSubmittedAnswerRecyclerView.visibility = View.GONE
          binding.submittedAnswerRecyclerView.visibility = View.GONE
          binding.submittedAnswerTextView.visibility = View.VISIBLE
        }
      }
    }

    private fun showListOfAnswers(binding: ViewDataBinding) {
      when (binding) {
        is SubmittedAnswerItemBinding -> {
          binding.selectionSubmittedAnswerRecyclerView.visibility = View.GONE
          binding.submittedAnswerRecyclerView.visibility = View.VISIBLE
          binding.submittedAnswerTextView.visibility = View.GONE
        }
      }
    }

    private fun showSelectionSubmittedAnswer(binding: ViewDataBinding) {
      when (binding) {
        is SubmittedAnswerItemBinding -> {
          binding.submittedAnswerRecyclerView.visibility = View.GONE
          binding.submittedAnswerTextView.visibility = View.GONE
          binding.selectionSubmittedAnswerRecyclerView.visibility = View.VISIBLE
        }
      }
    }

    /**
     * Adds support for automatically collapsing past wrong answers. This feature is not enabled
     * without [addPastAnswersSupport] also being enabled.
     */
    fun addWrongAnswerCollapsingSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.PREVIOUS_RESPONSES_HEADER,
        inflateDataBinding = PreviousResponsesHeaderItemBinding::inflate,
        setViewModel = PreviousResponsesHeaderItemBinding::setViewModel,
        transformViewModel = { it as PreviousResponsesHeaderViewModel }
      )
      featureSets += PlayerFeatureSet(wrongAnswerCollapsing = true)
      return this
    }

    /** Adds support for navigating to previously completed states. */
    fun addBackwardNavigationSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.PREVIOUS_NAVIGATION_BUTTON,
        inflateDataBinding = PreviousButtonItemBinding::inflate,
        setViewModel = PreviousButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as PreviousButtonViewModel }
      )
      featureSets += PlayerFeatureSet(backwardNavigation = true)
      return this
    }

    /**
     * Adds support for navigating to next states. Note that this also enables the 'Continue'
     * interaction.
     */
    fun addForwardNavigationSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.CONTINUE_INTERACTION,
        inflateDataBinding = ContinueInteractionItemBinding::inflate,
        setViewModel = ContinueInteractionItemBinding::setViewModel,
        transformViewModel = { it as ContinueInteractionViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.CONTINUE_NAVIGATION_BUTTON,
        inflateDataBinding = ContinueNavigationButtonItemBinding::inflate,
        setViewModel = ContinueNavigationButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as ContinueNavigationButtonViewModel }
      ).registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.NEXT_NAVIGATION_BUTTON,
        inflateDataBinding = NextButtonItemBinding::inflate,
        setViewModel = NextButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as NextButtonViewModel }
      )
      featureSets += PlayerFeatureSet(forwardNavigation = true)
      return this
    }

    /**
     * Adds support for displaying the lesson progress indicator that shows the learner how far they
     * are through the exploration's checkpoints. Only enabled when the feature flag is on.
     */
    fun addLessonProgressIndicatorSupport(): Builder {
      if (enableLessonProgressVisualization.value) {
        adapterBuilder.registerViewDataBinder(
          viewType = StateItemViewModel.ViewType.LESSON_PROGRESS_INDICATOR,
          inflateDataBinding = LessonProgressIndicatorItemBinding::inflate,
          setViewModel = LessonProgressIndicatorItemBinding::setViewModel,
          transformViewModel = { it as LessonProgressViewModel }
        )
        featureSets += PlayerFeatureSet(lessonProgressSupport = true)
      }
      return this
    }

    /**
     * Adds support for displaying a button that allows the learner to replay the lesson experience.
     */
    fun addReplayButtonSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.REPLAY_NAVIGATION_BUTTON,
        inflateDataBinding = ReplayButtonItemBinding::inflate,
        setViewModel = ReplayButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as ReplayButtonViewModel }
      )
      featureSets += PlayerFeatureSet(replaySupport = true)
      return this
    }

    /**
     * Adds support for displaying a 'return to topic' button at the end of the lesson experience.
     */
    fun addReturnToTopicSupport(): Builder {
      adapterBuilder.registerViewDataBinder(
        viewType = StateItemViewModel.ViewType.RETURN_TO_TOPIC_NAVIGATION_BUTTON,
        inflateDataBinding = ReturnToTopicButtonItemBinding::inflate,
        setViewModel = ReturnToTopicButtonItemBinding::setButtonViewModel,
        transformViewModel = { it as ReturnToTopicButtonViewModel }
      )
      featureSets += PlayerFeatureSet(returnToTopicNavigation = true)
      return this
    }

    /**
     * Adds support for displaying a congratulations answer when the learner submits a correct
     * answer.
     */
    fun addCelebrationForCorrectAnswers(
      congratulationsTextView: TextView,
      congratulationsTextConfettiView: KonfettiView,
      confettiConfig: ConfettiConfig
    ): Builder {
      this.congratulationsTextView = congratulationsTextView
      this.congratulationsTextConfettiView = congratulationsTextConfettiView
      this.congratulationsTextConfettiConfig = confettiConfig
      featureSets += PlayerFeatureSet(showCelebrationOnCorrectAnswer = true)
      return this
    }

    /**
     * Adds support for displaying a confetti animation when the learner completes an entire
     * exploration.
     */
    fun addCelebrationForEndOfSession(
      fullScreenConfettiView: KonfettiView,
      confettiConfig: ConfettiConfig
    ): Builder {
      this.endOfSessionConfettiConfig = confettiConfig
      this.fullScreenConfettiView = fullScreenConfettiView
      featureSets += PlayerFeatureSet(showCelebrationAtEndOfSession = true)
      return this
    }

    /**
     * Adds support for displaying with proper alignment and background.
     */
    fun hasConversationView(hasConversationView: Boolean): Builder {
      this.hasConversationView = hasConversationView
      return this
    }

    /** Adds support for showing hints & possibly a solution when the learner gets stuck. */
    fun addHintsAndSolutionsSupport(): Builder {
      featureSets += PlayerFeatureSet(hintsAndSolutionsSupport = true)
      return this
    }

    /**
     * Adds support for audio voiceovers, when available, which the learner can use to read out both
     * card contents and feedback responses.
     *
     * @param audioActivityId the specified activity (e.g. exploration) ID
     * @param currentStateName observable field for tracking the name of the currently loaded state.
     *     The value of this field should be retained across configuration changes.
     * @param isAudioPlaybackEnabled observable field tracking whether audio playback is enabled.
     *     The value of this field should be retained across configuration changes.
     * @param audioUiManagerRetriever a synchronous, UI-thread-only retriever of the current
     *     [AudioUiManager], if any is present. This assembler guarantees it will never cache the
     *     manager itself, and will always re-fetch it when performing operations. Callers are
     *     responsible for ensuring consistency across multiple managers. The retriever itself will
     *     be cached, so any implicit references held by it will survive for the lifetime of the
     *     assembler.
     */
    fun addAudioVoiceoverSupport(
      audioActivityId: String,
      currentStateName: ObservableField<String>,
      isAudioPlaybackEnabled: ObservableField<Boolean>,
      audioUiManagerRetriever: () -> AudioUiManager?
    ): Builder {
      this.audioActivityId = audioActivityId
      this.currentStateName = currentStateName
      this.isAudioPlaybackEnabled = isAudioPlaybackEnabled
      this.audioUiManagerRetriever = audioUiManagerRetriever
      featureSets += PlayerFeatureSet(supportAudioVoiceovers = true)
      return this
    }

    /** Adds support for enabling concept cards links in explorations when the user gets stuck. */
    fun addConceptCardSupport(): Builder {
      featureSets += PlayerFeatureSet(conceptCardSupport = true)
      return this
    }

    /**
     * Returns a new [StatePlayerRecyclerViewAssembler] based on the builder-specified
     * configuration.
     */
    fun build(): StatePlayerRecyclerViewAssembler {
      val playerFeatureSet = featureSets.reduce(PlayerFeatureSet::union)
      val assembler = StatePlayerRecyclerViewAssembler(
        accessibilityService,
        /* adapter= */ adapterBuilder.build(),
        /* rhsAdapter= */ adapterBuilder.build(),
        playerFeatureSet,
        fragment,
        profileId,
        context,
        congratulationsTextView,
        congratulationsTextConfettiView,
        congratulationsTextConfettiConfig,
        fullScreenConfettiView,
        endOfSessionConfettiConfig,
        canSubmitAnswer,
        audioActivityId,
        currentStateName,
        isAudioPlaybackEnabled,
        audioUiManagerRetriever,
        interactionViewModelFactoryMap,
        backgroundCoroutineDispatcher,
        hasConversationView,
        resourceHandler,
        translationController,
        userAnswerState,
        consoleLogger,
        conceptCardTagHandlerFactory,
        solutionViewModelFactory
      )
      if (playerFeatureSet.conceptCardSupport) {
        customTagListener.proxyListener = assembler
      }
      return assembler
    }

    /** Fragment injectable factory to create new [Builder]s. */
    class Factory @Inject constructor(
      private val accessibilityService: AccessibilityService,
      private val htmlParserFactory: HtmlParser.Factory,
      private val fragment: Fragment,
      private val context: Context,
      private val interactionViewModelFactoryMap: Map<
        String, @JvmSuppressWildcards InteractionItemFactory>,
      @BackgroundDispatcher private val backgroundCoroutineDispatcher: CoroutineDispatcher,
      private val resourceHandler: AppLanguageResourceHandler,
      private val translationController: TranslationController,
      private val multiAdapterBuilderFactory: BindableAdapter.MultiTypeBuilder.Factory,
      private val singleAdapterFactory: BindableAdapter.SingleTypeBuilder.Factory,
      private val consoleLogger: ConsoleLogger,
      private val conceptCardTagHandlerFactory: ConceptCardTagHandler.Factory,
      private val solutionViewModelFactory: SolutionViewModel.Factory,
      @EnableFlashbackSupport private val enableFlashbackSupport: PlatformParameterValue<Boolean>,
      @EnableLessonProgressVisualization
      private val enableLessonProgressVisualization: PlatformParameterValue<Boolean>
    ) {
      /**
       * Returns a new [Builder] for the specified GCS resource bucket information for loading
       * assets, and the current logged in [LegacyProfileId].
       */
      fun create(
        resourceBucketName: String,
        entityType: String,
        profileId: LegacyProfileId,
        userAnswerState: UserAnswerState
      ): Builder {
        return Builder(
          accessibilityService,
          htmlParserFactory,
          resourceBucketName,
          entityType,
          fragment,
          profileId,
          context,
          interactionViewModelFactoryMap,
          backgroundCoroutineDispatcher,
          resourceHandler,
          translationController,
          multiAdapterBuilderFactory,
          singleAdapterFactory,
          userAnswerState,
          consoleLogger,
          conceptCardTagHandlerFactory,
          solutionViewModelFactory,
          enableFlashbackSupport,
          enableLessonProgressVisualization
        )
      }
    }
  }

  /** Feature tracker for the assembler to help dictate how binding should behave. */
  private data class PlayerFeatureSet(
    val contentSupport: Boolean = false,
    val feedbackSupport: Boolean = false,
    val interactionSupport: Boolean = false,
    val pastAnswerSupport: Boolean = false,
    val wrongAnswerCollapsing: Boolean = false,
    val backwardNavigation: Boolean = false,
    val forwardNavigation: Boolean = false,
    val replaySupport: Boolean = false,
    val returnToTopicNavigation: Boolean = false,
    val showCelebrationOnCorrectAnswer: Boolean = false,
    val showCelebrationAtEndOfSession: Boolean = false,
    val hintsAndSolutionsSupport: Boolean = false,
    val supportAudioVoiceovers: Boolean = false,
    val conceptCardSupport: Boolean = false,
    val flashbackNavigationSupport: Boolean = false,
    val flashbackSolutionSummarySupport: Boolean = false,
    val lessonProgressSupport: Boolean = false
  ) {
    /**
     * Returns a union of this feature set with other one. Loosely based on
     * https://stackoverflow.com/a/49605849.
     */
    fun union(other: PlayerFeatureSet): PlayerFeatureSet {
      return PlayerFeatureSet(
        contentSupport = contentSupport || other.contentSupport,
        feedbackSupport = feedbackSupport || other.feedbackSupport,
        interactionSupport = interactionSupport || other.interactionSupport,
        pastAnswerSupport = pastAnswerSupport || other.pastAnswerSupport,
        wrongAnswerCollapsing = wrongAnswerCollapsing || other.wrongAnswerCollapsing,
        backwardNavigation = backwardNavigation || other.backwardNavigation,
        forwardNavigation = forwardNavigation || other.forwardNavigation,
        replaySupport = replaySupport || other.replaySupport,
        returnToTopicNavigation = returnToTopicNavigation || other.returnToTopicNavigation,
        showCelebrationOnCorrectAnswer = showCelebrationOnCorrectAnswer ||
          other.showCelebrationOnCorrectAnswer,
        showCelebrationAtEndOfSession = showCelebrationAtEndOfSession ||
          other.showCelebrationAtEndOfSession,
        hintsAndSolutionsSupport = hintsAndSolutionsSupport || other.hintsAndSolutionsSupport,
        supportAudioVoiceovers = supportAudioVoiceovers || other.supportAudioVoiceovers,
        conceptCardSupport = conceptCardSupport || other.conceptCardSupport,
        flashbackNavigationSupport = flashbackNavigationSupport || other.flashbackNavigationSupport,
        flashbackSolutionSummarySupport = flashbackSolutionSummarySupport ||
          other.flashbackSolutionSummarySupport,
        lessonProgressSupport = lessonProgressSupport || other.lessonProgressSupport
      )
    }
  }

  private companion object {
    // Delay slightly so TalkBack finishes announcing the submitted answer / submit button events
    // before reading the feedback, preventing the feedback announcement from being cut off.
    private const val FEEDBACK_ANNOUNCEMENT_DELAY_MS = 800L

    private fun UserAnswer.hasAnswerToDisplayToUser(): Boolean {
      return when (textualAnswerCase) {
        UserAnswer.TextualAnswerCase.HTML_ANSWER -> htmlAnswer.isNotEmpty()
        UserAnswer.TextualAnswerCase.PLAIN_ANSWER -> plainAnswer.isNotEmpty()
        UserAnswer.TextualAnswerCase.LIST_OF_HTML_ANSWERS ->
          listOfHtmlAnswers.setOfHtmlStringsOrBuilderList.isNotEmpty()
        UserAnswer.TextualAnswerCase.ITEM_SELECTION_ANSWER ->
          itemSelectionAnswer.selectedIndexesList.isNotEmpty()
        UserAnswer.TextualAnswerCase.TEXTUALANSWER_NOT_SET, null -> false
      }
    }
  }

  /** Saves the assembler's configuration-change state to a protobuf message. */
  fun saveState(): StatePlayerRecyclerViewAssemblerState {
    return StatePlayerRecyclerViewAssemblerState.newBuilder()
      .setHasPreviousResponsesExpanded(hasPreviousResponsesExpanded)
      .setPreviousLessonProgressStateName(previousLessonProgressStateName.orEmpty())
      .setPreviousLessonProgressStateWasPending(previousLessonProgressStateWasPending)
      .setPreviousLessonProgressWasFlashback(previousLessonProgressWasFlashback)
      .setPreviousLessonProgressWasAtCheckpoint(previousLessonProgressWasAtCheckpoint)
      .setPreviousLessonProgressCompletedCheckpointCount(
        previousLessonProgressCompletedCheckpointCount
      )
      .setPendingLessonProgressAnimationCheckpointCount(
        pendingLessonProgressAnimationCheckpointCount ?: 0
      )
      .build()
  }

  /** Restores the assembler's configuration-change state from a protobuf message. */
  fun restoreState(state: StatePlayerRecyclerViewAssemblerState) {
    hasPreviousResponsesExpanded = state.hasPreviousResponsesExpanded
    previousLessonProgressStateName =
      state.previousLessonProgressStateName.takeIf(String::isNotEmpty)
    previousLessonProgressStateWasPending = state.previousLessonProgressStateWasPending
    previousLessonProgressWasFlashback = state.previousLessonProgressWasFlashback
    previousLessonProgressWasAtCheckpoint = state.previousLessonProgressWasAtCheckpoint
    previousLessonProgressCompletedCheckpointCount =
      state.previousLessonProgressCompletedCheckpointCount
    pendingLessonProgressAnimationCheckpointCount =
      state.pendingLessonProgressAnimationCheckpointCount.takeIf { it > 0 }
  }
}
