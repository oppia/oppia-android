package org.oppia.android.scripts.common.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Moshi data structure representing a pull request on GitHub, as returned by GitHub's GraphQL API.
 *
 * @property number the unique number corresponding to this pull request (i.e. the number listed
 *     after 'pull/' in a pull request's GitHub URL)
 * @property state whether the pull request is 'OPEN' (which includes drafts), 'CLOSED', or 'MERGED'
 * @property repository the repository that the pull request was opened in
 * @property headRepositoryOwner the owner of the repository that the pull request's branch lives
 *     in, or null if that repository has been deleted
 * @property closingIssuesReferences the issues that GitHub will close when this pull request is
 *     merged, which can include issues from other repositories
 */
@JsonClass(generateAdapter = true)
data class GitHubPullRequest(
  @Json(name = "number") val number: Int,
  @Json(name = "state") val state: String,
  @Json(name = "repository") val repository: GitHubRepository,
  @Json(name = "headRepositoryOwner") val headRepositoryOwner: GitHubRepositoryOwner? = null,
  @Json(name = "closingIssuesReferences") val closingIssuesReferences: GitHubIssueConnection
)

/**
 * Moshi data structure representing a GitHub repository.
 *
 * @property nameWithOwner the full name of the repository (e.g. 'oppia/oppia-android')
 */
@JsonClass(generateAdapter = true)
data class GitHubRepository(@Json(name = "nameWithOwner") val nameWithOwner: String)

/**
 * Moshi data structure representing the owner (a user or an organization) of a GitHub repository.
 *
 * @property login the GitHub username of the owner
 */
@JsonClass(generateAdapter = true)
data class GitHubRepositoryOwner(@Json(name = "login") val login: String)

/**
 * Moshi data structure representing a list of issues returned by GitHub's GraphQL API.
 *
 * @property nodes the issues in the list, where null is used for any that couldn't be retrieved
 */
@JsonClass(generateAdapter = true)
data class GitHubIssueConnection(@Json(name = "nodes") val nodes: List<GitHubIssueReference?>)

/**
 * Moshi data structure representing a reference to an issue in GitHub's GraphQL API.
 *
 * @property number the unique number corresponding to the referenced issue
 * @property repository the repository that the referenced issue belongs to
 */
@JsonClass(generateAdapter = true)
data class GitHubIssueReference(
  @Json(name = "number") val number: Int,
  @Json(name = "repository") val repository: GitHubRepository
)

/**
 * Moshi data structure representing a list of pull requests returned by GitHub's GraphQL API.
 *
 * @property nodes the pull requests in the list, where null is used for any that couldn't be
 *     retrieved
 */
@JsonClass(generateAdapter = true)
data class GitHubPullRequestConnection(@Json(name = "nodes") val nodes: List<GitHubPullRequest?>)

/**
 * Moshi data structure representing a request to GitHub's GraphQL API.
 *
 * @property query the GraphQL query to run
 * @property variables the values for the variables used in [query]
 */
@JsonClass(generateAdapter = true)
data class GitHubGraphQlRequest(
  @Json(name = "query") val query: String,
  @Json(name = "variables") val variables: Map<String, Any>
)

/**
 * Moshi data structure representing a response from GitHub's GraphQL API for a pull request query.
 *
 * @property data the result of the query, or null if the query failed
 * @property errors the errors reported by GitHub, or null if there were none
 */
@JsonClass(generateAdapter = true)
data class GitHubPullRequestQueryResponse(
  @Json(name = "data") val data: GitHubPullRequestQueryData? = null,
  @Json(name = "errors") val errors: List<GitHubGraphQlError>? = null
)

/**
 * Moshi data structure representing the data returned for a pull request query.
 *
 * @property repository the queried repository, or null if it couldn't be found
 */
@JsonClass(generateAdapter = true)
data class GitHubPullRequestQueryData(
  @Json(name = "repository") val repository: GitHubPullRequestQueryRepository? = null
)

/**
 * Moshi data structure representing the repository fields returned for a pull request query.
 *
 * Only one of the two properties is set, depending on whether the query looked up pull requests by
 * branch name or a single pull request by its number.
 *
 * @property pullRequests the pull requests that were found for a branch name
 * @property pullRequest the pull request that was found for a number, or null if there isn't one
 */
@JsonClass(generateAdapter = true)
data class GitHubPullRequestQueryRepository(
  @Json(name = "pullRequests") val pullRequests: GitHubPullRequestConnection? = null,
  @Json(name = "pullRequest") val pullRequest: GitHubPullRequest? = null
)

/**
 * Moshi data structure representing an error returned by GitHub's GraphQL API.
 *
 * @property message the description of the error
 */
@JsonClass(generateAdapter = true)
data class GitHubGraphQlError(@Json(name = "message") val message: String)
