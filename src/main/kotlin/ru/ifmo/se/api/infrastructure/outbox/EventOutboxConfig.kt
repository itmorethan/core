package ru.ifmo.se.api.infrastructure.outbox

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(EventOutboxProperties::class)
class EventOutboxConfig
