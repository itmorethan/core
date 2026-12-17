package ru.ifmo.se.api.application.common

import ru.ifmo.se.api.domain.common.Event

interface EventHandler {
    fun handle(event: Event)
}
