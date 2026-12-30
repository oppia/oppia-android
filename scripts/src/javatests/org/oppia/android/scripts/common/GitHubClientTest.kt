package org.oppia.android.scripts.common

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.oppia.android.scripts.common.testing.FakeCommandExecutor
import org.oppia.android.testing.assertThrows
import java.lang.IllegalStateException

/** Tests for [GitHubClient]. */
// Function name: test names are conventionally named with underscores.
@Suppress("FunctionName")
class GitHubClientTest {
  private companion object {
    private const val TEST_AUTH_TOKEN = "abcdef1234567890"
  }

  @field:[Rule JvmField] val tempFolder = TemporaryFolder()

  private val scriptBgDispatcher by lazy { ScriptBackgroundCoroutineDispatcher() }
  private val fakeCommandExecutor by lazy { FakeCommandExecutor() }
  private lateinit var mockWebServer: MockWebServer

  @Before
  fun setUp() {
    mockWebServer = MockWebServer()
    GitHubClient.remoteApiUrl = mockWebServer.url("/").toString()
  }

  @After
  fun tearDown() {
    scriptBgDispatcher.close()
  }

  @Test
  fun testFetchAllOpenIssuesAsync_noGhTool_throwsException() {
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }
    }

    assertThat(exception).hasMessageThat().contains("Failed to interact with gh tool.")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_ghTool_missingAuthToken_throwsException() {
    setUpSupportForGhAuthWithMissingToken()
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }
    }

    assertThat(exception).hasMessageThat().contains("Failed to retrieve auth token from GH tool.")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withInvalidAuthToken_throwsException() {
    setUpSupportForGhAuth(authToken = "Invalid")
    // Simulate invalid auth token.
    setGitHubServiceNextResponseWithFailureCode(errorCode = 401, body = "Bad credentials")
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }
    }

    assertThat(exception).hasMessageThat().contains("Failed to fetch issues at page")
    assertThat(exception).hasMessageThat().contains("Bad credentials")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_requestHasCorrectPath() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.requestUrl?.encodedPath).isEqualTo("/repos/oppia/oppia-android/issues")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_requestIncludesAuthorizationBearer() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.getHeader("Authorization")).isEqualTo("Bearer $TEST_AUTH_TOKEN")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_requestIncludesDataFormat() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.getHeader("Accept")).isEqualTo("application/vnd.github+json")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_requestIncludesApiVersion() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.getHeader("X-GitHub-Api-Version")).isEqualTo("2022-11-28")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_requestsQueriesIssuesInAscendingOrder() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.requestUrl?.queryParameter("direction")).isEqualTo("asc")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_missingResourceResponse_throwsException() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithFailureCode(errorCode = 404)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }
    }

    assertThat(exception).hasMessageThat().contains("Failed to fetch issues at page")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_nullBody_throwsException() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNullResponse()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }
    }

    assertThat(exception).hasMessageThat().contains("No issues response from GitHub for page")
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_noIssues_returnEmptyList() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNoIssues()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val openIssues = runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    assertThat(openIssues).isEmpty()
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_someIssues_returnIssuesList() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithSinglePageOfIssues(11, 57)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val openIssues = runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    assertThat(openIssues).hasSize(2)
    assertThat(openIssues[0].number).isEqualTo(11)
    assertThat(openIssues[1].number).isEqualTo(57)
  }

  @Test
  fun testFetchAllOpenIssuesAsync_withAuthToken_multiplePagesOfIssues_returnsAllIssues() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPagesOfIssues(listOf(11, 57), listOf(42), listOf(77, 28))
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val openIssues = runBlocking { gitHubClient.fetchAllOpenIssuesAsync().await() }

    assertThat(openIssues).hasSize(5)
    assertThat(openIssues[0].number).isEqualTo(11)
    assertThat(openIssues[1].number).isEqualTo(57)
    assertThat(openIssues[2].number).isEqualTo(42)
    assertThat(openIssues[3].number).isEqualTo(77)
    assertThat(openIssues[4].number).isEqualTo(28)
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_requestHasCorrectPath() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(/* no pull requests */)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.method).isEqualTo("POST")
    assertThat(request.requestUrl?.encodedPath).isEqualTo("/graphql")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_requestIncludesAuthorizationBearer() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(/* no pull requests */)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.getHeader("Authorization")).isEqualTo("Bearer $TEST_AUTH_TOKEN")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_requestIncludesBranchName() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(/* no pull requests */)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }

    val requestBody = mockWebServer.takeRequest().body.readUtf8()
    assertThat(requestBody).contains("\"branch\":\"test-branch\"")
    assertThat(requestBody).contains("\"owner\":\"oppia\"")
    assertThat(requestBody).contains("\"name\":\"oppia-android\"")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withInvalidAuthToken_throwsException() {
    setUpSupportForGhAuth(authToken = "Invalid")
    // Simulate invalid auth token.
    setGitHubServiceNextResponseWithFailureCode(errorCode = 401, body = "Bad credentials")
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }
    }

    assertThat(exception).hasMessageThat().contains("Failed to query pull requests")
    assertThat(exception).hasMessageThat().contains("Bad credentials")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_graphQlError_throwsException() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithJsonResponse(
      "{\"data\":null,\"errors\":[{\"message\":\"Something went wrong.\"}]}"
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }
    }

    assertThat(exception).hasMessageThat().contains("Something went wrong.")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_nullBody_throwsException() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithNullResponse()
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await() }
    }

    assertThat(exception).hasMessageThat().contains("No response from GitHub")
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_noPullRequests_returnsEmptyList() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(/* no pull requests */)
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val pullRequests = runBlocking {
      gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await()
    }

    assertThat(pullRequests).isEmpty()
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_pullRequests_returnsThemWithIssues() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(
      createPullRequestJson(number = 12, ownerLogin = "first-user", closingIssues = listOf(3, 4)),
      createPullRequestJson(number = 15, ownerLogin = "second-user", closingIssues = listOf())
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val pullRequests = runBlocking {
      gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await()
    }

    assertThat(pullRequests).hasSize(2)
    assertThat(pullRequests[0].number).isEqualTo(12)
    assertThat(pullRequests[0].headRepositoryOwner?.login).isEqualTo("first-user")
    assertThat(pullRequests[0].closingIssuesReferences.nodes.map { it?.number })
      .containsExactly(3, 4)
    assertThat(pullRequests[1].number).isEqualTo(15)
    assertThat(pullRequests[1].headRepositoryOwner?.login).isEqualTo("second-user")
    assertThat(pullRequests[1].closingIssuesReferences.nodes).isEmpty()
  }

  @Test
  fun testFetchOpenPullRequestsForBranchAsync_withAuthToken_nullPullRequest_returnsOthers() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithPullRequests(
      "null", createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf())
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val pullRequests = runBlocking {
      gitHubClient.fetchOpenPullRequestsForBranchAsync("test-branch").await()
    }

    assertThat(pullRequests.map { it.number }).containsExactly(12)
  }

  @Test
  fun testFetchPullRequestAsync_withAuthToken_requestIncludesPullRequestNumber() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithSinglePullRequest(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf())
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    runBlocking { gitHubClient.fetchPullRequestAsync(12).await() }

    val request = mockWebServer.takeRequest()
    assertThat(request.requestUrl?.encodedPath).isEqualTo("/graphql")
    assertThat(request.body.readUtf8()).contains("\"number\":12")
  }

  @Test
  fun testFetchPullRequestAsync_withAuthToken_pullRequestNotFound_throwsException() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithJsonResponse(
      "{\"data\":{\"repository\":{\"pullRequest\":null}}," +
        "\"errors\":[{\"message\":\"Could not resolve to a PullRequest.\"}]}"
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val exception = assertThrows<IllegalStateException>() {
      runBlocking { gitHubClient.fetchPullRequestAsync(12).await() }
    }

    assertThat(exception).hasMessageThat().contains("Could not resolve to a PullRequest.")
  }

  @Test
  fun testFetchPullRequestAsync_withAuthToken_pullRequest_returnsItWithIssues() {
    setUpSupportForGhAuth(authToken = TEST_AUTH_TOKEN)
    setGitHubServiceNextResponseWithSinglePullRequest(
      createPullRequestJson(number = 12, ownerLogin = "test-user", closingIssues = listOf(3, 4))
    )
    val gitHubClient = GitHubClient(tempFolder.root, scriptBgDispatcher, fakeCommandExecutor)

    val pullRequest = runBlocking { gitHubClient.fetchPullRequestAsync(12).await() }

    assertThat(pullRequest.number).isEqualTo(12)
    assertThat(pullRequest.state).isEqualTo("OPEN")
    assertThat(pullRequest.repository.nameWithOwner).isEqualTo("oppia/oppia-android")
    assertThat(pullRequest.headRepositoryOwner?.login).isEqualTo("test-user")
    assertThat(pullRequest.closingIssuesReferences.nodes.map { it?.number }).containsExactly(3, 4)
    assertThat(pullRequest.closingIssuesReferences.nodes.map { it?.repository?.nameWithOwner })
      .containsExactly("oppia/oppia-android", "oppia/oppia-android")
  }

  private fun setUpSupportForGhAuthWithMissingToken() {
    fakeCommandExecutor.registerHandler("gh") { _, args, _, errorStream ->
      when (args) {
        listOf("help") -> 0
        listOf("auth", "token") -> 1.also { errorStream.println("No auth token configured.") }
        else -> 1
      }
    }
  }

  private fun setUpSupportForGhAuth(authToken: String) {
    fakeCommandExecutor.registerHandler("gh") { _, args, outputStream, _ ->
      when (args) {
        listOf("help") -> 0
        listOf("auth", "token") -> 0.also { outputStream.print(authToken) }
        else -> 1
      }
    }
  }

  private fun setGitHubServiceNextResponseWithNoIssues() {
    setGitHubServiceNextResponseWithSinglePageOfIssues(/* no issues */)
  }

  private fun setGitHubServiceNextResponseWithSinglePageOfIssues(vararg issueNumbers: Int) {
    setGitHubServiceNextResponseWithPagesOfIssues(issueNumbers.toList())
  }

  private fun setGitHubServiceNextResponseWithPagesOfIssues(vararg issuePages: List<Int>) {
    issuePages.forEach { issueNumbers ->
      val issueJsons = issueNumbers.joinToString(separator = ",") { "{\"number\":$it}" }
      setGitHubServiceNextResponseWithJsonResponse("[$issueJsons]")
    }
    setGitHubServiceNextResponseWithJsonResponse("[]") // No more issues.
  }

  private fun setGitHubServiceNextResponseWithPullRequests(vararg pullRequestJsons: String) {
    val nodes = pullRequestJsons.joinToString(separator = ",")
    setGitHubServiceNextResponseWithJsonResponse(
      "{\"data\":{\"repository\":{\"pullRequests\":{\"nodes\":[$nodes]}}}}"
    )
  }

  private fun setGitHubServiceNextResponseWithSinglePullRequest(pullRequestJson: String) {
    setGitHubServiceNextResponseWithJsonResponse(
      "{\"data\":{\"repository\":{\"pullRequest\":$pullRequestJson}}}"
    )
  }

  private fun createPullRequestJson(
    number: Int,
    ownerLogin: String,
    closingIssues: List<Int>
  ): String {
    val repository = "\"repository\":{\"nameWithOwner\":\"oppia/oppia-android\"}"
    val issueNodes = closingIssues.joinToString(separator = ",") { "{\"number\":$it,$repository}" }
    return "{\"number\":$number,\"state\":\"OPEN\",$repository," +
      "\"headRepositoryOwner\":{\"login\":\"$ownerLogin\"}," +
      "\"closingIssuesReferences\":{\"nodes\":[$issueNodes]}}"
  }

  private fun setGitHubServiceNextResponseWithNullResponse() {
    setGitHubServiceNextResponseWithJsonResponse(rawJson = "null")
  }

  private fun setGitHubServiceNextResponseWithJsonResponse(rawJson: String) {
    mockWebServer.enqueue(MockResponse().setBody(rawJson))
  }

  private fun setGitHubServiceNextResponseWithFailureCode(errorCode: Int, body: String = "") {
    mockWebServer.enqueue(MockResponse().setResponseCode(errorCode).setBody(body))
  }
}
