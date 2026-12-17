package ru.ifmo.se.api.application.submission

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.submission.RunnerServer
import ru.ifmo.se.api.domain.submission.RunnerServerId
import ru.ifmo.se.api.domain.submission.RunnerServerNotFoundException
import ru.ifmo.se.api.domain.submission.RunnerServerRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class RunnerServerService(
    private val runnerServerRepository: RunnerServerRepository,
    private val runnerServerPolicy: RunnerServerPolicy,
) {
    @ReadOnlyDataAccess
    fun listRunnerServers(caller: Person): List<RunnerServer> {
        runnerServerPolicy.checkCanManage(caller)
        return runnerServerRepository.findAll()
    }

    @ReadOnlyDataAccess
    fun getRunnerServer(
        caller: Person,
        id: RunnerServerId,
    ): RunnerServer {
        runnerServerPolicy.checkCanManage(caller)
        return runnerServerRepository.findById(id) ?: throw RunnerServerNotFoundException()
    }

    @WriteDataAccess
    @Transactional
    fun deleteRunnerServer(
        caller: Person,
        id: RunnerServerId,
    ) {
        runnerServerPolicy.checkCanManage(caller)
        runnerServerRepository.findById(id) ?: throw RunnerServerNotFoundException()
        runnerServerRepository.delete(id)
    }
}
