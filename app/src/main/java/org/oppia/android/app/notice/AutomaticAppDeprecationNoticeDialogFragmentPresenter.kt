package org.oppia.android.app.notice

import android.app.Dialog
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.oppia.android.app.ui.R
import javax.inject.Inject

/**
 * Presenter for the dialog that shows when the pre-release app is being automatically deprecated.
 */
class AutomaticAppDeprecationNoticeDialogFragmentPresenter @Inject constructor(
  private val activity: AppCompatActivity
) {
  private val deprecationNoticeActionListener by lazy {
    activity as DeprecationNoticeActionListener
  }

  /** Handles dialog creation for the automatic app deprecation notice. */
  fun handleOnCreateDialog(): Dialog {
    val dialog = AlertDialog.Builder(activity, R.style.DeprecationAlertDialogTheme)
      .setTitle(R.string.unsupported_app_version_dialog_title)
      .setMessage(R.string.unsupported_app_version_dialog_message)
      .setPositiveButton(R.string.forced_app_update_dialog_update_button_text) { _, _ ->
        deprecationNoticeActionListener.onActionButtonClicked(
          DeprecationNoticeActionResponse.Update
        )
      }
      .setNegativeButton(R.string.unsupported_app_version_dialog_close_button_text) { _, _ ->
        deprecationNoticeActionListener.onActionButtonClicked(
          DeprecationNoticeActionResponse.Close
        )
      }
      .setCancelable(false)
      .create()
    dialog.setCanceledOnTouchOutside(false)
    return dialog
  }
}
