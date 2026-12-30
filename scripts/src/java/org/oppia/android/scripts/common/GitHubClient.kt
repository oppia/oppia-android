package org.oppia.android.scripts.common

import com.squareup.moshi.Moshi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.oppia.android.scripts.common.model.GitHubGraphQlRequest
import org.oppia.android.scripts.common.model.GitHubIssue
import org.oppia.android.scripts.common.model.GitHubPullRequest
import org.oppia.android.scripts.common.model.GitHubPullRequestQueryData
import org.oppia.android.scripts.common.remote.GitHubService
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.IOException

/**
 * General utility for interfacing with a remote GitHub repository (specifically Oppia Android).
 *
 * Note that this utility expects 'gh' to be available in the local environment and be properly
 * authenticated.
 *
 * @property rootDirectory the [File] corresponding to the local repository's root directory
 * @property scriptBgDispatcher the dispatcher for offloading asynchronous network I/O operations
 * @property commandExecutor the executor for local commands (e.g. 'gh'). This defaults to a general
 *     [CommandExecutorImpl] implementation that relies upon [scriptBgDispatcher] for execution.
 * @property repoOwner the owner of the remote GitHub repository. This defaults to 'oppia'.
 * @property repoName the name of the remote GitHub repository. This defaults to 'oppia-android'.
 */
class GitHubClient(
  private val rootDirectory: File,
  private val scriptBgDispatcher: ScriptBackgroundCoroutineDispatcher,
  private val commandExecutor: CommandExecutor = CommandExecutorImpl(scriptBgDispatcher),
  private val repoOwner: String = "oppia",
  private val repoName: String = "oppia-android"
) {
  private val okHttpClient by lazy { OkHttpClient.Builder().build() }
  private val moshi by lazy { Moshi.Builder().build() }
  private val retrofit by lazy {
    Retrofit.Builder()
      .baseUrl(remoteApiUrl)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .client(okHttpClient)
      .build()
  }
  private val gitHubService by lazy { retrofit.create(GitHubService::class.java) }
  private val authorizationBearer by lazy { "Bearer ${retrieveAccessToken()}" }

  /**
   * Asynchronously returns all [GitHubIssue]s currently open in the Oppia Android GitHub project.
   */
  fun fetchAllOpenIssuesAsync(): Deferred<List<GitHubIssue>> {
    return CoroutineScope(scriptBgDispatcher).async {
      // Fetch issues one page at a time (starting at page 1) until all are found.
      fetchOpenIssuesRecursive(startPageNumber = 1)
    }
  }

  private suspend fun fetchOpenIssuesRecursive(startPageNumber: Int): List<GitHubIssue> {
    val issues = fetchOpenIssues(startPageNumber).await()
    return if (issues.isNotEmpty()) {
      issues + fetchOpenIssuesRecursive(startPageNumber + 1)
    } else issues
  }

  private fun fetchOpenIssues(pageNumber: Int): Deferred<List<GitHubIssue>> {
    return CoroutineScope(scriptBgDispatcher).async {
      val call = gitHubService.fetchOpenIssues(repoOwner, repoName, authorizationBearer, pageNumber)
      // Deferred blocking I/O operation to the dedicated I/O dispatcher.
      val response = withContext(Dispatchers.IO) { call.execute() }

      check(response.isSuccessful()) {
        "Failed to fetch issues at page $pageNumber: ${response.code()}\n${call.request()}" +
          "\n${response.errorBody()?.string()}."
      }
      return@async checkNotNull(response.body()) {
        "No issues response from GitHub for page: $pageNumber."
      }.filter { it.pullRequest == null }
    }
  }

  /**
   * Asynchronously returns the open (including draft) [GitHubPullRequest]s in the Oppia Android
   * GitHub project whose branch is named [branchName].
   *
   * Note that pull requests opened from different forks can use the same branch name, so callers
   * may need to check [GitHubPullRequest.headRepositoryOwner] to find a specific pull request.
   */
  fun fetchOpenPullRequestsForBranchAsync(branchName: String): Deferred<List<GitHubPullRequest>> {
    return CoroutineScope(scriptBgDispatcher).async {
      val data = queryPullRequests(
        query = OPEN_PULL_REQUESTS_FOR_BRANCH_QUERY,
        variables = mapOf("owner" to repoOwner, "name" to repoName, "branch" to branchName)
      )
      return@async checkNotNull(data.repository?.pullRequests) {
        "No pull requests response from GitHub for branch: $branchName."
      }.nodes.filterNotNull()
    }
  }

  /**
   * Asynchronously returns the [GitHubPullRequest] in the Oppia Android GitHub project with the
   * specified [pullRequestNumber].
   */
  fun fetchPullRequestAsync(pullRequestNumber: Int): Deferred<GitHubPullRequest> {
    return CoroutineScope(scriptBgDispatcher).async {
      val data = queryPullRequests(
        query = PULL_REQUEST_BY_NUMBER_QUERY,
        variables = mapOf("owner" to repoOwner, "name" to repoName, "number" to pullRequestNumber)
      )
      return@async checkNotNull(data.repository?.pullRequest) {
        "No pull request response from GitHub for number: $pullRequestNumber."
      }
    }
  }

  private suspend fun queryPullRequests(
    query: String,
    variables: Map<String, Any>
  ): GitHubPullRequestQueryData {
    val call = gitHubService.queryPullRequests(
      authorizationBearer, GitHubGraphQlRequest(query, variables)
    )
    // Deferred blocking I/O operation to the dedicated I/O dispatcher.
    val response = withContext(Dispatchers.IO) { call.execute() }
    check(response.isSuccessful()) {
      // Only the URL is included since the request's headers contain the access token.
      "Failed to query pull requests: ${response.code()}\n${call.request().url}" +
        "\n${response.errorBody()?.string()}."
    }
    val body = checkNotNull(response.body()) { "No response from GitHub for pull request query." }
    check(body.errors.isNullOrEmpty()) {
      "GitHub reported errors for pull request query: " +
        body.errors?.joinToString(separator = "\n") { it.message }
    }
    return checkNotNull(body.data) { "No data from GitHub for pull request query." }
  }

  private fun retrieveAccessToken(): String {
    // First, make sure the command actually exists.
    try {
      commandExecutor.executeCommand(rootDirectory, "gh", "help")
    } catch (e: IOException) {
      throw IllegalStateException(
        "Failed to interact with gh tool. Please make sure your environment is set up properly" +
          " per https://github.com/oppia/oppia-android/wiki/Static-Analysis-Checks" +
          "#todo-open-checks.",
        e
      )
    }

    // Retrieve the access token that 'gh' is configured to use (to allow the script to run without
    // being tied to a specific access token).
    return commandExecutor.executeCommand(rootDirectory, "gh", "auth", "token").also {
      check(it.exitCode == 0) {
        "Failed to retrieve auth token from GH tool. Please make sure your environment is set up" +
          " properly per https://github.com/oppia/oppia-android/wiki/Static-Analysis-Checks" +
          "#todo-open-checks. Command output:\n${it.output.joinToString(separator = "\n")}"
      }
    }.output.single()
  }

  companion object {
    // TODO(#5314): Migrate this over to a Dagger constant.
    /** The remote URL corresponding to GitHub's REST API. */
    var remoteApiUrl = "https://api.github.com/"

    // The 'first: 100' limits below are far above what a real branch or pull request will need.
    private const val PULL_REQUEST_FIELDS =
      "number state repository { nameWithOwner } headRepositoryOwner { login }" +
        " closingIssuesReferences(first: 100) {" +
        " nodes { number repository { nameWithOwner } } }"

    private const val OPEN_PULL_REQUESTS_FOR_BRANCH_QUERY =
      "query(\$owner: String!, \$name: String!, \$branch: String!) {" +
        " repository(owner: \$owner, name: \$name) {" +
        " pullRequests(headRefName: \$branch, states: [OPEN], first: 100) {" +
        " nodes { $PULL_REQUEST_FIELDS } } } }"

    private const val PULL_REQUEST_BY_NUMBER_QUERY =
      "query(\$owner: String!, \$name: String!, \$number: Int!) {" +
        " repository(owner: \$owner, name: \$name) {" +
        " pullRequest(number: \$number) { $PULL_REQUEST_FIELDS } } }"
  }
}
