package ru.ifmo.se.api.domain.submission

import ru.ifmo.se.api.domain.common.DomainNotFoundException

class RunnerServerNotFoundException(
    message: String = "Runner server not found.",
) : DomainNotFoundException(message)
