package org.oppia.android.app.home.recentlyplayed

import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import org.oppia.android.app.activity.ActivityScope
import org.oppia.android.app.databinding.databinding.RecentlyPlayedActivityBinding
import org.oppia.android.app.model.RecentlyPlayedActivityParams
import org.oppia.android.app.model.RecentlyPlayedActivityTitle
import org.oppia.android.app.translation.AppLanguageResourceHandler
import org.oppia.android.app.ui.R
import org.oppia.android.app.utility.edgetoedge.EdgeToEdgeHelper
import org.oppia.android.util.platformparameter.EnableEdgeToEdge
import org.oppia.android.util.platformparameter.PlatformParameterValue
import javax.inject.Inject

/** The presenter for [RecentlyPlayedActivity]. */
@ActivityScope
class RecentlyPlayedActivityPresenter @Inject constructor(
  private val activity: AppCompatActivity,
  private val resourceHandler: AppLanguageResourceHandler,
  @EnableEdgeToEdge
  private val enableEdgeToEdge: PlatformParameterValue<Boolean>
) {
  fun handleOnCreate(recentlyPlayedActivityParams: RecentlyPlayedActivityParams) {
    activity.supportActionBar?.setDisplayHomeAsUpEnabled(true)
    activity.supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_arrow_back_white_24dp)
    activity.title = getTitle(recentlyPlayedActivityParams)
    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.enableEdgeToEdgeDispatch(activity)
    }
    val binding = DataBindingUtil.setContentView<RecentlyPlayedActivityBinding>(
      activity,
      R.layout.recently_played_activity
    )

    binding.recentlyPlayedToolbar.setNavigationOnClickListener {
      (activity as RecentlyPlayedActivity).finish()
    }
    binding.recentlyPlayedToolbarTitle.text = getTitle(recentlyPlayedActivityParams)
    // The title only scrolls (when it's too long to fit) while it's selected.
    binding.recentlyPlayedToolbarTitle.isSelected = true

    if (enableEdgeToEdge.value) {
      EdgeToEdgeHelper.applyToAppBarLayout(
        activity,
        binding.recentlyPlayedToolbar,
        R.color.component_color_shared_activity_status_bar_color
      )
    }

    if (getRecentlyPlayedFragment() == null) {
      activity.supportFragmentManager.beginTransaction().add(
        R.id.recently_played_fragment_placeholder,
        RecentlyPlayedFragment.newInstance(recentlyPlayedActivityParams.profileId.internalId),
        RecentlyPlayedFragment.TAG_RECENTLY_PLAYED_FRAGMENT
      ).commitNow()
    }
  }

  private fun getRecentlyPlayedFragment(): RecentlyPlayedFragment? {
    return activity.supportFragmentManager.findFragmentById(
      R.id.recently_played_fragment_placeholder
    ) as RecentlyPlayedFragment?
  }

  private fun getTitle(recentlyPlayedActivityParams: RecentlyPlayedActivityParams): String {
    return when (recentlyPlayedActivityParams.activityTitle) {
      RecentlyPlayedActivityTitle.STORIES_FOR_YOU -> {
        resourceHandler.getStringInLocale(R.string.stories_for_you)
      }
      RecentlyPlayedActivityTitle.LAST_PLAYED_STORIES -> {
        resourceHandler.getStringInLocale(R.string.last_played_stories)
      }
      RecentlyPlayedActivityTitle.RECOMMENDED_STORIES -> {
        resourceHandler.getStringInLocale(R.string.recommended_stories)
      }
      else -> {
        resourceHandler.getStringInLocale(R.string.recently_played_activity)
      }
    }
  }
}
