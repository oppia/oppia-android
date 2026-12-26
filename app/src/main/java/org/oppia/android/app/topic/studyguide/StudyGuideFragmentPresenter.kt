package org.oppia.android.app.topic.studyguide

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.oppia.android.app.databinding.databinding.StudyGuideFragmentBinding
import org.oppia.android.app.databinding.databinding.StudyGuideSectionContentBinding
import org.oppia.android.app.databinding.databinding.StudyGuideSectionHeadingBinding
import org.oppia.android.app.fragment.FragmentScope
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.ReadingTextSize
import org.oppia.android.app.model.StudyGuideFragmentArguments
import org.oppia.android.app.model.StudyGuideFragmentStateBundle
import org.oppia.android.app.recyclerview.BindableAdapter
import org.oppia.android.app.topic.conceptcard.ConceptCardFragment
import org.oppia.android.app.topic.studyguide.StudyGuideFragment.Companion.STUDY_GUIDE_FRAGMENT_ARGUMENTS_KEY
import org.oppia.android.app.topic.studyguide.StudyGuideFragment.Companion.STUDY_GUIDE_FRAGMENT_SAVED_STATE_KEY
import org.oppia.android.app.translation.AppLanguageResourceHandler
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.FontScaleConfigurationUtil
import org.oppia.android.domain.oppialogger.OppiaLogger
import org.oppia.android.domain.oppialogger.analytics.AnalyticsController
import org.oppia.android.domain.profile.ProfileManagementController
import org.oppia.android.util.data.AsyncResult
import org.oppia.android.util.data.DataProviders.Companion.toLiveData
import org.oppia.android.util.extensions.getProto
import org.oppia.android.util.extensions.putProto
import org.oppia.android.util.gcsresource.DefaultResourceBucketName
import org.oppia.android.util.parser.html.HtmlParser
import org.oppia.android.util.parser.html.TopicHtmlParserEntityType
import org.oppia.android.util.parser.html.WorkedExampleLabels
import org.oppia.android.util.platformparameter.EnableWorkedExamples
import org.oppia.android.util.platformparameter.PlatformParameterValue
import org.oppia.android.util.profile.toProfileIdPreservingZero
import javax.inject.Inject

/** Presenter for [StudyGuideFragment], sets up bindings from ViewModel. */
@FragmentScope
class StudyGuideFragmentPresenter @Inject constructor(
  private val fragment: Fragment,
  private val oppiaLogger: OppiaLogger,
  private val analyticsController: AnalyticsController,
  private val htmlParserFactory: HtmlParser.Factory,
  @DefaultResourceBucketName private val resourceBucketName: String,
  @TopicHtmlParserEntityType private val entityType: String,
  private val appLanguageResourceHandler: AppLanguageResourceHandler,
  private val studyGuideViewModelFactory: StudyGuideViewModel.Factory,
  private val multiTypeBuilderFactory: BindableAdapter.MultiTypeBuilder.Factory,
  private val fontScaleConfigurationUtil: FontScaleConfigurationUtil,
  private val profileManagementController: ProfileManagementController,
  @EnableWorkedExamples
  private val enableWorkedExamples: PlatformParameterValue<Boolean>
) : HtmlParser.CustomOppiaTagActionListener {
  private lateinit var profileId: LegacyProfileId
  private lateinit var topicId: String
  private lateinit var viewModel: StudyGuideViewModel
  private lateinit var bindingAdapter: BindableAdapter<StudyGuideItemViewModel>

  /** Handles the [Fragment.onAttach] portion of [StudyGuideFragment]'s lifecycle. */
  fun handleAttach(context: Context) {
    fontScaleConfigurationUtil.adjustFontScale(context, retrieveReadingTextSize())
  }

  /** Handles the [Fragment.onCreateView] portion of [StudyGuideFragment]'s lifecycle. */
  fun handleCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    topicId: String,
    subtopicIndex: Int,
    profileId: LegacyProfileId,
    subtopicListSize: Int,
    expandedSectionIndices: List<Int>? = null
  ): View? {
    this.profileId = profileId
    this.topicId = topicId

    val binding =
      StudyGuideFragmentBinding.inflate(
        inflater,
        container,
        /* attachToRoot= */ false
      )
    viewModel = studyGuideViewModelFactory.create(
      topicId,
      subtopicIndex,
      profileId,
      subtopicListSize,
      expandedSectionIndices
    )

    logStudyGuideEvent(topicId, subtopicIndex)

    bindingAdapter = createRecyclerViewAdapter()
    binding.studyGuideSectionRecyclerView.adapter = bindingAdapter

    binding.let {
      it.viewModel = viewModel
      it.lifecycleOwner = fragment
    }

    profileManagementController.getProfile(profileId.toProfileIdPreservingZero())
      .toLiveData().observe(
        fragment
      ) { result ->
        val readingTextSize = retrieveReadingTextSize()
        if (result is AsyncResult.Success) {
          if (result.value.readingTextSize != readingTextSize) {
            // Since text views are based on sp for sizing, the activity needs to be recreated so that
            // sp can be correctly recomputed.
            fragment.requireActivity().recreate()
          }
        }
      }
    return binding.root
  }

  /** Dismisses the concept card fragment if it's currently active in this fragment. */
  fun dismissConceptCard() {
    ConceptCardFragment.dismissAll(fragment.childFragmentManager)
  }

  /** Saves the current expanded state of the study guide sections into the given [outState]. */
  fun handleSaveInstanceState(outState: Bundle) {
    val stateBundle = StudyGuideFragmentStateBundle.newBuilder().apply {
      addAllExpandedSectionIndices(viewModel.getExpandedSectionIndices())
    }.build()
    outState.putProto(STUDY_GUIDE_FRAGMENT_SAVED_STATE_KEY, stateBundle)
  }

  private fun createRecyclerViewAdapter(): BindableAdapter<StudyGuideItemViewModel> {
    return multiTypeBuilderFactory.create<StudyGuideItemViewModel, ViewType> { viewModel ->
      when (viewModel) {
        is StudyGuideSectionHeadingViewModel -> ViewType.SECTION_HEADING
        is StudyGuideSectionContentViewModel -> ViewType.SECTION_CONTENT
        else -> throw IllegalArgumentException("Encountered unexpected view model: $viewModel")
      }
    }
      .registerViewDataBinder(
        viewType = ViewType.SECTION_HEADING,
        inflateDataBinding = StudyGuideSectionHeadingBinding::inflate,
        setViewModel = this::bindSectionHeading,
        transformViewModel = { it as StudyGuideSectionHeadingViewModel }
      )
      .registerViewDataBinder(
        viewType = ViewType.SECTION_CONTENT,
        inflateDataBinding = StudyGuideSectionContentBinding::inflate,
        setViewModel = this::bindSectionContent,
        transformViewModel = { it as StudyGuideSectionContentViewModel }
      )
      .build()
  }

  private fun bindSectionHeading(
    binding: StudyGuideSectionHeadingBinding,
    headingViewModel: StudyGuideSectionHeadingViewModel
  ) {
    binding.viewModel = headingViewModel
    headingViewModel.setExpansionToggleListener { sectionIndex ->
      val contentPosition = sectionIndex * 2 + 1
      bindingAdapter.notifyItemChanged(contentPosition)
    }
    binding.executePendingBindings()
  }

  private fun bindSectionContent(
    binding: StudyGuideSectionContentBinding,
    contentViewModel: StudyGuideSectionContentViewModel
  ) {
    binding.viewModel = contentViewModel
    binding.studyGuideSectionContentText.text = htmlParserFactory.create(
      resourceBucketName,
      entityType,
      topicId,
      imageCenterAlign = true,
      customOppiaTagActionListener = this,
      displayLocale = appLanguageResourceHandler.getDisplayLocale()
    ).parseOppiaHtml(
      contentViewModel.contentHtml,
      binding.studyGuideSectionContentText,
      supportsLinks = true,
      linkRoleDescription = appLanguageResourceHandler.getStringInLocale(
        R.string.accessibility_link_role_description
      ),
      supportsConceptCards = true,
      workedExampleLabels = retrieveWorkedExampleLabels()
    )
    binding.executePendingBindings()
  }

  /**
   * Returns the labels to display with worked examples, or null if the worked examples feature is
   * disabled (in which case worked examples aren't displayed at all).
   */
  private fun retrieveWorkedExampleLabels(): WorkedExampleLabels? {
    return if (enableWorkedExamples.value) {
      WorkedExampleLabels(
        questionLabel =
          appLanguageResourceHandler.getStringInLocale(R.string.worked_example_question_label),
        answerLabel =
          appLanguageResourceHandler.getStringInLocale(R.string.worked_example_answer_label)
      )
    } else null
  }

  override fun onConceptCardLinkClicked(view: View, skillId: String) {
    ConceptCardFragment.bringToFrontOrCreateIfNew(skillId, profileId, fragment.childFragmentManager)
  }

  private enum class ViewType {
    /** Represents the view type for a study guide section's heading. */
    SECTION_HEADING,

    /** Represents the view type for a study guide section's content. */
    SECTION_CONTENT
  }

  private fun logStudyGuideEvent(topicId: String, subTopicId: Int) {
    // Reuses the revision card event since study guides are its successor screen.
    analyticsController.logImportantEvent(
      oppiaLogger.createOpenRevisionCardContext(topicId, subTopicId),
      profileId
    )
  }

  private fun retrieveReadingTextSize(): ReadingTextSize {
    return fragment.requireArguments()
      .getProto(
        STUDY_GUIDE_FRAGMENT_ARGUMENTS_KEY,
        StudyGuideFragmentArguments.getDefaultInstance()
      ).readingTextSize
  }
}
