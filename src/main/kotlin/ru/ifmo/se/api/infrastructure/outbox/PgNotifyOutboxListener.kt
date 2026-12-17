package ru.ifmo.se.api.infrastructure.outbox

import jakarta.annotation.PreDestroy
import org.postgresql.PGConnection
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import java.sql.Connection
import java.util.concurrent.atomic.AtomicBoolean
import javax.sql.DataSource

@Component
@ConditionalOnProperty(name = ["app.event-outbox.enabled"], havingValue = "true")
class PgNotifyOutboxListener(
    private val dataSource: DataSource,
    private val processor: EventOutboxProcessor,
    private val properties: EventOutboxProperties,
) {
    private val running = AtomicBoolean(false)

    @Volatile
    private var thread: Thread? = null

    @Volatile
    private var activeConnection: Connection? = null

    @EventListener(ApplicationReadyEvent::class)
    fun start() {
        if (running.compareAndSet(false, true)) {
            thread = Thread.ofVirtual().name("pg-notify-outbox-listener").start(::listenLoop)
        }
    }

    @PreDestroy
    fun stop() {
        if (running.compareAndSet(true, false)) {
            runCatching { activeConnection?.close() }
            thread?.interrupt()
        }
    }

    private fun listenLoop() {
        while (running.get()) {
            try {
                dataSource.connection.use { connection ->
                    activeConnection = connection
                    connection.createStatement().use { it.execute("LISTEN ${properties.channel}") }
                    runCatching { processor.processPending() }

                    val pgConnection = connection.unwrap(PGConnection::class.java)
                    while (running.get() && !connection.isClosed) {
                        val notifications = pgConnection.getNotifications(properties.listenTimeoutMs.toInt())
                        if (!notifications.isNullOrEmpty()) {
                            runCatching { processor.processPending() }
                        } else if (!connection.isValid(5)) {
                            break
                        }
                    }
                }
            } catch (_: Exception) {
                if (!running.get()) break
                runCatching { Thread.sleep(properties.reconnectDelayMs) }
            } finally {
                activeConnection = null
            }
        }
    }
}
