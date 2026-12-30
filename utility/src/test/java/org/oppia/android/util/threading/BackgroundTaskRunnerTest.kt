package org.oppia.android.util.threading

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.Binds
import dagger.BindsInstance
import dagger.Component
import dagger.Module
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.oppia.android.testing.robolectric.RobolectricModule
import org.oppia.android.testing.threading.TestCoroutineDispatchers
import org.oppia.android.testing.threading.TestDispatcherModule
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

private const val TEST_TASK_NAME = "TestTask"

/** Tests for [BackgroundTaskRunner]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(manifest = Config.NONE)
class BackgroundTaskRunnerTest {
  @Inject lateinit var backgroundTaskRunner: BackgroundTaskRunner
  @Inject lateinit var testCoroutineDispatchers: TestCoroutineDispatchers

  private val failures = CopyOnWriteArrayList<Exception>()
  private val uncaughtExceptions = CopyOnWriteArrayList<Throwable>()
  private var previousUncaughtExceptionHandler: Thread.UncaughtExceptionHandler? = null

  @Before
  fun setUp() {
    setUpTestApplicationComponent()
    // Exceptions that escape a coroutine are reported to the default uncaught exception handler
    // rather than failing the test, so they are collected here to verify that none are raised.
    previousUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { _, exception -> uncaughtExceptions += exception }
  }

  @After
  fun tearDown() {
    Thread.setDefaultUncaughtExceptionHandler(previousUncaughtExceptionHandler)
  }

  @Test
  fun testRunInBackground_beforeRunningBackgroundTasks_doesNotRunBlock() {
    var blockRan = false

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      blockRan = true
    }

    assertThat(blockRan).isFalse()
  }

  @Test
  fun testRunInBackground_blockSucceeds_runsBlock() {
    var blockRan = false

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      blockRan = true
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(blockRan).isTrue()
  }

  @Test
  fun testRunInBackground_blockSucceeds_doesNotCallOnFailure() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {}
    testCoroutineDispatchers.runCurrent()

    assertThat(failures).isEmpty()
  }

  @Test
  fun testRunInBackground_runsBlockWithTaskNameAsCoroutineName() {
    var coroutineName: String? = null

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      coroutineName = coroutineContext[CoroutineName]?.name
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(coroutineName).isEqualTo(TEST_TASK_NAME)
  }

  @Test
  fun testRunInBackground_blockThrows_callsOnFailureWithException() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw IllegalStateException("Task failed")
    }
    testCoroutineDispatchers.runCurrent()

    // The exception is not compared directly since coroutines may pass a copy of it to onFailure.
    assertThat(failures).hasSize(1)
    assertThat(failures.single()).isInstanceOf(IllegalStateException::class.java)
    assertThat(failures.single()).hasMessageThat().isEqualTo("Task failed")
  }

  @Test
  fun testRunInBackground_blockThrows_doesNotRaiseUncaughtException() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw IllegalStateException("Task failed")
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(uncaughtExceptions).isEmpty()
  }

  @Test
  fun testRunInBackground_childCoroutineThrows_callsOnFailureWithException() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      async<Unit> { throw IllegalStateException("Child failed") }.await()
    }
    testCoroutineDispatchers.runCurrent()

    // The exception is not compared directly since coroutines may pass a copy of it to onFailure.
    assertThat(failures).hasSize(1)
    assertThat(failures.single()).isInstanceOf(IllegalStateException::class.java)
    assertThat(failures.single()).hasMessageThat().isEqualTo("Child failed")
  }

  @Test
  fun testRunInBackground_childCoroutineThrows_doesNotRaiseUncaughtException() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      async<Unit> { throw IllegalStateException("Child failed") }.await()
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(uncaughtExceptions).isEmpty()
  }

  @Test
  fun testRunInBackground_afterTaskFails_runsLaterTask() {
    var laterBlockRan = false
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw IllegalStateException("Task failed")
    }
    testCoroutineDispatchers.runCurrent()

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      laterBlockRan = true
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(laterBlockRan).isTrue()
  }

  @Test
  fun testRunInBackground_blockThrowsError_doesNotCallOnFailure() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw AssertionError("Unrecoverable failure")
    }
    testCoroutineDispatchers.runCurrent()

    // Errors are not handled by the runner, since the app is not expected to recover from them.
    assertThat(failures).isEmpty()
  }

  @Test
  fun testRunInBackground_blockThrowsError_raisesUncaughtException() {
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw AssertionError("Unrecoverable failure")
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(uncaughtExceptions).hasSize(1)
    assertThat(uncaughtExceptions.single()).isInstanceOf(AssertionError::class.java)
  }

  @Test
  fun testRunInBackground_afterTaskThrowsError_runsLaterTask() {
    var laterBlockRan = false
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw AssertionError("Unrecoverable failure")
    }
    testCoroutineDispatchers.runCurrent()

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      laterBlockRan = true
    }
    testCoroutineDispatchers.runCurrent()

    assertThat(laterBlockRan).isTrue()
  }

  @Test
  fun testRunInBackground_taskFailsWhileAnotherIsRunning_otherTaskFinishes() {
    var delayedBlockFinished = false
    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      delay(1000L)
      delayedBlockFinished = true
    }
    testCoroutineDispatchers.runCurrent()

    backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      throw IllegalStateException("Task failed")
    }
    testCoroutineDispatchers.advanceTimeBy(1000L)

    assertThat(delayedBlockFinished).isTrue()
  }

  @Test
  fun testRunInBackground_cancelled_doesNotCallOnFailure() {
    val job = backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      delay(1000L)
    }
    testCoroutineDispatchers.runCurrent()

    job.cancel()
    testCoroutineDispatchers.advanceTimeBy(1000L)

    assertThat(failures).isEmpty()
  }

  @Test
  fun testRunInBackground_cancelled_doesNotFinishBlock() {
    var blockFinished = false
    val job = backgroundTaskRunner.runInBackground(TEST_TASK_NAME, onFailure = failures::add) {
      delay(1000L)
      blockFinished = true
    }
    testCoroutineDispatchers.runCurrent()

    job.cancel()
    testCoroutineDispatchers.advanceTimeBy(1000L)

    assertThat(blockFinished).isFalse()
  }

  private fun setUpTestApplicationComponent() {
    DaggerBackgroundTaskRunnerTest_TestApplicationComponent.builder()
      .setApplication(ApplicationProvider.getApplicationContext())
      .build()
      .inject(this)
  }

  @Module
  interface TestModule {
    @Binds
    fun provideContext(application: Application): Context
  }

  // TODO(#89): Move this to a common test application component.
  @Singleton
  @Component(
    modules = [
      RobolectricModule::class,
      TestDispatcherModule::class,
      TestModule::class
    ]
  )
  interface TestApplicationComponent {
    @Component.Builder
    interface Builder {
      @BindsInstance
      fun setApplication(application: Application): Builder

      fun build(): TestApplicationComponent
    }

    fun inject(backgroundTaskRunnerTest: BackgroundTaskRunnerTest)
  }
}
