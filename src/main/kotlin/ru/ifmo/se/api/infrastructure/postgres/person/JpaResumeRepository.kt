package ru.ifmo.se.api.infrastructure.postgres.person

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JpaResumeRepository : JpaRepository<ResumeEntity, UUID> {
    fun findAllByCandidateId(candidateId: UUID): List<ResumeEntity>

    fun findAllByCandidateIdAndArchivedAtIsNull(
        candidateId: UUID,
        pageable: Pageable,
    ): Page<ResumeEntity>
}
