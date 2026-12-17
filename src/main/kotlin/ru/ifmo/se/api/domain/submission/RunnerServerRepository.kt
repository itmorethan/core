package ru.ifmo.se.api.domain.submission

interface RunnerServerRepository {
    fun findById(id: RunnerServerId): RunnerServer?

    fun findAll(): List<RunnerServer>

    fun delete(id: RunnerServerId)
}
