package ru.ifmo.se.api.presentation.notification

import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import ru.ifmo.se.api.application.notification.NotificationService
import ru.ifmo.se.api.domain.common.PageQuery
import ru.ifmo.se.api.domain.common.SortDirection
import ru.ifmo.se.api.domain.notification.NotificationId
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.api.infrastructure.notification.SseEmitterRegistry
import ru.ifmo.se.api.presentation.common.PageResponse
import ru.ifmo.se.api.presentation.common.toPageResponse
import ru.ifmo.se.common.security.Authenticated
import java.util.UUID

@Validated
@RestController
@RequestMapping("/api/notifications")
class NotificationController(
    private val notificationService: NotificationService,
    private val notificationResponseMapper: NotificationResponseMapper,
    private val sseEmitterRegistry: SseEmitterRegistry,
) {
    @GetMapping("/stream", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    @Authenticated
    fun stream(
        @AuthenticationPrincipal currentPerson: Person,
        response: HttpServletResponse,
    ): SseEmitter {
        response.setHeader("Cache-Control", "no-cache")
        response.setHeader("X-Accel-Buffering", "no")
        return sseEmitterRegistry.register(currentPerson.id)
    }

    @GetMapping
    @Authenticated
    fun listNotifications(
        @AuthenticationPrincipal currentPerson: Person,
        @Min(0) @RequestParam(defaultValue = "0") page: Int,
        @Min(1) @Max(100) @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<PageResponse<NotificationResponse>> {
        val pageQuery =
            PageQuery(
                pageNumber = page,
                pageSize = size,
                sortBy = "createdAt",
                sortOrder = SortDirection.DESC,
            )
        val result = notificationService.getNotifications(currentPerson, pageQuery)
        return ResponseEntity.ok(result.toPageResponse(size, notificationResponseMapper::toResponse))
    }

    @GetMapping("/unread-count")
    @Authenticated
    fun unreadCount(
        @AuthenticationPrincipal currentPerson: Person,
    ): ResponseEntity<UnreadCountResponse> = ResponseEntity.ok(UnreadCountResponse(notificationService.countUnread(currentPerson)))

    @PatchMapping("/{notificationId}/read")
    @Authenticated
    fun markAsRead(
        @AuthenticationPrincipal currentPerson: Person,
        @PathVariable notificationId: UUID,
    ): ResponseEntity<Void> {
        notificationService.markAsRead(currentPerson, NotificationId(notificationId))
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/read-all")
    @Authenticated
    fun markAllAsRead(
        @AuthenticationPrincipal currentPerson: Person,
    ): ResponseEntity<Void> {
        notificationService.markAllAsRead(currentPerson)
        return ResponseEntity.noContent().build()
    }
}
