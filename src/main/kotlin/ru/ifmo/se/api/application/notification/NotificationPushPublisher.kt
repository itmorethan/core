package ru.ifmo.se.api.application.notification

import ru.ifmo.se.api.domain.notification.Notification

interface NotificationPushPublisher {
    fun publish(notification: Notification)
}
