package ru.ifmo.se.api.infrastructure.security.jwt

import org.springframework.stereotype.Component
import ru.ifmo.se.api.application.auth.AccessTokenGenerator
import ru.ifmo.se.api.application.auth.AccessTokenPolicy
import ru.ifmo.se.api.domain.person.Person
import ru.ifmo.se.common.security.jwt.AccessTokenCodec
import java.time.Instant

@Component
class JwtAccessTokenGenerator(
    private val accessTokenCodec: AccessTokenCodec,
    private val accessTokenPolicy: AccessTokenPolicy,
) : AccessTokenGenerator {
    override fun generate(person: Person): String {
        val now = Instant.now()
        return accessTokenCodec.issue(
            personId = person.id.value,
            email = person.email,
            role = person.role,
            issuedAt = now,
            expiresAt = now.plusSeconds(accessTokenPolicy.expirationSeconds),
        )
    }
}
