package ru.ifmo.se.api.application.contest

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.application.task.TaskDetails
import ru.ifmo.se.api.domain.contest.ContestAttemptRepository
import ru.ifmo.se.api.domain.contest.ContestId
import ru.ifmo.se.api.domain.contest.ContestNotFoundException
import ru.ifmo.se.api.domain.contest.ContestRepository
import ru.ifmo.se.api.domain.contest.ContestTask
import ru.ifmo.se.api.domain.contest.ContestTaskRepository
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.domain.person.PersonRepository
import ru.ifmo.se.api.domain.person.PersonRole
import ru.ifmo.se.api.domain.task.TaskId
import ru.ifmo.se.api.domain.task.TaskNotFoundException
import ru.ifmo.se.api.domain.task.TaskRepository
import ru.ifmo.se.common.datasource.ReadOnlyDataAccess
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.time.Instant

@Service
class ContestTaskService(
    private val contestRepository: ContestRepository,
    private val contestAttemptRepository: ContestAttemptRepository,
    private val contestTaskRepository: ContestTaskRepository,
    private val taskRepository: TaskRepository,
    private val personRepository: PersonRepository,
    private val contestTaskPolicy: ContestTaskPolicy,
) {
    @ReadOnlyDataAccess
    fun listContestTasks(
        caller: Person,
        contestId: ContestId,
    ): List<TaskDetails> {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        val isParticipant = contestRepository.isParticipant(contestId, caller.id)
        val hasActiveAttempt =
            caller.role == PersonRole.CANDIDATE &&
                contestAttemptRepository.findActive(contestId, caller.id, Instant.now()) != null
        contestTaskPolicy.checkCanView(caller, contest, isParticipant, hasActiveAttempt)

        val tasks = contestTaskRepository.findTasksByContestId(contestId)
        return tasks.map { task ->
            val author = personRepository.findById(task.authorId) ?: caller
            TaskDetails(task = task, author = author)
        }
    }

    @WriteDataAccess
    @Transactional
    fun addTaskToContest(
        caller: Person,
        contestId: ContestId,
        taskId: TaskId,
        maxAttempts: Int,
    ) {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        taskRepository.findById(taskId) ?: throw TaskNotFoundException()
        contestTaskPolicy.checkCanModify(caller, contest)

        contestTaskRepository.save(
            ContestTask(
                contestId = contestId,
                taskId = taskId,
                maxAttempts = maxAttempts,
            ),
        )
    }

    @WriteDataAccess
    @Transactional
    fun removeTaskFromContest(
        caller: Person,
        contestId: ContestId,
        taskId: TaskId,
    ) {
        val contest = contestRepository.findById(contestId) ?: throw ContestNotFoundException()
        taskRepository.findById(taskId) ?: throw TaskNotFoundException()
        contestTaskPolicy.checkCanModify(caller, contest)

        contestTaskRepository.delete(contestId, taskId)
    }
}
