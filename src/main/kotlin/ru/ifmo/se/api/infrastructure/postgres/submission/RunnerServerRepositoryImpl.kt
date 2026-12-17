package ru.ifmo.se.api.infrastructure.postgres.submission

import org.springframework.data.domain.Sort
import org.springframework.stereotype.Repository
import ru.ifmo.se.api.domain.submission.RunnerServer
import ru.ifmo.se.api.domain.submission.RunnerServerId
import ru.ifmo.se.api.domain.submission.RunnerServerRepository

@Repository
class RunnerServerRepositoryImpl(
    private val repo: JpaRunnerServerRepository,
    private val mapper: RunnerServerEntityMapper,
) : RunnerServerRepository {
    override fun findById(id: RunnerServerId): RunnerServer? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    override fun findAll(): List<RunnerServer> = repo.findAll(Sort.by("id")).map(mapper::toDomain)

    override fun delete(id: RunnerServerId) = repo.deleteById(id.value)
}
