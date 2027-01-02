package org.oppia.android.scripts.todo

import com.google.common.truth.Truth.assertThat
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.oppia.android.scripts.common.GitHubClient
import org.oppia.android.scripts.common.ScriptBackgroundCoroutineDispatcher
import org.oppia.android.scripts.common.testing.FakeCommandExecutor
import org.oppia.android.testing.assertThrows
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.util.concurrent.TimeUnit

/** Tests for [TodoClosingIssuesCheck]. */
// Function name: test names are conventionally named with underscores.
@Suppress("FunctionName")
class TodoClosingIssuesCheckTest {
  private companion object {
    private const val TEST_AUTH_TOKEN = "abcdef1234567890"
    private const val CHECK_PASSED_OUTPUT_INDICATOR = "TODO CLOSING ISSUES CHECK PASSED"
    private const val CHECK_FAILED_OUTPUT_INDICATOR = "TODO CLOSING ISSUES CHECK FAILED"
    private const val CHECK_SKIPPED_OUTPUT_INDICATOR = "TODO CLOSING ISSUES CHECK SKIPPED"
  }

  private val wikiReferenceNote =
    "Refer to https://github.com/oppia/oppia-android/wiki/Static-Analysis-Checks" +
      "#todo-closing-issues-check for more details on how to fix this."
  private val outContent = ByteArrayOutputStream()
  private val originalOut = System.out

  @field:[Rule JvmField] val tempFolder = TemporaryFolder()

  private val scriptBgDispatcher by lazy { ScriptBackgroundCoroutineDispatcher() }
  private val fakeCommandExecutor by lazy { FakeCommandExecutor() }
  private lateinit var mockWebServer: MockWebServer

  @Before
  fun setUp() {
    tempFolder.newFolder("testfiles")
    mockWebServer = MockWebServer()
    GitHubClient.remoteApiUrl = mockWebServer.url("/").toString()
    setUpSupportForGhAuth()
    System.setOut(PrintStream(outContent))
  }

  @After
  fun tearDown() {
    System.setOut(originalOut)
    scriptBgDispatcher.close()
  }

  @Test
  fun testCheck_pullRequestRef_requestsPullRequestByNumber() {
    setUpPullRequestResponse(createPullRequestJson(number = 12, closingIssues = listOf()))

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(takeRequestBody()).contains("\"number\":12")
  }

  @Test
  fun testCheck_pullRequestRef_closesNoIssues_checkPasses() {
    setUpPullRequestResponse(createPullRequestJson(number = 12, closingIssues = listOf()))
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(outContent.toString())
      .contains("Pull request #12 isn't set to close any issues in oppia/oppia-android.")
    assertThat(outContent.toString()).contains(CHECK_PASSED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_pullRequestRef_closesIssueWithNoTodos_checkPasses() {
    setUpPullRequestResponse(createPullRequestJson(number = 12, closingIssues = listOf(3, 5)))
    createFile("TempFile.kt", "// TODO(#4): Fix this.")

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(outContent.toString())
      .contains("Pull request #12 will close #3, #5, with no TODOs left.")
    assertThat(outContent.toString()).contains(CHECK_PASSED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_pullRequestRef_closesIssueWithTodos_checkFails() {
    setUpPullRequestResponse(createPullRequestJson(number = 12, closingIssues = listOf(3, 5)))
    createFile("TempFile.kt", "// TODO(#4): Fix this.", "// TODO(#3): Fix this too.")
    createFile("OtherFile.kt", "// TODO(#5): And this.")

    val exception = assertThrows<Exception>() {
      runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")
    }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    val failureMessage =
      """
      Pull request #12 will close issues that still have TODOs in the code:
      - OtherFile.kt:1 (#5)
      - TempFile.kt:2 (#3)

      Resolve these TODOs, or use 'Fixes part of #<issue>' for issues that shouldn't be closed yet.
      $wikiReferenceNote
      """.trimIndent()
    assertThat(outContent.toString().trim()).isEqualTo(failureMessage)
  }

  @Test
  fun testCheck_pullRequestRef_closesOnlyIssueInOtherRepository_checkPasses() {
    setUpPullRequestResponse(
      createPullRequestJson(
        number = 12,
        closingIssueJsons = listOf(createIssueJson(number = 3, repository = "oppia/oppia"))
      )
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(outContent.toString())
      .contains("Pull request #12 isn't set to close any issues in oppia/oppia-android.")
    assertThat(outContent.toString()).contains(CHECK_PASSED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_pullRequestRef_nullClosingIssue_checksOtherIssues() {
    setUpPullRequestResponse(
      createPullRequestJson(
        number = 12, closingIssueJsons = listOf("null", createIssueJson(number = 3))
      )
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    val exception = assertThrows<Exception>() {
      runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")
    }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
  }

  @Test
  fun testCheck_pullRequestRef_closedPullRequestWithTodos_checkSkipped() {
    setUpPullRequestResponse(
      createPullRequestJson(number = 12, state = "CLOSED", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(outContent.toString()).contains("Pull request #12 isn't open")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_pullRequestRef_mergedPullRequestWithTodos_checkSkipped() {
    setUpPullRequestResponse(
      createPullRequestJson(number = 12, state = "MERGED", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    runScript(gitRef = "refs/pull/12/merge", repoOwner = "oppia")

    assertThat(outContent.toString()).contains("Pull request #12 isn't open")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_mergeQueueRef_requestsPullRequestFromBranchName() {
    setUpPullRequestResponse(createPullRequestJson(number = 6102, closingIssues = listOf()))

    runScript(
      gitRef = "refs/heads/gh-readonly-queue/develop/pr-6102-0123456789abcdef",
      repoOwner = "oppia"
    )

    assertThat(takeRequestBody()).contains("\"number\":6102")
  }

  @Test
  fun testCheck_mergeQueueRef_closesIssueWithTodos_checkFails() {
    setUpPullRequestResponse(createPullRequestJson(number = 6102, closingIssues = listOf(3)))
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    val exception = assertThrows<Exception>() {
      runScript(
        gitRef = "refs/heads/gh-readonly-queue/develop/pr-6102-0123456789abcdef",
        repoOwner = "oppia"
      )
    }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
  }

  @Test
  fun testCheck_branchRef_requestsPullRequestsForBranch() {
    setUpBranchPullRequestsResponse(/* no pull requests */)

    runScript(gitRef = "refs/heads/develop", repoOwner = "oppia")

    assertThat(takeRequestBody()).contains("\"branch\":\"develop\"")
  }

  @Test
  fun testCheck_branchRef_onlyPullRequestsFromOtherForks_checkSkipped() {
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 12, ownerLogin = "someone-else", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    runScript(gitRef = "refs/heads/develop", repoOwner = "oppia")

    assertThat(outContent.toString())
      .contains("No open pull request was found for branch oppia:develop.")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_branchRef_pullRequestFromSameForkWithTodos_checkFails() {
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 11, ownerLogin = "someone-else", closingIssues = listOf(4)),
      createPullRequestJson(number = 12, ownerLogin = "Test-User", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.", "// TODO(#4): Fix this too.")

    val exception = assertThrows<Exception>() {
      runScript(gitRef = "refs/heads/feature-branch", repoOwner = "test-user")
    }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
    assertThat(outContent.toString()).doesNotContain("#4")
  }

  @Test
  fun testCheck_tagRef_checkSkipped() {
    runScript(gitRef = "refs/tags/v1.0", repoOwner = "oppia")

    assertThat(outContent.toString())
      .contains("Git ref refs/tags/v1.0 isn't a branch or a pull request")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_localBranch_detachedHead_checkSkipped() {
    setUpLocalGitRepository(localBranch = "HEAD")

    runScript()

    assertThat(outContent.toString()).contains("No local branch is checked out")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_localBranch_notTrackingRemoteBranch_noOrigin_checkSkipped() {
    setUpLocalGitRepository(localBranch = "feature-branch")

    runScript()

    assertThat(outContent.toString()).contains("Remote origin isn't a GitHub repository")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_localBranch_notTrackingRemoteBranch_originPullRequestWithTodos_checkFails() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      originUrl = "https://github.com/test-user/oppia-android.git"
    )
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    val exception = assertThrows<Exception>() { runScript() }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
    assertThat(takeRequestBody()).contains("\"branch\":\"feature-branch\"")
  }

  @Test
  fun testCheck_localBranch_tracksUpstreamDevelop_originPullRequestWithTodos_checkFails() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      remoteName = "upstream",
      remoteBranchRef = "refs/heads/develop",
      remoteUrl = "https://github.com/oppia/oppia-android.git",
      originUrl = "https://github.com/test-user/oppia-android.git"
    )
    setUpBranchPullRequestsResponse(/* no pull requests */)
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    val exception = assertThrows<Exception>() { runScript() }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
    assertThat(takeRequestBody()).contains("\"branch\":\"develop\"")
    assertThat(takeRequestBody()).contains("\"branch\":\"feature-branch\"")
  }

  @Test
  fun testCheck_localBranch_remoteNotOnGitHub_checkSkipped() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      remoteName = "origin",
      remoteBranchRef = "refs/heads/feature-branch",
      remoteUrl = "https://example.com/test-user/oppia-android.git"
    )

    runScript()

    assertThat(outContent.toString()).contains("Remote origin isn't a GitHub repository")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_localBranch_noOpenPullRequest_checkSkipped() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      remoteName = "origin",
      remoteBranchRef = "refs/heads/feature-branch",
      remoteUrl = "https://github.com/test-user/oppia-android.git"
    )
    setUpBranchPullRequestsResponse(/* no pull requests */)

    runScript()

    assertThat(outContent.toString())
      .contains("No open pull request was found for branch test-user:feature-branch.")
    assertThat(outContent.toString()).contains(CHECK_SKIPPED_OUTPUT_INDICATOR)
  }

  @Test
  fun testCheck_localBranch_usesRemoteBranchName() {
    setUpLocalGitRepository(
      localBranch = "local-name",
      remoteName = "origin",
      remoteBranchRef = "refs/heads/remote-name",
      remoteUrl = "https://github.com/test-user/oppia-android.git"
    )
    setUpBranchPullRequestsResponse(createPullRequestJson(number = 12, closingIssues = listOf()))

    runScript()

    assertThat(takeRequestBody()).contains("\"branch\":\"remote-name\"")
    assertThat(mockWebServer.requestCount).isEqualTo(1)
  }

  @Test
  fun testCheck_localBranch_sshRemote_pullRequestWithTodos_checkFails() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      remoteName = "origin",
      remoteBranchRef = "refs/heads/feature-branch",
      remoteUrl = "git@github.com:test-user/oppia-android.git"
    )
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#3): Fix this.")

    val exception = assertThrows<Exception>() { runScript() }

    assertThat(exception).hasMessageThat().contains(CHECK_FAILED_OUTPUT_INDICATOR)
    assertThat(outContent.toString()).contains("- TempFile.kt:1 (#3)")
  }

  @Test
  fun testCheck_localBranch_pullRequestWithoutTodos_checkPasses() {
    setUpLocalGitRepository(
      localBranch = "feature-branch",
      remoteName = "origin",
      remoteBranchRef = "refs/heads/feature-branch",
      remoteUrl = "https://github.com/test-user/oppia-android"
    )
    setUpBranchPullRequestsResponse(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf(3))
    )
    createFile("TempFile.kt", "// TODO(#4): Fix this.")

    runScript()

    assertThat(outContent.toString()).contains(CHECK_PASSED_OUTPUT_INDICATOR)
  }

  private fun takeRequestBody(): String {
    val request = mockWebServer.takeRequest(/* timeout= */ 5, TimeUnit.SECONDS)
    return checkNotNull(request) { "No request was made. Output:\n$outContent" }.body.readUtf8()
  }

  private fun createFile(fileName: String, vararg lines: String) {
    tempFolder.newFile("testfiles/$fileName").writeText(lines.joinToString(separator = "\n"))
  }

  private fun setUpSupportForGhAuth() {
    fakeCommandExecutor.registerHandler("gh") { _, args, outputStream, _ ->
      when (args) {
        listOf("help") -> 0
        listOf("auth", "token") -> 0.also { outputStream.print(TEST_AUTH_TOKEN) }
        else -> 1
      }
    }
  }

  private fun setUpLocalGitRepository(
    localBranch: String,
    remoteName: String? = null,
    remoteBranchRef: String? = null,
    remoteUrl: String? = null,
    originUrl: String? = null
  ) {
    val gitOutputs = mapOf(
      listOf("remote", "get-url", "origin") to originUrl,
      listOf("rev-parse", "--abbrev-ref", "HEAD") to localBranch,
      listOf("config", "branch.$localBranch.remote") to remoteName,
      listOf("config", "branch.$localBranch.merge") to remoteBranchRef,
      listOf("remote", "get-url", remoteName) to remoteUrl
    )
    fakeCommandExecutor.registerHandler("git") { _, args, outputStream, _ ->
      gitOutputs[args]?.let { output -> 0.also { outputStream.print(output) } } ?: 1
    }
  }

  private fun setUpPullRequestResponse(pullRequestJson: String) {
    mockWebServer.enqueue(
      MockResponse().setBody("{\"data\":{\"repository\":{\"pullRequest\":$pullRequestJson}}}")
    )
  }

  private fun setUpBranchPullRequestsResponse(vararg pullRequestJsons: String) {
    val nodes = pullRequestJsons.joinToString(separator = ",")
    mockWebServer.enqueue(
      MockResponse().setBody("{\"data\":{\"repository\":{\"pullRequests\":{\"nodes\":[$nodes]}}}}")
    )
  }

  private fun createPullRequestJson(
    number: Int,
    ownerLogin: String = "test-user",
    state: String = "OPEN",
    closingIssues: List<Int> = listOf(),
    closingIssueJsons: List<String> = closingIssues.map { createIssueJson(it) }
  ): String {
    return "{\"number\":$number,\"state\":\"$state\"," +
      "\"repository\":{\"nameWithOwner\":\"oppia/oppia-android\"}," +
      "\"headRepositoryOwner\":{\"login\":\"$ownerLogin\"}," +
      "\"closingIssuesReferences\":{\"nodes\":[${closingIssueJsons.joinToString(",")}]}}"
  }

  private fun createIssueJson(number: Int, repository: String = "oppia/oppia-android"): String =
    "{\"number\":$number,\"repository\":{\"nameWithOwner\":\"$repository\"}}"

  private fun runScript(gitRef: String? = null, repoOwner: String? = null) {
    val repoRoot = File(tempFolder.root, "testfiles")
    TodoClosingIssuesCheck(repoRoot, scriptBgDispatcher, fakeCommandExecutor)
      .runTodoClosingIssuesCheck(gitRef, repoOwner)
  }
}
