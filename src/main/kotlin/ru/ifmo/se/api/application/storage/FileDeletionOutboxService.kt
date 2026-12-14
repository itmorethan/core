package ru.ifmo.se.api.application.storage

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import ru.ifmo.se.api.application.common.inTransaction
import ru.ifmo.se.api.domain.storage.FileDeletionOutboxRepository
import ru.ifmo.se.common.datasource.WriteDataAccess

@Service
class FileDeletionOutboxService(
    private val outboxRepository: FileDeletionOutboxRepository,
    private val fileStorageDeleter: FileStorageDeleter,
    private val transactionTemplate: TransactionTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @WriteDataAccess
    fun processPendingDeletions(batchSize: Int): Int {
        var totalDeleted = 0

        while (true) {
            val (fetched, deleted) =
                transactionTemplate.inTransaction {
                    val entries = outboxRepository.findBatchForUpdateSkipLocked(batchSize)
                    if (entries.isEmpty()) {
                        return@inTransaction 0 to 0
                    }

                    val deletedIds =
                        entries.mapNotNull { entry ->
                            runCatching {
                                fileStorageDeleter.delete(entry.s3key)
                                entry.id
                            }.onFailure { ex ->
                                log.warn("Failed to delete file '{}' from storage, will retry later.", entry.s3key, ex)
                            }.getOrNull()
                        }

                    if (deletedIds.isNotEmpty()) {
                        outboxRepository.deleteAllByIds(deletedIds)
                    }

                    entries.size to deletedIds.size
                }

            totalDeleted += deleted
            if (fetched < batchSize || deleted == 0) {
                break
            }
        }

        return totalDeleted
    }
}
