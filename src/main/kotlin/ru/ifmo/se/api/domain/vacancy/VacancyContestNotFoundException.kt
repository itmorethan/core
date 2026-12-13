package ru.ifmo.se.api.domain.vacancy

import ru.ifmo.se.api.domain.common.DomainNotFoundException

class VacancyContestNotFoundException(
    message: String = "Contest is not attached to this vacancy.",
) : DomainNotFoundException(message)
