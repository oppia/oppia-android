package org.oppia.android.testing.espresso

import android.app.Application
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.testing.TextInputActionTestActivity
import org.oppia.android.testing.assertThrows
import org.oppia.android.testing.espresso.EditTextInputAction.appendText
import org.oppia.android.testing.espresso.EditTextInputAction.replaceText
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestCoroutineDispatchersInjector
import org.oppia.android.testing.threading.TestCoroutineDispatchersInjectorProvider
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = EditTextInputActionTest.TestApplication::class, manifest = Config.NONE)
class EditTextInputActionTest {

  @Test
  fun testAppendText_appends_value_in_robolectric() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("123")

        appendText("45").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("12345")
      }
    }
  }

  @Test
  fun testAppendText_withEmptyInitialText_setsTextCorrectly() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("")

        appendText("hello").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("hello")
      }
    }
  }

  @Test
  fun testAppendText_withEmptyAppendedText_keepsOriginalText() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("123")

        appendText("").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("123")
      }
    }
  }

  @Test
  fun testAppendText_withSpecialCharacters_appendsCorrectly() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("abc")

        appendText("@#$").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("abc@#$")
      }
    }
  }

  @Test
  fun testAppendText_withUnicodeText_appendsCorrectly() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("Hello ")

        appendText("\uD83C\uDF0D").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("Hello \uD83C\uDF0D")
      }
    }
  }

  @Test
  @Config(application = Application::class)
  fun testAppendText_withoutInjectorProvider_throwsException() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        val exception = assertThrows<IllegalStateException> {
          appendText("45").perform(null, editText)
        }
        assertThat(exception).hasMessageThat().contains(
          "The test application context must implement TestCoroutineDispatchersInjectorProvider"
        )
      }
    }
  }

  @Test
  @Config(application = Application::class)
  fun testReplaceText_withoutInjectorProvider_throwsException() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        val exception = assertThrows<IllegalStateException> {
          replaceText("45").perform(null, editText)
        }
        assertThat(exception).hasMessageThat().contains(
          "The test application context must implement TestCoroutineDispatchersInjectorProvider"
        )
      }
    }
  }

  @Test
  fun testReplaceText_replaces_value_in_robolectric() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("123")

        replaceText("9").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("9")
      }
    }
  }

  @Test
  fun testReplaceText_withEmptyString_clearsText() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("old text")

        replaceText("").perform(null, editText)

        assertThat(editText.text.toString()).isEmpty()
      }
    }
  }

  @Test
  fun testReplaceText_withUnicodeText_replacesCorrectly() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val editText = EditText(activity)
        editText.setText("old text")

        replaceText("\u0645\u0631\u062D\u0628\u0627").perform(null, editText)

        assertThat(editText.text.toString()).isEqualTo("\u0645\u0631\u062D\u0628\u0627")
      }
    }
  }

  @Test
  fun testAppendText_runsCurrentDispatchers() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val testApp = ApplicationProvider.getApplicationContext<TestApplication>()
        val initialCallCount = testApp.fakeDispatchers.runCurrentCallCount
        val editText = EditText(activity)

        appendText("123").perform(null, editText)

        assertThat(testApp.fakeDispatchers.runCurrentCallCount).isEqualTo(initialCallCount + 1)
      }
    }
  }

  @Test
  fun testReplaceText_runsCurrentDispatchers() {
    runWithLaunchedActivity {
      onActivity { activity ->
        val testApp = ApplicationProvider.getApplicationContext<TestApplication>()
        val initialCallCount = testApp.fakeDispatchers.runCurrentCallCount
        val editText = EditText(activity)

        replaceText("123").perform(null, editText)

        assertThat(testApp.fakeDispatchers.runCurrentCallCount).isEqualTo(initialCallCount + 1)
      }
    }
  }

  private fun runWithLaunchedActivity(
    testBlock: ActivityScenario<TextInputActionTestActivity>.() -> Unit
  ) {
    ActivityScenario.launch<TextInputActionTestActivity>(
      TextInputActionTestActivity.createIntent(ApplicationProvider.getApplicationContext())
    ).use(testBlock)
  }

  class TestApplication : Application(), TestCoroutineDispatchersInjectorProvider {
    val fakeDispatchers = FakeTestCoroutineDispatchers()

    private val testCoroutineDispatchersInjector = object : TestCoroutineDispatchersInjector {
      override fun getTestCoroutineDispatchers(): TestCoroutineDispatchers = fakeDispatchers
    }

    override fun getTestCoroutineDispatchersInjector(): TestCoroutineDispatchersInjector {
      return testCoroutineDispatchersInjector
    }
  }

  class FakeTestCoroutineDispatchers : TestCoroutineDispatchers {
    var runCurrentCallCount = 0
      private set

    override fun registerIdlingResource() {}
    override fun unregisterIdlingResource() {}
    override fun runCurrent() {
      runCurrentCallCount++
    }
    override fun advanceTimeBy(delayTimeMillis: Long) {}
    override fun advanceUntilIdle() {}
  }
}
