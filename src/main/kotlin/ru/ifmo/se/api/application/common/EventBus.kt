package ru.ifmo.se.api.application.common

import ru.ifmo.se.api.domain.common.Event

interface EventBus {
    fun publish(event: Event)

    fun publishAll(events: Iterable<Event>) = events.forEach(::publish)
}

interface InProcessEventBus {
    fun dispatch(event: Event)
}
