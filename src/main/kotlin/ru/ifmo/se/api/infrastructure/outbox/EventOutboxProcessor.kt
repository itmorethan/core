package ru.ifmo.se.api.infrastructure.outbox

import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate
import ru.ifmo.se.api.application.common.EventHandler
import ru.ifmo.se.api.application.common.inTransaction
import ru.ifmo.se.common.datasource.WriteDataAccess
import java.util.UUID

@Component
class EventOutboxProcessor(
    private val outboxRepository: JpaEventOutboxRepository,
    private val mapper: EventOutboxEntityMapper,
    private val eventHandlers: List<EventHandler>,
    private val transactionTemplate: TransactionTemplate,
    private val properties: EventOutboxProperties,
) {
    @WriteDataAccess
    fun processPending(): Int {
        var totalProcessed = 0

        while (true) {
            val (fetched, processed) =
                transactionTemplate.inTransaction {
                    val entries =
                        outboxRepository.findBatchForUpdateSkipLocked(
                            maxRetries = properties.maxRetries,
                            limit = properties.batchSize,
                        )
                    if (entries.isEmpty()) {
                        return@inTransaction 0 to 0
                    }

                    val processedIds = mutableListOf<UUID>()
                    val failedEntries = mutableListOf<EventOutboxEntity>()

                    entries.forEach { entry ->
                        runCatching {
                            val event = mapper.toDomain(entry)
                            eventHandlers.forEach { it.handle(event) }
                        }.onSuccess {
                            processedIds += entry.id
                        }.onFailure {
                            entry.retryCount = (entry.retryCount + 1).toShort()
                            failedEntries += entry
                        }
                    }

                    if (processedIds.isNotEmpty()) {
                        outboxRepository.deleteAllByIdInBatch(processedIds)
                    }
                    if (failedEntries.isNotEmpty()) {
                        outboxRepository.saveAll(failedEntries)
                    }

                    entries.size to processedIds.size
                }

            totalProcessed += processed
            if (fetched < properties.batchSize || processed == 0) {
                break
            }
        }

        return totalProcessed
    }
}
