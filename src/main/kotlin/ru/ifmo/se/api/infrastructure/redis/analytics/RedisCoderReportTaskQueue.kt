package ru.ifmo.se.api.infrastructure.redis.analytics

import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.analytics.CoderReportTask
import ru.ifmo.se.api.application.analytics.CoderReportTaskQueue

@Component
class RedisCoderReportTaskQueue(
    stringRedisTemplate: StringRedisTemplate,
    streamKeyResolver: CoderReportStreamKeyResolver,
) : CoderReportTaskQueue {
    private val streamKey = streamKeyResolver.resolveKey()
    private val streamOps = stringRedisTemplate.opsForStream<String, String>()

    override fun enqueue(task: CoderReportTask) {
        streamOps.add(
            streamKey,
            mapOf(
                FIELD_CODER_ID to task.coderId.toString(),
                FIELD_FROM to task.from.toString(),
                FIELD_TO to task.to.toString(),
            ),
            XAddOptions.none(),
        )
    }

    override fun enqueueAll(tasks: Collection<CoderReportTask>): Int = tasks.count { runCatching { enqueue(it) }.isSuccess }

    companion object {
        const val FIELD_CODER_ID = "coderId"
        const val FIELD_FROM = "from"
        const val FIELD_TO = "to"
    }
}
