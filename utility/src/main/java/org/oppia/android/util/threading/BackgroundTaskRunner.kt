package org.oppia.android.util.threading

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs tasks on the [BackgroundDispatcher] whose failures are handled by the caller instead of
 * crashing the app.
 *
 * This should be used instead of calling `launch` directly for work that runs in the background
 * and whose result is not otherwise observed. An exception that escapes a coroutine started with
 * `launch` is treated as uncaught, which crashes the app.
 */
@Singleton
class BackgroundTaskRunner @Inject constructor(
  @BackgroundDispatcher backgroundDispatcher: CoroutineDispatcher
) {
  // A supervisor is used so that one failed task does not cancel the other tasks in this scope.
  private val backgroundScope = CoroutineScope(backgroundDispatcher + SupervisorJob())

  /**
   * Runs [block] in the background.
   *
   * If [block], or any coroutine that it starts, throws an exception, [onFailure] is called with
   * that exception. [onFailure] is not called if the returned [Job] is cancelled.
   *
   * @param taskName the name given to the task's coroutine, which helps identify it when debugging
   * @param onFailure called with the exception if [block] fails. Since this is called on the
   *     background dispatcher, it should not throw.
   * @param block the work to run
   * @return the [Job] for the task, which can be used to cancel it
   */
  fun runInBackground(
    taskName: String,
    onFailure: (Exception) -> Unit,
    block: suspend CoroutineScope.() -> Unit
  ): Job {
    return backgroundScope.launch(CoroutineName(taskName)) {
      try {
        // The block is run in its own scope so that failures in the coroutines that it starts are
        // thrown here rather than being treated as uncaught.
        coroutineScope { block() }
      } catch (e: Exception) {
        // A cancelled task did not fail, so its cancellation is not reported.
        ensureActive()
        onFailure(e)
      }
    }
  }
}
