package org.oppia.android.app.topic

import android.text.Layout
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import org.oppia.android.app.databinding.databinding.TopicFragmentBinding
import org.oppia.android.app.fragment.FragmentScope
import org.oppia.android.app.model.LegacyProfileId
import org.oppia.android.app.model.Spotlight
import org.oppia.android.app.spotlight.SpotlightManager
import org.oppia.android.app.spotlight.SpotlightShape
import org.oppia.android.app.spotlight.SpotlightTarget
import org.oppia.android.app.translation.AppLanguageResourceHandler
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.edgetoedge.EdgeToEdgeHelper
import org.oppia.android.domain.oppialogger.OppiaLogger
import org.oppia.android.domain.oppialogger.analytics.AnalyticsController
import org.oppia.android.util.accessibility.AccessibilityService
import org.oppia.android.util.platformparameter.EnableEdgeToEdge
import org.oppia.android.util.platformparameter.EnableTopicInfoTab
import org.oppia.android.util.platformparameter.EnableTopicPracticeTab
import org.oppia.android.util.platformparameter.PlatformParameterValue
import javax.inject.Inject

/** The presenter for [TopicFragment]. */
@FragmentScope
class TopicFragmentPresenter @Inject constructor(
  private val activity: AppCompatActivity,
  private val fragment: Fragment,
  private val viewModel: TopicViewModel,
  private val oppiaLogger: OppiaLogger,
  private val analyticsController: AnalyticsController,
  @EnableTopicInfoTab private val enableTopicInfoTabFlag: PlatformParameterValue<Boolean>,
  @EnableTopicPracticeTab private val enableTopicPracticeTabFlag: PlatformParameterValue<Boolean>,
  private val resourceHandler: AppLanguageResourceHandler,
  @EnableEdgeToEdge private val enableEdgeToEdge: PlatformParameterValue<Boolean>
) {
  @Inject
  lateinit var accessibilityService: AccessibilityService

  private lateinit var tabLayout: TabLayout
  private lateinit var profileId: LegacyProfileId
  private lateinit var topicId: String
  private lateinit var storyId: String
  private lateinit var viewPager: ViewPager2

  private var enableTopicInfoTab: Boolean = enableTopicInfoTabFlag.value
  private var enableTopicPracticeTab: Boolean = false
    set(hasPracticeQuestions) {
      field = enableTopicPracticeTabFlag.value && hasPracticeQuestions
    }

  fun handleCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    profileId: LegacyProfileId,
    classroomId: String,
    topicId: String,
    storyId: String,
    isConfigChanged: Boolean
  ): View {
    val binding = TopicFragmentBinding.inflate(
      inflater,
      container,
      /* attachToRoot= */ false
    )
    binding.lifecycleOwner = fragment
    this.storyId = storyId
    viewPager = binding.root.findViewById(R.id.topic_tabs_viewpager) as ViewPager2
    tabLayout = binding.root.findViewById(R.id.topic_tabs_container) as TabLayout
    this.profileId = profileId
    this.topicId = topicId

    binding.topicToolbar.setNavigationOnClickListener { activity.finish() }
    if (!accessibilityService.isScreenReaderEnabled()) {
      binding.topicToolbarTitle.setOnClickListener {
        binding.topicToolbarTitle.isSelected = true
      }
    }
    viewModel.setProfileId(profileId)
    viewModel.setTopicId(topicId)
    binding.viewModel = viewModel

    viewModel.hasPracticeQuestions.observe(fragment) { hasPracticeQuestions ->
      enableTopicPracticeTab = hasPracticeQuestions

      setUpViewPager(
        viewPager,
        classroomId,
        topicId,
        isConfigChanged
      )
    }

    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.applyToAppBarLayout(
        activity,
        binding.topicToolbar,
        R.color.component_color_shared_activity_status_bar_color
      )
    }

    return binding.root
  }

  /** Requests the spotlights required in this activity to be enqueued. */
  fun startSpotlight() {
    viewModel.numberOfChaptersCompletedLiveData.observe(fragment) { numberOfChaptersCompleted ->
      if (numberOfChaptersCompleted != null) {
        val lessonsTabView = tabLayout.getTabAt(computeTabPosition(TopicTab.LEARN))?.view
        lessonsTabView?.let {
          val lessonsTabSpotlightTarget = SpotlightTarget(
            lessonsTabView,
            resourceHandler.getStringInLocale(R.string.topic_lessons_tab_spotlight_hint),
            SpotlightShape.RoundedRectangle,
            Spotlight.FeatureCase.TOPIC_LESSON_TAB
          )
          checkNotNull(getSpotlightManager()).requestSpotlight(lessonsTabSpotlightTarget)

          if (numberOfChaptersCompleted > 2) {
            val revisionTabView = tabLayout.getTabAt(computeTabPosition(TopicTab.STUDY))?.view
            val revisionTabSpotlightTarget = SpotlightTarget(
              revisionTabView!!,
              resourceHandler.getStringInLocale(R.string.topic_revision_tab_spotlight_hint),
              SpotlightShape.RoundedRectangle,
              Spotlight.FeatureCase.TOPIC_REVISION_TAB
            )
            checkNotNull(getSpotlightManager()).requestSpotlight(revisionTabSpotlightTarget)
          }
        }
      }
    }
  }

  private fun getSpotlightManager(): SpotlightManager? {
    return fragment.requireActivity().supportFragmentManager.findFragmentByTag(
      SpotlightManager.SPOTLIGHT_FRAGMENT_TAG
    ) as? SpotlightManager
  }

  private fun setCurrentTab(tab: TopicTab) {
    viewPager.setCurrentItem(computeTabPosition(tab), true)
  }

  private fun computeTabPosition(tab: TopicTab): Int {
    return tab.getPosition(enableTopicInfoTab, enableTopicPracticeTab)
  }

  private fun setUpViewPager(
    viewPager2: ViewPager2,
    classroomId: String,
    topicId: String,
    isConfigChanged: Boolean
  ) {
    val adapter =
      ViewPagerAdapter(
        fragment,
        profileId,
        classroomId,
        topicId,
        storyId,
        enableTopicInfoTab,
        enableTopicPracticeTab
      )
    viewPager2.adapter = adapter
    TabLayoutMediator(tabLayout, viewPager2) { tab, position ->
      val topicTab = TopicTab.getTabForPosition(
        position,
        enableTopicInfoTab,
        enableTopicPracticeTab
      )
      tab.text = resourceHandler.getStringInLocale(topicTab.tabLabelResId)
      tab.icon = ContextCompat.getDrawable(activity, topicTab.tabIconResId)
      tab.contentDescription = resourceHandler.getStringInLocale(topicTab.contentDescriptionResId)
    }.attach()
    tabLayout.doOnPreDraw { makeTabsScrollableIfLabelsAreCutOff() }
    if (!isConfigChanged && topicId.isNotEmpty()) {
      if (enableTopicInfoTab) {
        setCurrentTab(if (storyId.isNotEmpty()) TopicTab.LEARN else TopicTab.INFO)
      } else {
        setCurrentTab(TopicTab.LEARN)
      }
    }
    viewPager2.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
      override fun onPageSelected(position: Int) {
        logTopicEvents(
          TopicTab.getTabForPosition(
            position,
            enableTopicInfoTab,
            enableTopicPracticeTab
          )
        )
      }
    })
  }

  private fun makeTabsScrollableIfLabelsAreCutOff() {
    val tabViews = (0 until tabLayout.tabCount).mapNotNull { tabLayout.getTabAt(it)?.view }
    val labels = tabViews.flatMap { it.children.filterIsInstance<TextView>().toList() }
    if (labels.any { it.isCutOff() }) {
      tabLayout.tabMode = TabLayout.MODE_AUTO
      // The selected tab can be off-screen once the tabs are laid out at their full width.
      tabLayout.doOnPreDraw {
        tabLayout.setScrollPosition(
          tabLayout.selectedTabPosition,
          /* positionOffset= */ 0f,
          /* updateSelectedText= */ true
        )
      }
    }
  }

  private fun TextView.isCutOff(): Boolean {
    // The transformed text is what's displayed (e.g. all caps), and it can be wider than the text.
    val displayedText = transformationMethod?.getTransformation(text, this) ?: text
    return Layout.getDesiredWidth(displayedText, paint) > width
  }

  private fun logTopicEvents(tab: TopicTab) {
    val eventContext = when (tab) {
      TopicTab.INFO -> oppiaLogger.createOpenInfoTabContext(topicId)
      TopicTab.LEARN -> oppiaLogger.createOpenLessonsTabContext(topicId)
      TopicTab.PRACTICE -> oppiaLogger.createOpenPracticeTabContext(topicId)
      TopicTab.STUDY -> oppiaLogger.createOpenRevisionTabContext(topicId)
    }
    analyticsController.logImportantEvent(eventContext, profileId)
  }
}
