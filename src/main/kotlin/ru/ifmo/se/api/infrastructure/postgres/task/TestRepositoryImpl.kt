package ru.ifmo.se.api.infrastructure.postgres.task

import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxRepository
import ru.ifmo.se.api.domain.task.TaskId
import ru.ifmo.se.api.domain.task.Test
import ru.ifmo.se.api.domain.task.TestId
import ru.ifmo.se.api.domain.task.TestRepository

@Repository
class TestRepositoryImpl(
    private val repo: JpaTestRepository,
    private val mapper: TestEntityMapper,
    private val outboxRepository: FileDeletionOutboxRepository,
) : TestRepository {
    override fun findById(id: TestId): Test? = repo.findById(id.value).map(mapper::toDomain).orElse(null)

    override fun findByTaskId(taskId: TaskId): List<Test> = repo.findByTaskId(taskId.value).map(mapper::toDomain)

    override fun findVisibleByTaskId(taskId: TaskId): List<Test> = repo.findByTaskIdAndIsHiddenFalse(taskId.value).map(mapper::toDomain)

    @Transactional
    override fun save(test: Test): Test {
        val existing = repo.findById(test.id.value).orElse(null)
        val oldInputKey = existing?.inputS3key
        val oldOutputKey = existing?.outputS3key
        val saved = mapper.toDomain(repo.save(mapper.toEntity(test)))
        val obsoleteKeys =
            buildList {
                if (oldInputKey != null && oldInputKey != test.inputS3key) add(oldInputKey)
                if (oldOutputKey != null && oldOutputKey != test.outputS3key) add(oldOutputKey)
            }
        outboxRepository.enqueueAll(obsoleteKeys)
        return saved
    }

    @Transactional
    override fun saveAll(tests: List<Test>): List<Test> = repo.saveAll(tests.map(mapper::toEntity)).map(mapper::toDomain)

    @Transactional
    override fun delete(id: TestId) {
        val existing = repo.findById(id.value).orElse(null) ?: return
        val keys = listOf(existing.inputS3key, existing.outputS3key)
        repo.deleteById(id.value)
        outboxRepository.enqueueAll(keys)
    }

    @Transactional
    override fun deleteAll(ids: List<TestId>) {
        if (ids.isEmpty()) return
        val uuids = ids.map { it.value }
        val keys = repo.findAllById(uuids).flatMap { listOf(it.inputS3key, it.outputS3key) }
        repo.deleteAllById(uuids)
        outboxRepository.enqueueAll(keys)
    }

    @Transactional
    override fun deleteAllByTaskId(taskId: TaskId) {
        val keys = repo.findByTaskId(taskId.value).flatMap { listOf(it.inputS3key, it.outputS3key) }
        repo.deleteByTaskId(taskId.value)
        outboxRepository.enqueueAll(keys)
    }
}
