package ru.ifmo.se.api.domain.notification

import ru.ifmo.se.api.domain.common.DomainNotFoundException

class NotificationNotFoundException(
    message: String = "Notification not found.",
) : DomainNotFoundException(message)
