package ru.ifmo.se.api.infrastructure.postgres.person

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import ru.ifmo.se.api.domain.person.PersonRole
import java.util.Optional
import java.util.UUID

interface JpaPersonRepository :
    JpaRepository<PersonEntity, UUID>,
    JpaSpecificationExecutor<PersonEntity> {
    fun findByEmail(email: String): Optional<PersonEntity>

    fun findAllByTeamId(teamId: UUID): List<PersonEntity>

    fun findAllByCompanyId(companyId: UUID): List<PersonEntity>

    fun findAllByRoleIn(roles: Collection<PersonRole>): List<PersonEntity>

    fun findAllByCompanyIdAndRole(
        companyId: UUID,
        role: PersonRole,
    ): List<PersonEntity>

    fun countByCompanyIdAndRole(
        companyId: UUID,
        role: PersonRole,
    ): Long
}
