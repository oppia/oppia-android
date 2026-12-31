package org.oppia.android.app.profile

import android.graphics.Rect
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.oppia.android.app.ui.R

/** Composable that represents the admin's reset app data confirmation dialog. */
@Composable
fun DataResetConfirmationDialog(
  resetConfirmationWord: String,
  resetConfirmationHint: String,
  onDismissRequest: () -> Unit,
  deleteAppData: () -> Unit
) {
  val appName = stringResource(R.string.app_name)
  var confirmationInputWord by remember { mutableStateOf("") }

  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(
      dismissOnClickOutside = false,
      dismissOnBackPress = false
    )
  ) {
    val keyboardOverlap = rememberKeyboardOverlap()
    val scrollState = rememberScrollState()
    // The scroll range can change after the keyboard opens. Keep the input box visible as it settles.
    LaunchedEffect(keyboardOverlap, scrollState.maxValue) {
      scrollState.scrollTo(if (keyboardOverlap == null) 0 else scrollState.maxValue)
    }

    Surface(
      modifier = Modifier
        .fillMaxHeight()
        .padding(bottom = keyboardOverlap ?: 0.dp)
        .wrapContentHeight(),
      shape = MaterialTheme.shapes.medium,
      color = colorResource(R.color.component_color_profile_login_dialog_background_color)
    ) {
      Column {
        // Reserve space for Yes and No so only the content above them scrolls in landscape.
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
        ) {
          Spacer(modifier = Modifier.height(24.dp))
          Text(
            text = stringResource(R.string.admin_confirm_app_wipe_title, appName),
            style = MaterialTheme.typography.subtitle1,
            color = colorResource(R.color.component_color_profile_login_dialog_title_text_color)
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.admin_confirm_app_wipe_message, appName),
            style = MaterialTheme.typography.body2,
            color = colorResource(R.color.component_color_profile_login_dialog_message_text_color)
          )
          Spacer(modifier = Modifier.height(16.dp))
          OutlinedTextField(
            value = confirmationInputWord,
            onValueChange = { confirmationInputWord = it },
            colors = TextFieldDefaults.outlinedTextFieldColors(
              textColor = colorResource(
                R.color.component_color_profile_login_dialog_input_text_color
              ),
              focusedBorderColor = colorResource(
                R.color.component_color_profile_login_dialog_input_box_border_color
              ),
              unfocusedBorderColor = colorResource(
                R.color.component_color_profile_login_dialog_input_box_border_color
              ),
              focusedLabelColor = colorResource(
                R.color.component_color_profile_login_dialog_input_label_color
              ),
              unfocusedLabelColor = colorResource(
                R.color.component_color_profile_login_dialog_input_label_color
              ),
              cursorColor = colorResource(
                R.color.component_color_shared_pin_cursor_color
              ),
            ),
            label = {
              Text(resetConfirmationHint)
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          if (keyboardOverlap == null) {
            Spacer(modifier = Modifier.height(28.dp))
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismissRequest) {
            Text(
              text = stringResource(R.string.admin_confirm_app_wipe_negative_button_text),
              color = colorResource(R.color.component_color_profile_login_dialog_button_text_color)
            )
          }
          TextButton(
            onClick = deleteAppData,
            enabled = confirmationInputWord == resetConfirmationWord,
            colors = ButtonDefaults.textButtonColors(
              contentColor = colorResource(
                R.color.component_color_profile_login_dialog_button_text_color
              ),
              disabledContentColor = colorResource(
                R.color.component_color_shared_secondary_2_text_color
              )
            )
          ) {
            Text(text = stringResource(R.string.admin_confirm_app_wipe_positive_button_text))
          }
        }
      }
    }
  }
}

/** Returns null when the keyboard is hidden, or zero if Android already resized the dialog. */
@Composable
private fun rememberKeyboardOverlap(): Dp? {
  val view = LocalView.current
  var overlap by remember(view) { mutableStateOf<Int?>(null) }
  DisposableEffect(view) {
    val visibleFrame = Rect()
    val location = IntArray(2)
    val listener = ViewTreeObserver.OnGlobalLayoutListener {
      // Compare both bottom edges in screen coordinates to avoid counting space Android
      // has already reclaimed by resizing the dialog.
      view.getWindowVisibleDisplayFrame(visibleFrame)
      view.getLocationOnScreen(location)
      val coveredHeight = (location[1] + view.height - visibleFrame.bottom).coerceIn(0, view.height)
      val insets = ViewCompat.getRootWindowInsets(view)
      val imeVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
      overlap = coveredHeight.takeIf { it > 0 || imeVisible }
    }
    val observer = view.viewTreeObserver
    observer.addOnGlobalLayoutListener(listener)
    onDispose {
      if (observer.isAlive) observer.removeOnGlobalLayoutListener(listener)
    }
  }
  return with(LocalDensity.current) { overlap?.toDp() }
}
