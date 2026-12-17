package ru.ifmo.se.api.infrastructure.github

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.body
import ru.ifmo.se.api.application.analytics.GitHubActivityProvider
import ru.ifmo.se.api.domain.analytics.ActivityMetrics
import ru.ifmo.se.api.domain.analytics.GitHubActivityUnavailableException
import ru.ifmo.se.api.domain.analytics.GitHubUserNotFoundException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Component
class GitHubApiClient(
    @Value("\${app.github.token}") private val token: String,
    @Value("\${app.github.base-url}") private val baseUrl: String,
) : GitHubActivityProvider {
    private val restClient =
        RestClient
            .builder()
            .baseUrl(baseUrl)
            .defaultHeader("Accept", "application/vnd.github+json")
            .defaultHeader("User-Agent", "itmo-team-api")
            .let { builder ->
                if (token.isNotBlank()) builder.defaultHeader("Authorization", "Bearer $token") else builder
            }.requestFactory(
                SimpleClientHttpRequestFactory().apply {
                    setConnectTimeout(Duration.ofSeconds(5))
                    setReadTimeout(Duration.ofSeconds(15))
                },
            ).build()

    override fun fetchDailyActivityRange(
        githubUsername: String,
        from: LocalDate,
        to: LocalDate,
    ): Map<LocalDate, ActivityMetrics> {
        val username = githubUsername.trim().takeIf { it.isNotEmpty() } ?: return emptyMap()
        if (from.isAfter(to)) return emptyMap()
        if (token.isBlank()) {
            throw GitHubActivityUnavailableException("GitHub token is not configured for GraphQL API.")
        }

        val dailyMetrics = linkedMapOf<LocalDate, ActivityMetrics>()
        var cursorDate = from
        while (!cursorDate.isAfter(to)) {
            dailyMetrics[cursorDate] = ActivityMetrics.ZERO
            cursorDate = cursorDate.plusDays(1)
        }

        val fromInstant = from.atStartOfDay(ZONE_MOSCOW).toInstant()
        val toInstant =
            to
                .plusDays(1)
                .atStartOfDay(ZONE_MOSCOW)
                .toInstant()
                .minusSeconds(1)

        fetchContributions(username, fromInstant, toInstant, dailyMetrics)
        fetchClosedPullRequests(username, fromInstant, toInstant, dailyMetrics)

        return dailyMetrics
    }

    private fun fetchContributions(
        username: String,
        fromInstant: Instant,
        toInstant: Instant,
        dailyMetrics: MutableMap<LocalDate, ActivityMetrics>,
    ) {
        val response =
            executeGraphQl<ContributionsData>(
                username = username,
                query = CONTRIBUTIONS_QUERY,
                variables =
                    mapOf(
                        "login" to username,
                        "from" to fromInstant.toString(),
                        "to" to toInstant.toString(),
                    ),
            )

        val collection =
            response.user?.contributionsCollection
                ?: throw GitHubUserNotFoundException(username)

        collection.commitContributionsByRepository.forEach { repoContrib ->
            repoContrib.contributions.nodes.forEach { node ->
                node?.occurredAt?.toMoscowDate()?.let { date ->
                    dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countCommits = node.commitCount))
                }
            }
        }

        collection.pullRequestContributions.nodes.forEach { node ->
            node?.occurredAt?.toMoscowDate()?.let { date ->
                dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countOpenedPr = 1))
            }
        }

        collection.pullRequestReviewContributions.nodes.forEach { node ->
            node?.occurredAt?.toMoscowDate()?.let { date ->
                dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countReviewedPr = 1))
            }
        }

        var prPageInfo = collection.pullRequestContributions.pageInfo
        var prPages = 1
        while (prPageInfo.hasNextPage && prPageInfo.endCursor != null && prPages < MAX_PAGES) {
            val next =
                executeGraphQl<PullRequestContributionsPageData>(
                    username = username,
                    query = PR_CONTRIBUTIONS_PAGE_QUERY,
                    variables =
                        mapOf(
                            "login" to username,
                            "from" to fromInstant.toString(),
                            "to" to toInstant.toString(),
                            "cursor" to prPageInfo.endCursor,
                        ),
                ).user?.contributionsCollection?.pullRequestContributions ?: break

            next.nodes.forEach { node ->
                node?.occurredAt?.toMoscowDate()?.let { date ->
                    dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countOpenedPr = 1))
                }
            }
            prPageInfo = next.pageInfo
            prPages++
        }

        var reviewPageInfo = collection.pullRequestReviewContributions.pageInfo
        var reviewPages = 1
        while (reviewPageInfo.hasNextPage && reviewPageInfo.endCursor != null && reviewPages < MAX_PAGES) {
            val next =
                executeGraphQl<ReviewContributionsPageData>(
                    username = username,
                    query = REVIEW_CONTRIBUTIONS_PAGE_QUERY,
                    variables =
                        mapOf(
                            "login" to username,
                            "from" to fromInstant.toString(),
                            "to" to toInstant.toString(),
                            "cursor" to reviewPageInfo.endCursor,
                        ),
                ).user?.contributionsCollection?.pullRequestReviewContributions ?: break

            next.nodes.forEach { node ->
                node?.occurredAt?.toMoscowDate()?.let { date ->
                    dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countReviewedPr = 1))
                }
            }
            reviewPageInfo = next.pageInfo
            reviewPages++
        }
    }

    private fun fetchClosedPullRequests(
        username: String,
        fromInstant: Instant,
        toInstant: Instant,
        dailyMetrics: MutableMap<LocalDate, ActivityMetrics>,
    ) {
        val searchQuery = "is:pr author:$username closed:$fromInstant..$toInstant"
        var cursor: String? = null
        var page = 0

        do {
            val variables =
                buildMap<String, Any> {
                    put("query", searchQuery)
                    if (cursor != null) put("cursor", cursor)
                }
            val searchResult =
                executeGraphQl<ClosedPrSearchData>(
                    username = username,
                    query = CLOSED_PRS_SEARCH_QUERY,
                    variables = variables,
                ).search

            searchResult.nodes.forEach { node ->
                node?.closedAt?.toMoscowDate()?.let { date ->
                    dailyMetrics.add(date, ActivityMetrics.ZERO.copy(countClosedPr = 1))
                }
            }

            cursor = if (searchResult.pageInfo.hasNextPage) searchResult.pageInfo.endCursor else null
            page++
        } while (cursor != null && page < MAX_PAGES)
    }

    private inline fun <reified T> executeGraphQl(
        username: String,
        query: String,
        variables: Map<String, Any?>,
    ): T {
        val envelope =
            try {
                restClient
                    .post()
                    .uri("/graphql")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(GraphQlRequest(query = query, variables = variables))
                    .retrieve()
                    .body<GraphQlResponse<T>>()
            } catch (ex: RestClientException) {
                throw GitHubActivityUnavailableException("Failed to fetch GitHub activity for '$username'.", ex)
            } ?: throw GitHubActivityUnavailableException("Empty GitHub GraphQL response for '$username'.")

        val errors = envelope.errors.orEmpty()
        if (errors.any { it.type == "NOT_FOUND" }) {
            throw GitHubUserNotFoundException(username)
        }
        if (errors.isNotEmpty()) {
            val summary = errors.mapNotNull { it.message }.joinToString("; ")
            throw GitHubActivityUnavailableException("GitHub GraphQL error for '$username': $summary")
        }

        return envelope.data
            ?: throw GitHubActivityUnavailableException("Missing data in GitHub GraphQL response for '$username'.")
    }

    private fun MutableMap<LocalDate, ActivityMetrics>.add(
        date: LocalDate,
        delta: ActivityMetrics,
    ) {
        val current = this[date] ?: return
        this[date] = current + delta
    }

    private fun String.toMoscowDate(): LocalDate? = runCatching { Instant.parse(this).atZone(ZONE_MOSCOW).toLocalDate() }.getOrNull()

    private data class GraphQlRequest(
        val query: String,
        val variables: Map<String, Any?>,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class GraphQlResponse<T>(
        val data: T? = null,
        val errors: List<GraphQlError>? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class GraphQlError(
        val type: String? = null,
        val message: String? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class PageInfo(
        val hasNextPage: Boolean = false,
        val endCursor: String? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ContributionsData(
        val user: ContributionsUser? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ContributionsUser(
        val contributionsCollection: ContributionsCollection? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ContributionsCollection(
        val commitContributionsByRepository: List<CommitContributionsByRepository> = emptyList(),
        val pullRequestContributions: OccurredAtConnection = OccurredAtConnection(),
        val pullRequestReviewContributions: OccurredAtConnection = OccurredAtConnection(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class CommitContributionsByRepository(
        val contributions: CommitContributionConnection = CommitContributionConnection(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class CommitContributionConnection(
        val nodes: List<CommitContributionNode?> = emptyList(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class CommitContributionNode(
        val occurredAt: String? = null,
        val commitCount: Int = 0,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class OccurredAtConnection(
        val nodes: List<OccurredAtNode?> = emptyList(),
        val pageInfo: PageInfo = PageInfo(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class OccurredAtNode(
        val occurredAt: String? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class PullRequestContributionsPageData(
        val user: PullRequestContributionsPageUser? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class PullRequestContributionsPageUser(
        val contributionsCollection: PullRequestContributionsOnly? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class PullRequestContributionsOnly(
        val pullRequestContributions: OccurredAtConnection = OccurredAtConnection(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ReviewContributionsPageData(
        val user: ReviewContributionsPageUser? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ReviewContributionsPageUser(
        val contributionsCollection: ReviewContributionsOnly? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ReviewContributionsOnly(
        val pullRequestReviewContributions: OccurredAtConnection = OccurredAtConnection(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ClosedPrSearchData(
        val search: ClosedPrSearchConnection = ClosedPrSearchConnection(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ClosedPrSearchConnection(
        val nodes: List<ClosedPrNode?> = emptyList(),
        val pageInfo: PageInfo = PageInfo(),
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class ClosedPrNode(
        val closedAt: String? = null,
    )

    private companion object {
        private const val MAX_PAGES = 10
        val ZONE_MOSCOW: ZoneId = ZoneId.of("Europe/Moscow")

        private val CONTRIBUTIONS_QUERY =
            """
            query(${"$"}login: String!, ${"$"}from: DateTime!, ${"$"}to: DateTime!) {
              user(login: ${"$"}login) {
                contributionsCollection(from: ${"$"}from, to: ${"$"}to) {
                  commitContributionsByRepository(maxRepositories: 100) {
                    contributions(first: 100) {
                      nodes {
                        occurredAt
                        commitCount
                      }
                    }
                  }
                  pullRequestContributions(first: 100) {
                    nodes {
                      occurredAt
                    }
                    pageInfo {
                      hasNextPage
                      endCursor
                    }
                  }
                  pullRequestReviewContributions(first: 100) {
                    nodes {
                      occurredAt
                    }
                    pageInfo {
                      hasNextPage
                      endCursor
                    }
                  }
                }
              }
            }
            """.trimIndent()

        private val PR_CONTRIBUTIONS_PAGE_QUERY =
            """
            query(${"$"}login: String!, ${"$"}from: DateTime!, ${"$"}to: DateTime!, ${"$"}cursor: String) {
              user(login: ${"$"}login) {
                contributionsCollection(from: ${"$"}from, to: ${"$"}to) {
                  pullRequestContributions(first: 100, after: ${"$"}cursor) {
                    nodes {
                      occurredAt
                    }
                    pageInfo {
                      hasNextPage
                      endCursor
                    }
                  }
                }
              }
            }
            """.trimIndent()

        private val REVIEW_CONTRIBUTIONS_PAGE_QUERY =
            """
            query(${"$"}login: String!, ${"$"}from: DateTime!, ${"$"}to: DateTime!, ${"$"}cursor: String) {
              user(login: ${"$"}login) {
                contributionsCollection(from: ${"$"}from, to: ${"$"}to) {
                  pullRequestReviewContributions(first: 100, after: ${"$"}cursor) {
                    nodes {
                      occurredAt
                    }
                    pageInfo {
                      hasNextPage
                      endCursor
                    }
                  }
                }
              }
            }
            """.trimIndent()

        private val CLOSED_PRS_SEARCH_QUERY =
            """
            query(${"$"}query: String!, ${"$"}cursor: String) {
              search(query: ${"$"}query, type: ISSUE, first: 100, after: ${"$"}cursor) {
                nodes {
                  ... on PullRequest {
                    closedAt
                  }
                }
                pageInfo {
                  hasNextPage
                  endCursor
                }
              }
            }
            """.trimIndent()
    }
}
