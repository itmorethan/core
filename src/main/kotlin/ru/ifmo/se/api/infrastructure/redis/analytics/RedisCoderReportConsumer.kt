package ru.ifmo.se.api.infrastructure.redis.analytics

import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.data.redis.connection.stream.Consumer
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.ReadOffset
import org.springframework.data.redis.connection.stream.StreamOffset
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.stream.StreamListener
import org.springframework.data.redis.stream.StreamMessageListenerContainer
import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.analytics.CoderReportGenerationService
import ru.ifmo.se.api.domain.analytics.GitHubActivityUnavailableException
import ru.ifmo.se.api.domain.common.uuidV7
import ru.ifmo.se.api.domain.person.PersonId
import java.time.LocalDate

@Component
class RedisCoderReportConsumer(
    private val properties: CoderReportQueueProperties,
    streamKeyResolver: CoderReportStreamKeyResolver,
    stringRedisTemplate: StringRedisTemplate,
    private val listenerContainer: StreamMessageListenerContainer<String, MapRecord<String, String, String>>,
    private val coderReportGenerationService: CoderReportGenerationService,
) : StreamListener<String, MapRecord<String, String, String>> {
    private val streamKey = streamKeyResolver.resolveKey()
    private val streamOps = stringRedisTemplate.opsForStream<String, String>()

    @EventListener(ApplicationReadyEvent::class)
    @Order(Ordered.LOWEST_PRECEDENCE)
    fun start() {
        val consumerName = "worker-${uuidV7()}"
        val readRequest =
            StreamMessageListenerContainer.StreamReadRequest
                .builder(StreamOffset.create(streamKey, ReadOffset.lastConsumed()))
                .consumer(Consumer.from(properties.consumerGroup, consumerName))
                .autoAcknowledge(false)
                .cancelOnError { false }
                .build()

        listenerContainer.register(readRequest, this)
        listenerContainer.start()
    }

    override fun onMessage(message: MapRecord<String, String, String>) {
        val coderId = message.value[RedisCoderReportTaskQueue.FIELD_CODER_ID]?.let(PersonId::fromOrNull)
        val from = message.value[RedisCoderReportTaskQueue.FIELD_FROM]?.parseLocalDateOrNull()
        val to = message.value[RedisCoderReportTaskQueue.FIELD_TO]?.parseLocalDateOrNull() ?: from

        if (coderId == null || from == null || to == null) {
            acknowledge(message)
            return
        }

        try {
            coderReportGenerationService.generateReportsForCoder(coderId, from, to)
            acknowledge(message)
        } catch (_: GitHubActivityUnavailableException) {
        }
    }

    private fun acknowledge(message: MapRecord<String, String, String>) {
        streamOps.acknowledge(streamKey, properties.consumerGroup, message.id)
    }

    private fun String.parseLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()
}
