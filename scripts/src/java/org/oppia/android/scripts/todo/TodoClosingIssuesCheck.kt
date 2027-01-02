package org.oppia.android.scripts.todo

import kotlinx.coroutines.runBlocking
import org.oppia.android.scripts.common.CommandExecutor
import org.oppia.android.scripts.common.CommandExecutorImpl
import org.oppia.android.scripts.common.GitHubClient
import org.oppia.android.scripts.common.ScriptBackgroundCoroutineDispatcher
import org.oppia.android.scripts.common.model.GitHubPullRequest
import org.oppia.android.scripts.todo.model.Todo
import java.io.File

/**
 * Script for ensuring that the issues an open pull request will close don't still have TODOs in
 * the codebase (since those issues would otherwise be reopened right after the pull request is
 * merged).
 *
 * Usage:
 *   bazel run //scripts:todo_closing_issues_check -- <path_to_directory_root>
 *   [<git_ref> <repo_owner>]
 *
 * Arguments:
 * - path_to_directory_root: directory path to the root of the Oppia Android repository.
 * - git_ref: optional. The full git ref being checked (e.g. 'refs/pull/123/merge' or
 *     'refs/heads/develop'). This is meant for CI, where the checked out commit usually isn't on a
 *     local branch.
 * - repo_owner: the owner of the repository that git_ref belongs to. This must be provided if, and
 *     only if, git_ref is provided.
 *
 * When only the repository root is provided, the pull request is found by matching the current
 * local branch against the remote branch (and fork) that it tracks. If that branch doesn't have an
 * open pull request, the branch with the same name on the 'origin' remote is checked instead.
 *
 * Example:
 *   bazel run //scripts:todo_closing_issues_check -- $(pwd)
 *   bazel run //scripts:todo_closing_issues_check -- $(pwd) refs/pull/123/merge oppia
 */
fun main(vararg args: String) {
  val repoRoot = File(args[0]).absoluteFile.normalize()
  val gitRef = args.getOrNull(1)
  val repoOwner = args.getOrNull(2)
  require((gitRef == null) == (repoOwner == null)) {
    "Expected both a git ref and a repository owner to be provided, or neither."
  }
  ScriptBackgroundCoroutineDispatcher().use { scriptBgDispatcher ->
    TodoClosingIssuesCheck(repoRoot, scriptBgDispatcher).runTodoClosingIssuesCheck(
      gitRef, repoOwner
    )
  }
}

/**
 * Checks that the issues which the pull request for the current branch will close don't have any
 * remaining TODOs.
 *
 * @property repoRoot the root directory of the repository
 * @property scriptBgDispatcher the [ScriptBackgroundCoroutineDispatcher] to be used for running
 *     the check
 * @property commandExecutor the [CommandExecutor] to use when running 'git' and 'gh' commands
 */
class TodoClosingIssuesCheck(
  private val repoRoot: File,
  private val scriptBgDispatcher: ScriptBackgroundCoroutineDispatcher,
  private val commandExecutor: CommandExecutor = CommandExecutorImpl(scriptBgDispatcher)
) {
  private val gitHubClient by lazy { GitHubClient(repoRoot, scriptBgDispatcher, commandExecutor) }

  /**
   * Finds the open pull request(s) for the current branch and fails if any of the issues that they
   * will close still have TODOs in the repository. If no open pull request can be found, the check
   * is skipped.
   *
   * @param gitRef the full git ref to check (as described in the script's usage), or null to use
   *     the current local branch
   * @param repoOwner the owner of the repository that [gitRef] belongs to, or null if [gitRef] is
   *     null
   */
  fun runTodoClosingIssuesCheck(gitRef: String?, repoOwner: String?) {
    val pullRequests = if (gitRef != null) {
      findPullRequestsForGitRef(gitRef, checkNotNull(repoOwner) { "Missing repository owner." })
    } else findPullRequestsForLocalBranch()

    if (pullRequests.isEmpty()) {
      println("TODO CLOSING ISSUES CHECK SKIPPED")
      return
    }

    val todos = TodoCollector.collectCorrectlyFormattedTodos(
      TodoCollector.collectTodos(repoPath = "${repoRoot.path}/")
    )
    val failingPullRequestCount = pullRequests.count { pullRequest ->
      checkPullRequest(pullRequest, todos)
    }

    if (failingPullRequestCount > 0) {
      println(
        "Resolve these TODOs, or use 'Fixes part of #<issue>' for issues that shouldn't be closed" +
          " yet."
      )
      println(
        "Refer to https://github.com/oppia/oppia-android/wiki/Static-Analysis-Checks" +
          "#todo-closing-issues-check for more details on how to fix this.\n"
      )
      throw Exception("TODO CLOSING ISSUES CHECK FAILED")
    } else println("TODO CLOSING ISSUES CHECK PASSED")
  }

  /**
   * Logs the TODOs that correspond to the issues that [pullRequest] will close.
   *
   * @return whether any such TODOs were found
   */
  private fun checkPullRequest(pullRequest: GitHubPullRequest, todos: List<Todo>): Boolean {
    // Pull requests can also close issues in other repositories, but TODOs only refer to issues in
    // this one.
    val repository = pullRequest.repository
    val closingIssueNumbers = pullRequest.closingIssuesReferences.nodes.filterNotNull()
      .filter { it.repository == repository }
      .map { it.number }
      .toSet()
    if (closingIssueNumbers.isEmpty()) {
      println(
        "Pull request #${pullRequest.number} isn't set to close any issues in" +
          " ${repository.nameWithOwner}.\n"
      )
      return false
    }

    val failingTodos = todos.filter { todo ->
      TodoCollector.parseIssueNumberFromTodo(todo.lineContent) in closingIssueNumbers
    }.sortedWith(compareBy({ it.file.path }, { it.lineNumber }))
    if (failingTodos.isEmpty()) {
      val issueList = closingIssueNumbers.sorted().joinToString { "#$it" }
      println("Pull request #${pullRequest.number} will close $issueList, with no TODOs left.\n")
      return false
    }

    println(
      "Pull request #${pullRequest.number} will close issues that still have TODOs in the code:"
    )
    failingTodos.forEach { todo ->
      val issueNumber = TodoCollector.parseIssueNumberFromTodo(todo.lineContent)
      println("- ${todo.file.toRelativeString(repoRoot)}:${todo.lineNumber} (#$issueNumber)")
    }
    println()
    return true
  }

  private fun findPullRequestsForGitRef(
    gitRef: String,
    repoOwner: String
  ): List<GitHubPullRequest> {
    val pullRequestNumber =
      PULL_REQUEST_REF_REGEX.matchEntire(gitRef)?.groupValues?.get(1)?.toInt()
        ?: MERGE_QUEUE_REF_REGEX.matchEntire(gitRef)?.groupValues?.get(1)?.toInt()
    if (pullRequestNumber != null) {
      val pullRequest = runBlocking {
        gitHubClient.fetchPullRequestAsync(pullRequestNumber).await()
      }
      if (pullRequest.state != OPEN_PULL_REQUEST_STATE) {
        println("Pull request #$pullRequestNumber isn't open, so there's nothing to check.")
        return listOf()
      }
      return listOf(pullRequest)
    }

    val branchName = BRANCH_REF_REGEX.matchEntire(gitRef)?.groupValues?.get(1)
    if (branchName == null) {
      println("Git ref $gitRef isn't a branch or a pull request, so there's nothing to check.")
      return listOf()
    }
    return findOpenPullRequests(branchName, repoOwner)
  }

  private fun findPullRequestsForLocalBranch(): List<GitHubPullRequest> {
    val localBranch = runGitCommand("rev-parse", "--abbrev-ref", "HEAD")
    if (localBranch == null || localBranch == "HEAD") {
      println("No local branch is checked out, so there's no pull request to check.")
      return listOf()
    }

    // A branch that's pushed without '-u' doesn't track the pushed branch. Instead, it tracks
    // nothing or the branch that it was created from (e.g. upstream's develop), so the branch with
    // the same name on origin is used when the tracked branch doesn't have an open pull request.
    return listOfNotNull(findTrackedBranch(localBranch), RemoteBranch("origin", localBranch))
      .distinct()
      .asSequence()
      .map { findOpenPullRequestsForRemoteBranch(it) }
      .firstOrNull { it.isNotEmpty() }
      ?: listOf()
  }

  private fun findTrackedBranch(localBranch: String): RemoteBranch? {
    val remoteName = runGitCommand("config", "branch.$localBranch.remote") ?: return null
    val remoteBranchRef = runGitCommand("config", "branch.$localBranch.merge") ?: return null
    return RemoteBranch(remoteName, remoteBranchRef.removePrefix("refs/heads/"))
  }

  private fun findOpenPullRequestsForRemoteBranch(
    remoteBranch: RemoteBranch
  ): List<GitHubPullRequest> {
    val (remoteName, branchName) = remoteBranch
    val remoteUrl = runGitCommand("remote", "get-url", remoteName)
    val remoteOwner = remoteUrl?.let { GITHUB_REMOTE_URL_REGEX.find(it) }?.groupValues?.get(1)
    if (remoteOwner == null) {
      println("Remote $remoteName isn't a GitHub repository, so it has no pull requests to check.")
      return listOf()
    }
    return findOpenPullRequests(branchName, remoteOwner)
  }

  private fun findOpenPullRequests(branchName: String, owner: String): List<GitHubPullRequest> {
    // Pull requests from different forks can use the same branch name, so only those from the
    // expected fork are kept.
    val pullRequests = runBlocking {
      gitHubClient.fetchOpenPullRequestsForBranchAsync(branchName).await()
    }.filter { it.headRepositoryOwner?.login.equals(owner, ignoreCase = true) }
    if (pullRequests.isEmpty()) {
      println("No open pull request was found for branch $owner:$branchName.")
    }
    return pullRequests
  }

  private fun runGitCommand(vararg arguments: String): String? {
    val result =
      commandExecutor.executeCommand(repoRoot, "git", *arguments, includeErrorOutput = false)
    return result.output.singleOrNull()?.trim()?.takeIf { result.exitCode == 0 && it.isNotEmpty() }
  }

  private data class RemoteBranch(val remoteName: String, val branchName: String)

  private companion object {
    private const val OPEN_PULL_REQUEST_STATE = "OPEN"
    private val PULL_REQUEST_REF_REGEX = Regex("refs/pull/(\\d+)/(?:merge|head)")
    // Merge queue branches look like 'gh-readonly-queue/<base_branch>/pr-<number>-<commit_sha>'.
    private val MERGE_QUEUE_REF_REGEX =
      Regex("refs/heads/gh-readonly-queue/.+/pr-(\\d+)-[0-9a-f]+")
    private val BRANCH_REF_REGEX = Regex("refs/heads/(.+)")
    // Matches both HTTPS (https://github.com/owner/repo.git) and SSH (git@github.com:owner/repo)
    // remote URLs.
    private val GITHUB_REMOTE_URL_REGEX = Regex("github\\.com[:/]([^/]+)/[^/]+$")
  }
}
