package ru.ifmo.se.api.infrastructure.postgres.submission

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.Optional
import java.util.UUID

interface JpaSubmissionRepository :
    JpaRepository<SubmissionEntity, UUID>,
    JpaSpecificationExecutor<SubmissionEntity> {
    @EntityGraph(attributePaths = ["response"])
    override fun findById(id: UUID): Optional<SubmissionEntity>

    @EntityGraph(attributePaths = ["response"])
    override fun findAll(
        spec: Specification<SubmissionEntity>,
        pageable: Pageable,
    ): Page<SubmissionEntity>

    fun countBySenderIdAndContestIdAndTaskId(
        senderId: UUID,
        contestId: UUID,
        taskId: UUID,
    ): Long

    fun countByContestAttemptIdAndTaskId(
        contestAttemptId: UUID,
        taskId: UUID,
    ): Long

    @Modifying
    @Query("UPDATE SubmissionEntity s SET s.aiScore = :aiScore WHERE s.id = :id")
    fun updateAiScore(
        @Param("id") id: UUID,
        @Param("aiScore") aiScore: Short,
    )

    @Query(
        """
        SELECT s.id
        FROM SubmissionEntity s
        WHERE s.status = ru.ifmo.se.api.domain.submission.SubmissionStatus.QUEUED
           OR (
               s.status = ru.ifmo.se.api.domain.submission.SubmissionStatus.RUNNING
               AND s.leaseUntil < :now
           )
        ORDER BY s.submittedAt ASC
        """,
    )
    fun findPendingQueueIds(
        @Param("now") now: Instant,
        pageable: Pageable,
    ): List<UUID>

    @Query("SELECT s.snapshotS3key FROM SubmissionEntity s WHERE s.task.id = :taskId")
    fun findSnapshotS3KeysByTaskId(
        @Param("taskId") taskId: UUID,
    ): List<String>

    @Query("SELECT s.snapshotS3key FROM SubmissionEntity s WHERE s.contest.id = :contestId")
    fun findSnapshotS3KeysByContestId(
        @Param("contestId") contestId: UUID,
    ): List<String>

    @Query("SELECT s.snapshotS3key FROM SubmissionEntity s WHERE s.sender.id = :senderId")
    fun findSnapshotS3KeysBySenderId(
        @Param("senderId") senderId: UUID,
    ): List<String>

    @Query("SELECT s.snapshotS3key FROM SubmissionEntity s WHERE s.contest.company.id = :companyId")
    fun findSnapshotS3KeysByCompanyId(
        @Param("companyId") companyId: UUID,
    ): List<String>
}
